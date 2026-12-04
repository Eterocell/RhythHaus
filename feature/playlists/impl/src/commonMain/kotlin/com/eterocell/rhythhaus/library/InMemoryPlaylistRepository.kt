package com.eterocell.rhythhaus.library

internal class InMemoryPlaylistRepository(
    private val now: () -> Long = ::currentTimeMillis,
    private val idFactory: () -> String = ::uuid4,
) : PlaylistRepository {
    private var playlists = linkedMapOf<String, PlaylistSummary>()
    private var entries = linkedMapOf<String, PlaylistEntry>()
    private val smartRules = linkedMapOf<String, SmartPlaylistSummary>()

    override fun smartPlaylists(): List<SmartPlaylistSummary> =
        smartRules.values.sortedWith(
            compareBy<SmartPlaylistSummary> { it.createdAtEpochMillis }
                .thenBy { it.id })

    override fun createSmartPlaylist(
        name: String,
        rule: SmartPlaylistRule
    ): SmartPlaylistSummary {
        val validatedName = requireName(name)
        validateSmartRule(rule)
        val time = now()
        val result =
            SmartPlaylistSummary(idFactory(), validatedName, rule, time, time)
        smartRules[result.id] = result
        return result
    }

    override fun updateSmartPlaylist(
        id: String,
        name: String,
        rule: SmartPlaylistRule
    ) {
        val old = requireNotNull(smartRules[id]) { "Smart playlist not found" }
        val validatedName = requireName(name)
        validateSmartRule(rule, old.rule)
        smartRules[id] =
            old.copy(
                name = validatedName, rule = rule, updatedAtEpochMillis = now())
    }

    override fun deleteSmartPlaylist(id: String) {
        requireNotNull(smartRules.remove(id)) { "Smart playlist not found" }
    }

    override fun playlists(): List<PlaylistSummary> =
        playlists.values.sortedWith(
            compareBy<PlaylistSummary> { it.createdAtEpochMillis }
                .thenBy(PlaylistSummary::id),
        )

    override fun playlist(id: String): PlaylistSummary? = playlists[id]

    override fun entries(playlistId: String): List<PlaylistEntry> =
        entries.values
            .filter { it.playlistId == playlistId }
            .sortedBy(PlaylistEntry::position)

    override fun create(name: String): PlaylistSummary {
        val timestamp = now()
        val playlist =
            PlaylistSummary(
                idFactory(), requireName(name), timestamp, timestamp)
        playlists[playlist.id] = playlist
        return playlist
    }

    override fun createWithEntries(
        name: String,
        trackIds: List<String>
    ): PlaylistSummary {
        require(trackIds.all(String::isNotBlank)) {
            "Playlist track IDs must not be blank"
        }
        val timestamp = now()
        val playlist =
            PlaylistSummary(
                idFactory(), requireName(name), timestamp, timestamp)
        val initialEntries = trackIds.mapIndexed { position, trackId ->
            PlaylistEntry(idFactory(), playlist.id, trackId, position, now())
        }
        playlists[playlist.id] = playlist
        initialEntries.forEach { entry -> entries[entry.id] = entry }
        return playlist
    }

    override fun importPlaylists(
        playlists: List<PlaylistImportMutation>
    ): List<PlaylistSummary> {
        val validated = validatePlaylistImports(playlists)
        if (validated.isEmpty()) return emptyList()

        val stagedPlaylists = LinkedHashMap(this.playlists)
        val stagedEntries = LinkedHashMap(entries)
        val imported = validated.map { mutation ->
            val timestamp = now()
            val playlist =
                PlaylistSummary(
                    idFactory(), mutation.name, timestamp, timestamp)
            stagedPlaylists[playlist.id] = playlist
            mutation.trackIds.forEachIndexed { position, trackId ->
                val entry =
                    PlaylistEntry(
                        idFactory(), playlist.id, trackId, position, now())
                stagedEntries[entry.id] = entry
            }
            playlist
        }
        this.playlists = stagedPlaylists
        entries = stagedEntries
        return imported
    }

    override fun rename(id: String, name: String) {
        val playlist =
            requireNotNull(playlists[id]) { "Playlist not found: $id" }
        playlists[id] =
            playlist.copy(
                name = requireName(name), updatedAtEpochMillis = now())
    }

    override fun delete(id: String) {
        playlists.remove(id)
        entries.entries.removeAll { it.value.playlistId == id }
    }

    override fun append(playlistId: String, trackIds: List<String>) {
        require(playlists.containsKey(playlistId)) {
            "Playlist not found: $playlistId"
        }
        require(trackIds.all(String::isNotBlank)) {
            "Playlist track IDs must not be blank"
        }
        val replacement = entries(playlistId).toMutableList()
        trackIds.forEach { trackId ->
            replacement +=
                PlaylistEntry(
                    idFactory(), playlistId, trackId, replacement.size, now())
        }
        replaceEntries(playlistId, replacement)
    }

    override fun removeEntry(entryId: String) {
        val entry =
            requireNotNull(entries[entryId]) {
                "Playlist entry not found: $entryId"
            }
        replaceEntries(
            entry.playlistId,
            entries(entry.playlistId).filterNot { it.id == entryId })
    }

    override fun reorder(playlistId: String, entryIds: List<String>) {
        require(playlists.containsKey(playlistId)) {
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
                requireNotNull(byId[id]) { "Playlist entry not found: $id" }
            },
        )
    }

    private fun replaceEntries(
        playlistId: String,
        replacement: List<PlaylistEntry>
    ) {
        entries.entries.removeAll { it.value.playlistId == playlistId }
        replacement.forEachIndexed { position, entry ->
            entries[entry.id] = entry.copy(position = position)
        }
        val playlist = playlists[playlistId] ?: return
        playlists[playlistId] =
            playlist.copy(updatedAtEpochMillis = now())
    }
}

internal fun requireName(name: String): String =
    name.trim().also {
        require(it.isNotEmpty()) { "Playlist name must not be blank" }
    }

internal fun validatePlaylistImports(
    playlists: List<PlaylistImportMutation>
): List<PlaylistImportMutation> = playlists.map { mutation ->
    val name = requireName(mutation.name)
    require(mutation.trackIds.isNotEmpty()) {
        "Imported playlist track IDs must not be empty"
    }
    require(mutation.trackIds.all { it.isNotBlank() }) {
        "Imported playlist track IDs must not be blank"
    }
    mutation.copy(name = name, trackIds = mutation.trackIds.toList())
}
