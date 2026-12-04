package com.eterocell.rhythhaus.library

internal class SqlDelightPlaylistRepository(
    libraryDatabase: LibraryDatabase,
    private val now: () -> Long = ::currentTimeMillis,
    private val idFactory: () -> String = ::uuid4,
) : PlaylistRepository {
    private val database = libraryDatabase.database

    override fun smartPlaylists(): List<SmartPlaylistSummary> =
        database.smartPlaylistQueries
            .selectAll {
                id,
                name,
                kind,
                argument,
                secondArgument,
                count,
                created,
                updated ->
                SmartPlaylistSummary(
                    id,
                    name,
                    decodeSmartRule(kind, argument, secondArgument, count),
                    created,
                    updated)
            }
            .executeAsList()

    override fun createSmartPlaylist(
        name: String,
        rule: SmartPlaylistRule
    ): SmartPlaylistSummary = database.transactionWithResult {
        val validatedName = requireName(name)
        validateSmartRule(rule)
        val encoded = rule.encode()
        val time = now()
        val result =
            SmartPlaylistSummary(idFactory(), validatedName, rule, time, time)
        database.smartPlaylistQueries.insertRule(
            result.id,
            result.name,
            encoded.kind,
            encoded.argument,
            encoded.secondArgument,
            encoded.count,
            time,
            time)
        result
    }

    override fun updateSmartPlaylist(
        id: String,
        name: String,
        rule: SmartPlaylistRule
    ) = database.transaction {
        val old =
            requireNotNull(
                database.smartPlaylistQueries
                    .selectById(id)
                    .executeAsOneOrNull()) {
                    "Smart playlist not found"
                }
        val validatedName = requireName(name)
        validateSmartRule(
            rule,
            decodeSmartRule(
                old.ruleKind, old.argument, old.secondArgument, old.itemCount))
        val encoded = rule.encode()
        database.smartPlaylistQueries.updateRule(
            validatedName,
            encoded.kind,
            encoded.argument,
            encoded.secondArgument,
            encoded.count,
            now(),
            id)
    }

    override fun deleteSmartPlaylist(id: String) = database.transaction {
        requireNotNull(
            database.smartPlaylistQueries.selectById(id).executeAsOneOrNull()) {
                "Smart playlist not found"
            }
        database.smartPlaylistQueries.deleteRule(id)
    }

    /**
     * Test seam firing immediately before entry-list mutations re-read the
     * repository inside their transaction. Only append/remove/reorder re-read,
     * so only they notify; create/rename/delete/import mutate without a
     * mid-transaction read and intentionally do not.
     */
    internal var mutationReadObserver: () -> Unit = {}

    override fun playlists(): List<PlaylistSummary> =
        database.playlistQueries
            .selectAllPlaylists(::playlistFrom)
            .executeAsList()

    override fun playlist(id: String): PlaylistSummary? =
        database.playlistQueries
            .selectPlaylist(id, ::playlistFrom)
            .executeAsOneOrNull()

    override fun entries(playlistId: String): List<PlaylistEntry> =
        database.playlistQueries
            .selectEntries(playlistId) {
                id,
                playlistId_,
                trackId,
                position,
                createdAtEpochMillis ->
                PlaylistEntry(
                    id,
                    playlistId_,
                    trackId,
                    position.toInt(),
                    createdAtEpochMillis)
            }
            .executeAsList()

    override fun create(name: String): PlaylistSummary {
        val timestamp = now()
        val playlist =
            PlaylistSummary(
                idFactory(), requireName(name), timestamp, timestamp)
        database.playlistQueries.insertPlaylist(
            playlist.id, playlist.name, timestamp, timestamp)
        return playlist
    }

    override fun createWithEntries(
        name: String,
        trackIds: List<String>
    ): PlaylistSummary {
        val timestamp = now()
        val playlist =
            PlaylistSummary(
                idFactory(), requireName(name), timestamp, timestamp)
        database.transaction {
            database.playlistQueries.insertPlaylist(
                playlist.id, playlist.name, timestamp, timestamp)
            trackIds.forEachIndexed { position, trackId ->
                database.playlistQueries.insertEntry(
                    id = idFactory(),
                    playlistId = playlist.id,
                    trackId = trackId,
                    position = position.toLong(),
                    createdAtEpochMillis = now(),
                )
            }
        }
        return playlist
    }

    override fun importPlaylists(
        playlists: List<PlaylistImportMutation>
    ): List<PlaylistSummary> {
        val validated = validatePlaylistImports(playlists)
        if (validated.isEmpty()) return emptyList()

        val imported = mutableListOf<PlaylistSummary>()
        database.transaction {
            validated.forEach { mutation ->
                val timestamp = now()
                val playlist =
                    PlaylistSummary(
                        idFactory(), mutation.name, timestamp, timestamp)
                database.playlistQueries.insertPlaylist(
                    playlist.id, playlist.name, timestamp, timestamp)
                mutation.trackIds.forEachIndexed { position, trackId ->
                    database.playlistQueries.insertEntry(
                        id = idFactory(),
                        playlistId = playlist.id,
                        trackId = trackId,
                        position = position.toLong(),
                        createdAtEpochMillis = now(),
                    )
                }
                imported += playlist
            }
        }
        return imported
    }

    override fun rename(id: String, name: String) {
        val validatedName = requireName(name)
        database.transaction {
            requireNotNull(playlist(id)) { "Playlist not found: $id" }
            database.playlistQueries.renamePlaylist(validatedName, now(), id)
        }
    }

    override fun delete(id: String) {
        database.playlistQueries.deletePlaylist(id)
    }

    override fun append(playlistId: String, trackIds: List<String>) {
        require(trackIds.all(String::isNotBlank)) {
            "Playlist track IDs must not be blank"
        }
        database.transaction {
            mutationReadObserver()
            requireNotNull(playlist(playlistId)) {
                "Playlist not found: $playlistId"
            }
            val replacement = entries(playlistId).toMutableList()
            trackIds.forEach { trackId ->
                replacement +=
                    PlaylistEntry(
                        idFactory(),
                        playlistId,
                        trackId,
                        replacement.size,
                        now())
            }
            replaceEntries(playlistId, replacement)
        }
    }

    override fun removeEntry(entryId: String) {
        database.transaction {
            mutationReadObserver()
            val entry =
                database.playlistQueries
                    .selectEntry(entryId)
                    .executeAsOneOrNull()
                    ?: throw IllegalArgumentException(
                        "Playlist entry not found: $entryId")
            val replacement =
                entries(entry.playlistId).filterNot { it.id == entryId }
            replaceEntries(entry.playlistId, replacement)
        }
    }

    override fun reorder(playlistId: String, entryIds: List<String>) {
        database.transaction {
            mutationReadObserver()
            requireNotNull(playlist(playlistId)) {
                "Playlist not found: $playlistId"
            }
            val current = entries(playlistId)
            require(
                entryIds.size == current.size &&
                    entryIds.toSet().size == current.size) {
                    "Reorder must contain every playlist entry exactly once"
                }
            val byId = current.associateBy(PlaylistEntry::id)
            replaceEntries(
                playlistId,
                entryIds.map { id ->
                    requireNotNull(byId[id]) {
                        "Playlist entry not found: $id"
                    }
                },
            )
        }
    }

    private fun replaceEntries(
        playlistId: String,
        replacement: List<PlaylistEntry>
    ) {
        database.playlistQueries.clearEntriesForPlaylist(playlistId)
        replacement.forEachIndexed { position, entry ->
            database.playlistQueries.insertEntry(
                entry.id,
                playlistId,
                entry.trackId,
                position.toLong(),
                entry.createdAtEpochMillis,
            )
        }
        // PlaylistSummary.updatedAtEpochMillis must track content changes, and
        // playlist_entry has no trigger, so touch the owner explicitly.
        database.playlistQueries.touchPlaylist(now(), playlistId)
    }
}

private fun playlistFrom(
    id: String,
    name: String,
    createdAtEpochMillis: Long,
    updatedAtEpochMillis: Long,
) = PlaylistSummary(id, name, createdAtEpochMillis, updatedAtEpochMillis)
