package com.eterocell.rhythhaus.library

/**
 * In-memory [LibraryRepository] reference implementation used as a cross-module
 * test double (Shared orchestration tests construct it directly) and for
 * non-persistent flows. It stays public because it is a required shared-test
 * consumer, not because it is part of the production boundary; it exposes no
 * database type.
 */
class InMemoryLibraryRepository : LibraryRepository {
    private val sources = linkedMapOf<String, LibrarySource>()
    private val tracks = linkedMapOf<String, LibraryTrack>()
    private val metadataOverrides =
        mutableMapOf<String, TrackMetadataOverride>()
    private val favoriteIds = linkedSetOf<String>()
    private val playHistory = linkedMapOf<String, TrackPlayHistory>()
    private val scanSessions = linkedMapOf<String, ScanSession>()
    private val scanErrors = mutableListOf<ScanError>()

    /**
     * Stores or updates the given source.
     *
     * @param source the source to store.
     */
    override fun upsertSource(source: LibrarySource) {
        sources[source.id] = source
    }

    /** Returns all stored sources. */
    override fun sources(): List<LibrarySource> = sources.values.toList()

    override fun rebindSource(
        sourceId: String,
        replacement: LibrarySource,
    ): SourceRebindResult {
        val current =
            sources[sourceId] ?: return SourceRebindResult.UnknownSource
        if (current.platformKind != replacement.platformKind)
            return SourceRebindResult.PlatformMismatch
        if (sources.values.any {
            it.id != sourceId && it.handle == replacement.handle
        })
            return SourceRebindResult.HandleConflict
        val rebound =
            current.copy(
                displayName = replacement.displayName,
                handle = replacement.handle,
                lastScanAtEpochMillis = null,
                accessStatus = LibrarySourceAccessStatus.Available,
            )
        sources[sourceId] = rebound
        return SourceRebindResult.Rebound(rebound)
    }

    /**
     * Stores or updates the given track.
     *
     * @param track the track to store.
     */
    override fun upsertTrack(track: LibraryTrack): TrackUpsertResult {
        require(sources.containsKey(track.sourceId)) {
            "Unknown source: ${track.sourceId}"
        }
        val existing =
            tracks.values.firstOrNull {
                it.sourceId == track.sourceId &&
                    it.sourceLocalKey == track.sourceLocalKey
            }
        return if (existing == null) {
            require(
                tracks[track.id]?.let {
                    it.sourceId == track.sourceId &&
                        it.sourceLocalKey == track.sourceLocalKey
                } != false) {
                    "Track id ${track.id} already belongs to another track"
                }
            tracks[track.id] = track
            TrackUpsertResult.Added
        } else {
            tracks[existing.id] =
                track.copy(
                    id = existing.id,
                    createdAtEpochMillis = existing.createdAtEpochMillis,
                )
            TrackUpsertResult.Updated
        }
    }

    override fun markTrackSeen(
        sourceId: String,
        sourceLocalKey: String,
        scanId: String
    ) {
        val track =
            tracks.values.firstOrNull {
                it.sourceId == sourceId && it.sourceLocalKey == sourceLocalKey
            } ?: return
        tracks[track.id] = track.copy(lastSeenScanId = scanId)
    }

    /** Returns all tracks sorted by title, then artist. */
    override fun tracks(): List<LibraryTrack> = projectedTracks(null)

    private fun projectedTracks(sourceId: String?): List<LibraryTrack> =
        tracks.values
            .asSequence()
            .filter { sourceId == null || it.sourceId == sourceId }
            .map { track ->
                metadataOverrides[track.id]?.applyTo(track) ?: track
            }
            .sortedWith(
                compareBy<LibraryTrack> { it.title.lowercase() }
                    .thenBy { it.artist.lowercase() },
            )
            .map { it.withoutArtwork() }
            .toList()

    override fun metadataForTrack(trackId: String): TrackMetadataEditorData? =
        tracks[trackId]?.let { track ->
            TrackMetadataEditorData(
                scannedTrack = track.withoutArtwork(),
                overrides =
                    metadataOverrides[trackId] ?: TrackMetadataOverride(),
            )
        }

    override fun setTrackMetadataOverride(
        trackId: String,
        overrides: TrackMetadataOverride
    ): Boolean {
        val normalized = overrides.normalizedForStorage()
        if (!tracks.containsKey(trackId)) return false
        if (normalized == TrackMetadataOverride())
            metadataOverrides.remove(trackId)
        else metadataOverrides[trackId] = normalized
        return true
    }

    override fun favoriteTrackIds(): Set<String> = favoriteIds.toSet()

    override fun playHistory(): Map<String, TrackPlayHistory> =
        playHistory.toMap()

    override fun recordTrackPlayed(
        trackId: String,
        playedAtEpochMillis: Long,
    ): Boolean {
        if (!tracks.containsKey(trackId)) return false
        val existing = playHistory[trackId]
        playHistory[trackId] =
            TrackPlayHistory(
                trackId = trackId,
                playCount = (existing?.playCount ?: 0L) + 1L,
                lastPlayedAtEpochMillis = playedAtEpochMillis,
            )
        return true
    }

    override fun setTrackFavorite(trackId: String, favorite: Boolean): Boolean {
        if (!tracks.containsKey(trackId)) return false
        if (favorite) {
            favoriteIds += trackId
        } else {
            favoriteIds -= trackId
        }
        return true
    }

    /**
     * Returns tracks belonging to the given source.
     *
     * @param sourceId the owning source identifier.
     */
    override fun tracksForSource(sourceId: String): List<LibraryTrack> =
        projectedTracks(sourceId)

    /**
     * Returns artwork for the given track, if stored.
     *
     * @param trackId the track identifier.
     */
    override fun artworkForTrack(trackId: String): TrackArtwork? {
        val track = tracks[trackId] ?: return null
        val bytes = track.artworkBytes ?: return null
        return TrackArtwork(bytes = bytes, mimeType = track.artworkMimeType)
    }

    override fun artworkTrackIds(): Set<String> =
        tracks.values
            .asSequence()
            .filter { it.artworkBytes?.isNotEmpty() == true }
            .map { it.id }
            .toSet()

    /**
     * Stores a scan session.
     *
     * @param session the session to store.
     */
    override fun insertScanSession(session: ScanSession) {
        require(sources.containsKey(session.sourceId)) {
            "Unknown source: ${session.sourceId}"
        }
        scanSessions[session.id] = session
    }

    /**
     * Updates a stored scan session.
     *
     * @param session the session to update.
     */
    override fun updateScanSession(session: ScanSession) {
        val existing = scanSessions[session.id] ?: return
        scanSessions[session.id] =
            existing.copy(
                status = session.status,
                completedAtEpochMillis = session.completedAtEpochMillis,
                foldersVisited = session.foldersVisited,
                filesVisited = session.filesVisited,
                tracksAdded = session.tracksAdded,
                tracksUpdated = session.tracksUpdated,
                filesSkipped = session.filesSkipped,
                changeSummary = session.changeSummary,
                terminalMessage = session.terminalMessage,
            )
    }

    /**
     * Stores a scan error.
     *
     * @param error the error to store.
     */
    override fun insertScanError(error: ScanError) {
        require(scanSessions.containsKey(error.scanId)) {
            "Unknown scan: ${error.scanId}"
        }
        scanErrors += error
    }

    /**
     * Returns errors recorded for the given scan.
     *
     * @param scanId the scan identifier.
     */
    override fun scanErrors(scanId: String): List<ScanError> =
        scanErrors
            .filter {
                it.scanId == scanId
            }
            .sortedWith(
                compareBy<ScanError> { it.createdAtEpochMillis }
                    .thenBy { it.id })

    /**
     * Removes tracks not observed by the latest scan of a source.
     *
     * @param sourceId the owning source identifier.
     * @param latestScanId the latest scan identifier for the source.
     */
    override fun removeMissingTracks(
        sourceId: String,
        requestedScanId: String,
    ): RemoveMissingTracksResult {
        if (!sources.containsKey(sourceId)) {
            return RemoveMissingTracksResult.Rejected(
                RemoveMissingTracksRejectionReason.UnknownSource)
        }
        val requested =
            scanSessions[requestedScanId]
                ?: return RemoveMissingTracksResult.Rejected(
                    RemoveMissingTracksRejectionReason.UnknownScan)
        if (requested.sourceId != sourceId) {
            return RemoveMissingTracksResult.Rejected(
                RemoveMissingTracksRejectionReason.ForeignSource)
        }
        if (requested.status != ScanStatus.Completed) {
            return RemoveMissingTracksResult.Rejected(
                RemoveMissingTracksRejectionReason.NotCompleted)
        }
        if (requested.completedAtEpochMillis == null) {
            return RemoveMissingTracksResult.Rejected(
                RemoveMissingTracksRejectionReason.MissingCompletionTimestamp)
        }
        val latest =
            scanSessions.values
                .filter {
                    it.sourceId == sourceId &&
                        it.status == ScanStatus.Completed &&
                        it.completedAtEpochMillis != null
                }
                .maxWithOrNull(scanSessionAuthorityComparator)!!
        if (latest.id != requestedScanId) {
            return RemoveMissingTracksResult.Rejected(
                RemoveMissingTracksRejectionReason.StaleCompletedScan)
        }
        val ids =
            tracks.values
                .filter {
                    it.sourceId == sourceId &&
                        it.lastSeenScanId != requestedScanId
                }
                .map { it.id }
        ids.forEach {
            tracks.remove(it)
            metadataOverrides.remove(it)
            favoriteIds.remove(it)
            playHistory.remove(it)
        }
        return RemoveMissingTracksResult.Removed(ids.size)
    }

    override fun latestTerminalScanSession(): ScanSession? =
        scanSessions.values
            .filter { it.status.isTerminal }
            .maxWithOrNull(scanSessionTerminalComparator)

    override fun latestCompletedScanSession(): ScanSession? =
        scanSessions.values
            .filter {
                it.status == ScanStatus.Completed &&
                    it.completedAtEpochMillis != null
            }
            .maxWithOrNull(scanSessionAuthorityComparator)

    /**
     * Removes a source and all of its owned records.
     *
     * @param sourceId the source identifier to remove.
     */
    override fun removeSource(sourceId: String) {
        val scanIds =
            scanSessions.values
                .filter { it.sourceId == sourceId }
                .mapTo(mutableSetOf()) { it.id }
        scanErrors.removeAll { it.scanId in scanIds }
        scanIds.forEach { scanSessions.remove(it) }
        favoriteIds.removeAll { trackId ->
            tracks[trackId]?.sourceId == sourceId
        }
        playHistory.keys.removeAll { trackId ->
            tracks[trackId]?.sourceId == sourceId
        }
        tracks.entries.removeAll { it.value.sourceId == sourceId }
        metadataOverrides.keys.retainAll(tracks.keys)
        sources.remove(sourceId)
    }

    /** Clears all stored library records. */
    override fun clearAll() {
        sources.clear()
        tracks.clear()
        metadataOverrides.clear()
        favoriteIds.clear()
        playHistory.clear()
        scanSessions.clear()
        scanErrors.clear()
    }
}

private val scanSessionAuthorityComparator =
    compareBy<ScanSession> {
            it.completedAtEpochMillis ?: Long.MIN_VALUE
        }
        .thenBy { it.startedAtEpochMillis }
        .thenBy { it.id }

private val scanSessionTerminalComparator =
    compareBy<ScanSession> {
            it.completedAtEpochMillis ?: it.startedAtEpochMillis
        }
        .thenBy { it.startedAtEpochMillis }
        .thenBy { it.id }

private fun LibraryTrack.withoutArtwork(): LibraryTrack =
    copy(
        artworkBytes = null,
        artworkMimeType = null,
    )
