package com.eterocell.rhythhaus.library

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.impl.MAX_ARTWORK_BYTES

private const val scanSummaryEncodingV1 = "scan-summary-v1:"
private const val scanSummaryDetailLimit = 100

private fun ScanChangeSummary.encodeScanSummary(): String = buildString {
    append(scanSummaryEncodingV1)
    appendLengthPrefixed(addedCount.toString())
    appendLengthPrefixed(modifiedCount.toString())
    appendLengthPrefixed(unchangedCount.toString())
    appendLengthPrefixed(missingCount.toString())
    appendDetails(addedDetails)
    appendDetails(modifiedDetails)
    appendDetails(missingDetails)
}

private fun StringBuilder.appendDetails(details: List<String>) {
    details.take(scanSummaryDetailLimit).let { boundedDetails ->
        appendLengthPrefixed(boundedDetails.size.toString())
        boundedDetails.forEach { appendLengthPrefixed(it) }
    }
}

private fun StringBuilder.appendLengthPrefixed(value: String) {
    append(value.length)
    append(':')
    append(value)
}

private fun String.decodeScanSummary(): ScanChangeSummary? =
    if (startsWith(scanSummaryEncodingV1)) {
        decodeLengthPrefixedScanSummary()
    } else {
        decodeLegacyDelimitedScanSummary()
    }

private fun String.decodeLengthPrefixedScanSummary(): ScanChangeSummary? =
    runCatching {
        val decoder =
            LengthPrefixedSummaryDecoder(this, scanSummaryEncodingV1.length)
        ScanChangeSummary(
                addedCount = decoder.nextField().toInt(),
                modifiedCount = decoder.nextField().toInt(),
                unchangedCount = decoder.nextField().toInt(),
                missingCount = decoder.nextField().toInt(),
                addedDetails = decoder.nextDetails(),
                modifiedDetails = decoder.nextDetails(),
                missingDetails = decoder.nextDetails(),
            )
            .also { decoder.requireFinished() }
    }
    .getOrNull()

private fun String.decodeLegacyDelimitedScanSummary(): ScanChangeSummary? =
    runCatching {
        val fields = split('|', limit = 7)
        require(fields.size == 7)
        fun details(index: Int) =
            fields[index]
                .split("\u001f")
                .filter(String::isNotEmpty)
                .take(scanSummaryDetailLimit)
        ScanChangeSummary(
            fields[0].toInt(),
            fields[1].toInt(),
            fields[2].toInt(),
            fields[3].toInt(),
            details(4),
            details(5),
            details(6))
    }
    .getOrNull()

private class LengthPrefixedSummaryDecoder(
    private val encoded: String,
    private var offset: Int,
) {
    fun nextDetails(): List<String> {
        val count = nextField().toInt()
        require(count in 0..scanSummaryDetailLimit)
        return List(count) { nextField() }
    }

    fun nextField(): String {
        val delimiter = encoded.indexOf(':', offset)
        require(delimiter >= offset)
        val length = encoded.substring(offset, delimiter).toInt()
        require(length >= 0)
        val valueStart = delimiter + 1
        val valueEnd = valueStart + length
        require(valueEnd >= valueStart && valueEnd <= encoded.length)
        offset = valueEnd
        return encoded.substring(valueStart, valueEnd)
    }

    fun requireFinished() {
        require(offset == encoded.length)
    }
}

internal const val ARTWORK_CHUNK_SIZE_BYTES = 256 * 1024

/**
 * Returns the number of artwork chunks for the given byte length.
 *
 * @param byteLength the total artwork byte length.
 */
internal fun artworkChunkCount(byteLength: Long): Int {
    if (byteLength < 0L || byteLength > Int.MAX_VALUE.toLong()) return 0
    if (byteLength == 0L) return 0
    return ((byteLength - 1L) / ARTWORK_CHUNK_SIZE_BYTES + 1L).toInt()
}

/** SQLDelight-backed [LibraryRepository] persisting library records. */
internal class SqlDelightLibraryRepository(
    private val libraryDatabase: LibraryDatabase,
    private val now: () -> Long = ::currentTimeMillis,
) : LibraryRepository {
    private val database = libraryDatabase.database

    /**
     * Stores or updates the given source.
     *
     * @param source the source to store.
     */
    override fun upsertSource(source: LibrarySource) {
        database.librarySourceQueries.upsertSource(
            id = source.id,
            platformKind = source.platformKind.name,
            displayName = source.displayName,
            handle = source.handle,
            createdAtEpochMillis = source.createdAtEpochMillis,
            lastScanAtEpochMillis = source.lastScanAtEpochMillis,
            accessStatus = source.accessStatus.name,
        )
    }

    /** Returns all stored sources. */
    override fun sources(): List<LibrarySource> =
        database.librarySourceQueries
            .selectAllSources {
                id,
                platformKind,
                displayName,
                handle,
                createdAtEpochMillis,
                lastScanAtEpochMillis,
                accessStatus ->
                LibrarySource(
                    id = id,
                    platformKind = LibraryPlatformKind.valueOf(platformKind),
                    displayName = displayName,
                    handle = handle,
                    createdAtEpochMillis = createdAtEpochMillis,
                    lastScanAtEpochMillis = lastScanAtEpochMillis,
                    accessStatus =
                        LibrarySourceAccessStatus.valueOf(accessStatus),
                )
            }
            .executeAsList()

    override fun rebindSource(
        sourceId: String,
        replacement: LibrarySource,
    ): SourceRebindResult {
        var result: SourceRebindResult = SourceRebindResult.UnknownSource
        database.transaction {
            val sources =
                database.librarySourceQueries.selectAllSources().executeAsList()
            val current = sources.firstOrNull { it.id == sourceId }
            if (current == null) return@transaction
            if (current.platformKind != replacement.platformKind.name) {
                result = SourceRebindResult.PlatformMismatch
                return@transaction
            }
            if (sources.any {
                it.id != sourceId && it.handle == replacement.handle
            }) {
                result = SourceRebindResult.HandleConflict
                return@transaction
            }
            val rebound =
                LibrarySource(
                    id = sourceId,
                    platformKind = replacement.platformKind,
                    displayName = replacement.displayName,
                    handle = replacement.handle,
                    createdAtEpochMillis = current.createdAtEpochMillis,
                    lastScanAtEpochMillis = null,
                    accessStatus = LibrarySourceAccessStatus.Available,
                )
            database.librarySourceQueries.upsertSource(
                id = rebound.id,
                platformKind = rebound.platformKind.name,
                displayName = rebound.displayName,
                handle = rebound.handle,
                createdAtEpochMillis = rebound.createdAtEpochMillis,
                lastScanAtEpochMillis = rebound.lastScanAtEpochMillis,
                accessStatus = rebound.accessStatus.name,
            )
            result = SourceRebindResult.Rebound(rebound)
        }
        return result
    }

    /**
     * Stores or updates the given track.
     *
     * @param track the track to store.
     */
    override fun upsertTrack(track: LibraryTrack): TrackUpsertResult =
        database.transactionWithResult {
            val existing =
                database.libraryTrackQueries
                    .selectTrackBySourceKey(
                        sourceId = track.sourceId,
                        sourceLocalKey = track.sourceLocalKey,
                        mapper = {
                            id,
                            sourceId,
                            sourceLocalKey,
                            audioSourceKind,
                            audioSourceValue,
                            displayName,
                            title,
                            artist,
                            album,
                            albumArtist,
                            durationMillis,
                            sizeBytes,
                            modifiedAtEpochMillis,
                            lastSeenScanId,
                            createdAtEpochMillis,
                            updatedAtEpochMillis,
                            trackNumber,
                            discNumber,
                            artworkBytes,
                            artworkMimeType,
                            replayGainTrackGainDb,
                            replayGainTrackPeak,
                            replayGainAlbumGainDb,
                            replayGainAlbumPeak,
                            lyrics ->
                            DomainTrackRow(
                                id = id,
                                sourceId = sourceId,
                                sourceLocalKey = sourceLocalKey,
                                audioSourceKind = audioSourceKind,
                                audioSourceValue = audioSourceValue,
                                displayName = displayName,
                                title = title,
                                artist = artist,
                                album = album,
                                albumArtist = albumArtist,
                                durationMillis = durationMillis,
                                sizeBytes = sizeBytes,
                                modifiedAtEpochMillis = modifiedAtEpochMillis,
                                lastSeenScanId = lastSeenScanId,
                                createdAtEpochMillis = createdAtEpochMillis,
                                updatedAtEpochMillis = updatedAtEpochMillis,
                                trackNumber = trackNumber,
                                discNumber = discNumber,
                                artworkBytes = artworkBytes,
                                artworkMimeType = artworkMimeType,
                                replayGainTrackGainDb = replayGainTrackGainDb,
                                replayGainTrackPeak = replayGainTrackPeak,
                                replayGainAlbumGainDb = replayGainAlbumGainDb,
                                replayGainAlbumPeak = replayGainAlbumPeak,
                                lyrics = lyrics,
                            )
                        },
                    )
                    .executeAsOneOrNull()

            if (existing == null) {
                val audioSource = track.audioSource
                database.libraryTrackQueries.upsertTrack(
                    id = track.id,
                    sourceId = track.sourceId,
                    sourceLocalKey = track.sourceLocalKey,
                    audioSourceKind = audioSource.kindName,
                    audioSourceValue = audioSource.stableValue,
                    displayName = track.displayName,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    albumArtist = track.albumArtist,
                    durationMillis = track.durationMillis,
                    sizeBytes = track.sizeBytes,
                    modifiedAtEpochMillis = track.modifiedAtEpochMillis,
                    lastSeenScanId = track.lastSeenScanId,
                    createdAtEpochMillis = track.createdAtEpochMillis,
                    updatedAtEpochMillis = track.updatedAtEpochMillis,
                    trackNumber = track.trackNumber?.toLong(),
                    discNumber = track.discNumber?.toLong(),
                    artworkBytes = track.artworkBytes,
                    artworkMimeType = track.artworkMimeType,
                    replayGainTrackGainDb = track.replayGainTrackGainDb,
                    replayGainTrackPeak = track.replayGainTrackPeak,
                    replayGainAlbumGainDb = track.replayGainAlbumGainDb,
                    replayGainAlbumPeak = track.replayGainAlbumPeak,
                    lyrics = track.lyrics,
                )
                TrackUpsertResult.Added
            } else {
                val audioSource = track.audioSource
                database.libraryTrackQueries.upsertTrack(
                    id = existing.id,
                    sourceId = existing.sourceId,
                    sourceLocalKey = existing.sourceLocalKey,
                    audioSourceKind = audioSource.kindName,
                    audioSourceValue = audioSource.stableValue,
                    displayName = track.displayName,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    albumArtist = track.albumArtist,
                    durationMillis = track.durationMillis,
                    sizeBytes = track.sizeBytes,
                    modifiedAtEpochMillis = track.modifiedAtEpochMillis,
                    lastSeenScanId = track.lastSeenScanId,
                    createdAtEpochMillis = existing.createdAtEpochMillis,
                    updatedAtEpochMillis = track.updatedAtEpochMillis,
                    trackNumber = track.trackNumber?.toLong(),
                    discNumber = track.discNumber?.toLong(),
                    artworkBytes = track.artworkBytes,
                    artworkMimeType = track.artworkMimeType,
                    replayGainTrackGainDb = track.replayGainTrackGainDb,
                    replayGainTrackPeak = track.replayGainTrackPeak,
                    replayGainAlbumGainDb = track.replayGainAlbumGainDb,
                    replayGainAlbumPeak = track.replayGainAlbumPeak,
                    lyrics = track.lyrics,
                )
                TrackUpsertResult.Updated
            }
        }

    override fun markTrackSeen(
        sourceId: String,
        sourceLocalKey: String,
        scanId: String
    ) {
        database.libraryTrackQueries.markTrackSeen(
            scanId, sourceId, sourceLocalKey)
    }

    /** Returns all tracks. */
    override fun tracks(): List<LibraryTrack> {
        val overrides = overridesByTrackId()
        return database.libraryTrackQueries
            .selectAllTracks {
                id,
                sourceId,
                sourceLocalKey,
                audioSourceKind,
                audioSourceValue,
                displayName,
                title,
                artist,
                album,
                albumArtist,
                durationMillis,
                sizeBytes,
                modifiedAtEpochMillis,
                lastSeenScanId,
                createdAtEpochMillis,
                updatedAtEpochMillis,
                trackNumber,
                discNumber,
                artworkBytes,
                artworkMimeType,
                replayGainTrackGainDb,
                replayGainTrackPeak,
                replayGainAlbumGainDb,
                replayGainAlbumPeak,
                lyrics ->
                LibraryTrack(
                    id = id,
                    sourceId = sourceId,
                    sourceLocalKey = sourceLocalKey,
                    audioSource =
                        audioSourceFrom(audioSourceKind, audioSourceValue),
                    displayName = displayName,
                    title = title,
                    artist = artist,
                    album = album,
                    albumArtist = albumArtist,
                    durationMillis = durationMillis,
                    sizeBytes = sizeBytes,
                    modifiedAtEpochMillis = modifiedAtEpochMillis,
                    lastSeenScanId = lastSeenScanId,
                    createdAtEpochMillis = createdAtEpochMillis,
                    updatedAtEpochMillis = updatedAtEpochMillis,
                    trackNumber = trackNumber?.toInt(),
                    discNumber = discNumber?.toInt(),
                    artworkBytes = artworkBytes,
                    artworkMimeType = artworkMimeType,
                    replayGainTrackGainDb = replayGainTrackGainDb,
                    replayGainTrackPeak = replayGainTrackPeak,
                    replayGainAlbumGainDb = replayGainAlbumGainDb,
                    replayGainAlbumPeak = replayGainAlbumPeak,
                    lyrics = lyrics,
                )
            }
            .executeAsList()
            .map { track -> overrides[track.id]?.applyTo(track) ?: track }
            .sortedWith(
                compareBy<LibraryTrack> { it.title.lowercase() }
                    .thenBy { it.artist.lowercase() })
    }

    private fun overridesByTrackId(): Map<String, TrackMetadataOverride> =
        database.trackMetadataOverrideQueries
            .selectAllOverrides {
                trackId,
                title,
                artist,
                album,
                trackNumber,
                discNumber ->
                trackId to
                    TrackMetadataOverride(
                        title,
                        artist,
                        album,
                        trackNumber?.toInt(),
                        discNumber?.toInt())
            }
            .executeAsList()
            .toMap()

    override fun metadataForTrack(trackId: String): TrackMetadataEditorData? {
        val scanned =
            database.libraryTrackQueries
                .selectTrackForMetadataEditor(trackId) {
                    id,
                    sourceId,
                    sourceLocalKey,
                    audioSourceKind,
                    audioSourceValue,
                    displayName,
                    title,
                    artist,
                    album,
                    albumArtist,
                    durationMillis,
                    sizeBytes,
                    modifiedAtEpochMillis,
                    lastSeenScanId,
                    createdAtEpochMillis,
                    updatedAtEpochMillis,
                    trackNumber,
                    discNumber,
                    artworkBytes,
                    artworkMimeType,
                    replayGainTrackGainDb,
                    replayGainTrackPeak,
                    replayGainAlbumGainDb,
                    replayGainAlbumPeak,
                    lyrics ->
                    LibraryTrack(
                        id = id,
                        sourceId = sourceId,
                        sourceLocalKey = sourceLocalKey,
                        audioSource =
                            audioSourceFrom(audioSourceKind, audioSourceValue),
                        displayName = displayName,
                        title = title,
                        artist = artist,
                        album = album,
                        albumArtist = albumArtist,
                        durationMillis = durationMillis,
                        sizeBytes = sizeBytes,
                        modifiedAtEpochMillis = modifiedAtEpochMillis,
                        lastSeenScanId = lastSeenScanId,
                        createdAtEpochMillis = createdAtEpochMillis,
                        updatedAtEpochMillis = updatedAtEpochMillis,
                        trackNumber = trackNumber?.toInt(),
                        discNumber = discNumber?.toInt(),
                        artworkBytes = artworkBytes,
                        artworkMimeType = artworkMimeType,
                        replayGainTrackGainDb = replayGainTrackGainDb,
                        replayGainTrackPeak = replayGainTrackPeak,
                        replayGainAlbumGainDb = replayGainAlbumGainDb,
                        replayGainAlbumPeak = replayGainAlbumPeak,
                        lyrics = lyrics,
                    )
                }
                .executeAsOneOrNull() ?: return null
        val correction =
            database.trackMetadataOverrideQueries
                .selectOverrideForTrack(trackId) {
                    _,
                    title,
                    artist,
                    album,
                    trackNumber,
                    discNumber ->
                    TrackMetadataOverride(
                        title,
                        artist,
                        album,
                        trackNumber?.toInt(),
                        discNumber?.toInt())
                }
                .executeAsOneOrNull() ?: TrackMetadataOverride()
        return TrackMetadataEditorData(scanned, correction)
    }

    override fun setTrackMetadataOverride(
        trackId: String,
        overrides: TrackMetadataOverride
    ): Boolean {
        val normalized = overrides.normalizedForStorage()
        var accepted = false
        database.transaction {
            if (!database.trackMetadataOverrideQueries
                .selectTrackExists(trackId)
                .executeAsOne())
                return@transaction
            if (normalized == TrackMetadataOverride()) {
                database.trackMetadataOverrideQueries.deleteOverride(trackId)
            } else {
                database.trackMetadataOverrideQueries.upsertOverride(
                    trackId,
                    normalized.title,
                    normalized.artist,
                    normalized.album,
                    normalized.trackNumber?.toLong(),
                    normalized.discNumber?.toLong(),
                )
            }
            accepted = true
        }
        return accepted
    }

    /** Returns the IDs of currently favorited tracks. */
    override fun favoriteTrackIds(): Set<String> =
        database.trackFavoriteQueries
            .selectFavoriteTrackIds()
            .executeAsList()
            .toSet()

    /** Returns persisted playback history keyed by track identifier. */
    override fun playHistory(): Map<String, TrackPlayHistory> =
        database.trackPlayHistoryQueries
            .selectPlayHistory { trackId, playCount, lastPlayedAtEpochMillis ->
                TrackPlayHistory(
                    trackId = trackId,
                    playCount = playCount,
                    lastPlayedAtEpochMillis = lastPlayedAtEpochMillis,
                )
            }
            .executeAsList()
            .associateBy { it.trackId }

    /**
     * Records one play atomically when [trackId] identifies a current track.
     */
    override fun recordTrackPlayed(
        trackId: String,
        playedAtEpochMillis: Long,
    ): Boolean {
        var accepted = false
        database.transaction {
            accepted =
                database.trackPlayHistoryQueries
                    .recordTrackPlayed(trackId, playedAtEpochMillis)
                    .value > 0L
        }
        return accepted
    }

    /**
     * Stores the requested favorite state when [trackId] identifies a current
     * library track.
     *
     * Existence validation and the requested mutation share a transaction so an
     * absent track cannot acquire a favorite relationship between them.
     */
    override fun setTrackFavorite(trackId: String, favorite: Boolean): Boolean {
        var accepted = false
        database.transaction {
            val trackExists =
                database.trackFavoriteQueries
                    .selectTrackExists(trackId)
                    .executeAsOne()
            if (!trackExists) return@transaction

            if (favorite) {
                database.trackFavoriteQueries.setTrackFavorite(trackId, now())
            } else {
                database.trackFavoriteQueries.unsetTrackFavorite(trackId)
            }
            accepted = true
        }
        return accepted
    }

    /**
     * Returns tracks belonging to the given source.
     *
     * @param sourceId the owning source identifier.
     */
    override fun tracksForSource(sourceId: String): List<LibraryTrack> {
        val overrides = overridesByTrackId()
        return database.libraryTrackQueries
            .selectTracksForSource(sourceId) {
                id,
                srcId,
                sourceLocalKey,
                audioSourceKind,
                audioSourceValue,
                displayName,
                title,
                artist,
                album,
                albumArtist,
                durationMillis,
                sizeBytes,
                modifiedAtEpochMillis,
                lastSeenScanId,
                createdAtEpochMillis,
                updatedAtEpochMillis,
                trackNumber,
                discNumber,
                artworkBytes,
                artworkMimeType,
                replayGainTrackGainDb,
                replayGainTrackPeak,
                replayGainAlbumGainDb,
                replayGainAlbumPeak,
                lyrics ->
                LibraryTrack(
                    id = id,
                    sourceId = srcId,
                    sourceLocalKey = sourceLocalKey,
                    audioSource =
                        audioSourceFrom(audioSourceKind, audioSourceValue),
                    displayName = displayName,
                    title = title,
                    artist = artist,
                    album = album,
                    albumArtist = albumArtist,
                    durationMillis = durationMillis,
                    sizeBytes = sizeBytes,
                    modifiedAtEpochMillis = modifiedAtEpochMillis,
                    lastSeenScanId = lastSeenScanId,
                    createdAtEpochMillis = createdAtEpochMillis,
                    updatedAtEpochMillis = updatedAtEpochMillis,
                    trackNumber = trackNumber?.toInt(),
                    discNumber = discNumber?.toInt(),
                    artworkBytes = artworkBytes,
                    artworkMimeType = artworkMimeType,
                    replayGainTrackGainDb = replayGainTrackGainDb,
                    replayGainTrackPeak = replayGainTrackPeak,
                    replayGainAlbumGainDb = replayGainAlbumGainDb,
                    replayGainAlbumPeak = replayGainAlbumPeak,
                    lyrics = lyrics,
                )
            }
            .executeAsList()
            .map { track -> overrides[track.id]?.applyTo(track) ?: track }
            .sortedWith(
                compareBy<LibraryTrack> { it.title.lowercase() }
                    .thenBy { it.artist.lowercase() })
    }

    /**
     * Returns artwork for the given track, if stored.
     *
     * @param trackId the track identifier.
     */
    override fun artworkForTrack(trackId: String): TrackArtwork? {
        val metadata =
            database.libraryTrackQueries
                .selectArtworkMetadataForTrack(trackId)
                .executeAsOneOrNull() ?: return null
        val byteLength = metadata.artworkByteLength ?: return null
        if (byteLength < 0L || byteLength > MAX_ARTWORK_BYTES.toLong())
            return null
        if (byteLength == 0L)
            return TrackArtwork(
                bytes = ByteArray(0), mimeType = metadata.artworkMimeType)

        val artworkBytes = ByteArray(byteLength.toInt())
        repeat(artworkChunkCount(byteLength)) { chunkIndex ->
            val destinationOffset = chunkIndex * ARTWORK_CHUNK_SIZE_BYTES
            val requestedLength =
                minOf(
                    ARTWORK_CHUNK_SIZE_BYTES,
                    artworkBytes.size - destinationOffset)
            val chunk =
                database.libraryTrackQueries
                    .selectArtworkChunkForTrack(
                        startPosition =
                            (destinationOffset.toLong() + 1L).toString(),
                        chunkLength = requestedLength.toString(),
                        id = trackId,
                    )
                    .executeAsOneOrNull()
                    ?.artworkChunk ?: return null
            if (chunk.size != requestedLength) return null
            chunk.copyInto(
                destination = artworkBytes,
                destinationOffset = destinationOffset,
            )
        }
        return TrackArtwork(
            bytes = artworkBytes, mimeType = metadata.artworkMimeType)
    }

    override fun artworkTrackIds(): Set<String> =
        database.libraryTrackQueries
            .selectTrackIdsWithArtwork()
            .executeAsList()
            .toSet()

    /**
     * Stores a scan session.
     *
     * @param session the session to store.
     */
    override fun insertScanSession(session: ScanSession) {
        database.scanSessionQueries.insertScanSession(
            id = session.id,
            sourceId = session.sourceId,
            status = session.status.name,
            startedAtEpochMillis = session.startedAtEpochMillis,
            completedAtEpochMillis = session.completedAtEpochMillis,
            foldersVisited = session.foldersVisited.toLong(),
            filesVisited = session.filesVisited.toLong(),
            tracksAdded = session.tracksAdded.toLong(),
            tracksUpdated = session.tracksUpdated.toLong(),
            filesSkipped = session.filesSkipped.toLong(),
            changeSummaryJson = session.changeSummary?.encodeScanSummary(),
            terminalMessage = session.terminalMessage,
        )
    }

    /**
     * Updates a stored scan session.
     *
     * @param session the session to update.
     */
    override fun updateScanSession(session: ScanSession) {
        database.scanSessionQueries.updateScanSession(
            status = session.status.name,
            completedAtEpochMillis = session.completedAtEpochMillis,
            foldersVisited = session.foldersVisited.toLong(),
            filesVisited = session.filesVisited.toLong(),
            tracksAdded = session.tracksAdded.toLong(),
            tracksUpdated = session.tracksUpdated.toLong(),
            filesSkipped = session.filesSkipped.toLong(),
            changeSummaryJson = session.changeSummary?.encodeScanSummary(),
            terminalMessage = session.terminalMessage,
            id = session.id,
        )
    }

    /**
     * Stores a scan error.
     *
     * @param error the error to store.
     */
    override fun insertScanError(error: ScanError) {
        database.scanErrorQueries.insertScanError(
            id = error.id,
            scanId = error.scanId,
            sourceLocalKey = error.sourceLocalKey,
            displayPath = error.displayPath,
            reason = error.reason,
            recoverable = if (error.recoverable) 1L else 0L,
            createdAtEpochMillis = error.createdAtEpochMillis,
        )
    }

    /**
     * Returns errors recorded for the given scan.
     *
     * @param scanId the scan identifier.
     */
    override fun scanErrors(scanId: String): List<ScanError> =
        database.scanSessionQueries
            .selectScanErrorsForScan(scanId) {
                id,
                scanId_,
                sourceLocalKey,
                displayPath,
                reason,
                recoverable,
                createdAtEpochMillis ->
                ScanError(
                    id = id,
                    scanId = scanId_,
                    sourceLocalKey = sourceLocalKey,
                    displayPath = displayPath,
                    reason = reason,
                    recoverable = recoverable != 0L,
                    createdAtEpochMillis = createdAtEpochMillis,
                )
            }
            .executeAsList()

    /**
     * Removes tracks not observed by the requested completed scan when that
     * scan is the source's latest completed scan.
     *
     * The requested scan is the authority for deciding which tracks were
     * observed. A discriminated [RemoveMissingTracksResult.Rejected] result
     * identifies why the request was not accepted instead of mutating data.
     *
     * @param sourceId the owning source identifier.
     * @param requestedScanId the completed scan requested as the source of
     *   truth for observed tracks.
     */
    override fun removeMissingTracks(
        sourceId: String,
        requestedScanId: String,
    ): RemoveMissingTracksResult {
        var outcome: RemoveMissingTracksResult =
            RemoveMissingTracksResult.Rejected(
                RemoveMissingTracksRejectionReason.UnknownScan)
        database.transaction {
            if (database.librarySourceQueries
                .selectAllSources()
                .executeAsList()
                .none { it.id == sourceId }) {
                outcome =
                    RemoveMissingTracksResult.Rejected(
                        RemoveMissingTracksRejectionReason.UnknownSource)
                return@transaction
            }
            val requested =
                database.scanSessionQueries
                    .selectScanSessionById(requestedScanId)
                    .executeAsOneOrNull()
            if (requested == null) {
                outcome =
                    RemoveMissingTracksResult.Rejected(
                        RemoveMissingTracksRejectionReason.UnknownScan)
                return@transaction
            }
            if (requested.sourceId != sourceId) {
                outcome =
                    RemoveMissingTracksResult.Rejected(
                        RemoveMissingTracksRejectionReason.ForeignSource)
                return@transaction
            }
            if (requested.status != ScanStatus.Completed.name) {
                outcome =
                    RemoveMissingTracksResult.Rejected(
                        RemoveMissingTracksRejectionReason.NotCompleted)
                return@transaction
            }
            if (requested.completedAtEpochMillis == null) {
                outcome =
                    RemoveMissingTracksResult.Rejected(
                        RemoveMissingTracksRejectionReason
                            .MissingCompletionTimestamp)
                return@transaction
            }
            val latest =
                database.scanSessionQueries
                    .selectLatestCompletedScanForSource(sourceId)
                    .executeAsOneOrNull()
            if (latest == null || latest.id != requestedScanId) {
                outcome =
                    RemoveMissingTracksResult.Rejected(
                        RemoveMissingTracksRejectionReason.StaleCompletedScan)
                return@transaction
            }
            outcome =
                RemoveMissingTracksResult.Removed(
                    database.libraryTrackQueries
                        .removeMissingTracks(sourceId, requestedScanId)
                        .value
                        .toIntSaturated())
        }
        return outcome
    }

    /**
     * Returns only the latest terminal session; callers load errors with
     * [scanErrors].
     */
    override fun latestTerminalScanSession(): ScanSession? =
        database.scanSessionQueries
            .selectLatestTerminalScanSession {
                id,
                sourceId,
                status,
                startedAtEpochMillis,
                completedAtEpochMillis,
                foldersVisited,
                filesVisited,
                tracksAdded,
                tracksUpdated,
                filesSkipped,
                changeSummaryJson,
                terminalMessage ->
                ScanSession(
                    id = id,
                    sourceId = sourceId,
                    status = ScanStatus.valueOf(status),
                    startedAtEpochMillis = startedAtEpochMillis,
                    completedAtEpochMillis = completedAtEpochMillis,
                    foldersVisited = foldersVisited.toIntSaturated(),
                    filesVisited = filesVisited.toIntSaturated(),
                    tracksAdded = tracksAdded.toIntSaturated(),
                    tracksUpdated = tracksUpdated.toIntSaturated(),
                    filesSkipped = filesSkipped.toIntSaturated(),
                    changeSummary = changeSummaryJson?.decodeScanSummary(),
                    terminalMessage = terminalMessage,
                )
            }
            .executeAsOneOrNull()

    override fun latestCompletedScanSession(): ScanSession? =
        database.scanSessionQueries
            .selectLatestCompletedScanSession {
                id,
                sourceId,
                status,
                startedAtEpochMillis,
                completedAtEpochMillis,
                foldersVisited,
                filesVisited,
                tracksAdded,
                tracksUpdated,
                filesSkipped,
                changeSummaryJson,
                terminalMessage ->
                ScanSession(
                    id = id,
                    sourceId = sourceId,
                    status = ScanStatus.valueOf(status),
                    startedAtEpochMillis = startedAtEpochMillis,
                    completedAtEpochMillis = completedAtEpochMillis,
                    foldersVisited = foldersVisited.toIntSaturated(),
                    filesVisited = filesVisited.toIntSaturated(),
                    tracksAdded = tracksAdded.toIntSaturated(),
                    tracksUpdated = tracksUpdated.toIntSaturated(),
                    filesSkipped = filesSkipped.toIntSaturated(),
                    changeSummary = changeSummaryJson?.decodeScanSummary(),
                    terminalMessage = terminalMessage,
                )
            }
            .executeAsOneOrNull()

    /**
     * Removes a source and all of its owned records.
     *
     * @param sourceId the source identifier to remove.
     */
    override fun removeSource(sourceId: String) {
        database.transaction {
            database.scanErrorQueries.removeErrorsForSource(sourceId)
            database.scanSessionQueries.removeSessionsForSource(sourceId)
            database.libraryTrackQueries.removeTracksForSource(sourceId)
            database.librarySourceQueries.removeSource(sourceId)
        }
    }

    /** Clears all stored library records. */
    override fun clearAll() {
        database.transaction {
            database.scanErrorQueries.clearAllErrors()
            database.scanSessionQueries.clearAllSessions()
            database.libraryTrackQueries.clearAllTracks()
            database.librarySourceQueries.clearAllSources()
        }
    }
}

private fun Long.toIntSaturated(): Int =
    coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

// --- Internal helpers ---

private data class DomainTrackRow(
    val id: String,
    val sourceId: String,
    val sourceLocalKey: String,
    val audioSourceKind: String,
    val audioSourceValue: String,
    val displayName: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String?,
    val durationMillis: Long?,
    val sizeBytes: Long?,
    val modifiedAtEpochMillis: Long?,
    val lastSeenScanId: String?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val trackNumber: Long?,
    val discNumber: Long?,
    val artworkBytes: ByteArray?,
    val artworkMimeType: String?,
    val replayGainTrackGainDb: Double?,
    val replayGainTrackPeak: Double?,
    val replayGainAlbumGainDb: Double?,
    val replayGainAlbumPeak: Double?,
    val lyrics: String?,
)

private val AudioSource.kindName: String
    get() =
        when (this) {
            is AudioSource.FilePath -> "FilePath"
            is AudioSource.Uri -> "Uri"
            is AudioSource.FileDescriptor -> "FileDescriptor"
        }

private val AudioSource.stableValue: String
    get() =
        when (this) {
            is AudioSource.FilePath -> path
            is AudioSource.Uri -> value
            is AudioSource.FileDescriptor -> stableKey
        }

/**
 * Rehydrates a persisted audio source. [AudioSource.FileDescriptor] is
 * ephemeral and metadata-only (its fd cannot survive a process), so any
 * historical row stored with kind "FileDescriptor" intentionally loads as a
 * [AudioSource.Uri] carrying the descriptor's stable key (display name); the
 * current scanner never persists a FileDescriptor as a track's playback source.
 */
private fun audioSourceFrom(kind: String, value: String): AudioSource =
    when (kind) {
        "FilePath" -> AudioSource.FilePath(value)
        "Uri" -> AudioSource.Uri(value)
        "FileDescriptor" -> AudioSource.Uri(value)
        else -> AudioSource.Uri(value)
    }
