package com.eterocell.rhythhaus.library

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.impl.AudioMetadata
import com.eterocell.rhythhaus.library.impl.AudioMetadataReader
import com.eterocell.rhythhaus.library.impl.PlatformAudioScanner
import com.eterocell.rhythhaus.library.impl.PlatformScanEvent
import com.eterocell.rhythhaus.library.impl.resolvePathForMetadata
import kotlin.coroutines.cancellation.CancellationException

/** Scans a library source into repository tracks, sessions, and errors. */
class LibraryScanner(
    private val repository: LibraryRepository,
    private val platformScanner: PlatformAudioScanner,
    private val metadataReader: AudioMetadataReader = AudioMetadataReader(),
    private val now: () -> Long,
    private val idFactory: (String) -> String,
) {
    /**
     * Scans the given source and reports progress through [onProgress].
     *
     * @param source the library source to scan.
     * @param isCancelled whether the caller requests cancellation.
     * @param onProgress receives scan progress after each state change.
     */
    fun scan(
        source: LibrarySource,
        isCancelled: () -> Boolean = { false },
        onProgress: (ScanProgress) -> Unit = {},
    ): ScanSession {
        val previousTracks = repository.tracksForSource(source.id)
        val previousByKey = previousTracks.associateBy { it.sourceLocalKey }
        val observedKeys = linkedSetOf<String>()
        val addedDetails = mutableListOf<String>()
        val modifiedDetails = mutableListOf<String>()
        var addedCount = 0
        var modifiedCount = 0
        var unchangedCount = 0
        val scanId = idFactory("scan")
        var session =
            ScanSession(
                id = scanId,
                sourceId = source.id,
                status = ScanStatus.Scanning,
                startedAtEpochMillis = now(),
            )

        repository.upsertSource(source)
        repository.insertScanSession(session)
        onProgress(ScanProgress(session = session))

        return try {
            for (event in platformScanner.scan(source)) {
                if (isCancelled()) {
                    if (event is PlatformScanEvent.AudioCandidate) {
                        event.candidate.cleanupMetadataAudioSource?.invoke()
                    }
                    session = session.cancelled()
                    repository.updateScanSession(session)
                    onProgress(ScanProgress(session = session))
                    return session
                }

                session =
                    when (event) {
                        is PlatformScanEvent.FolderVisited ->
                            session.copy(
                                foldersVisited = session.foldersVisited + 1,
                            )

                        is PlatformScanEvent.Skipped -> {
                            if (event.identityObserved ||
                                (source.platformKind ==
                                    LibraryPlatformKind
                                        .AndroidMediaStoreAudio &&
                                    event.recoverable)) {
                                observedKeys += event.sourceLocalKey
                                repository.markTrackSeen(
                                    source.id, event.sourceLocalKey, scanId)
                                if (previousByKey.containsKey(
                                    event.sourceLocalKey)) {
                                    unchangedCount++
                                }
                            }
                            session.recordSkipped(scanId, event)
                        }

                        is PlatformScanEvent.AudioCandidate ->
                            session
                                .importCandidate(scanId, event.candidate)
                                .also {
                                    val candidate = event.candidate
                                    observedKeys += candidate.sourceLocalKey
                                    val previous =
                                        previousByKey[candidate.sourceLocalKey]
                                    when {
                                        previous == null -> {
                                            addedCount++
                                            if (addedDetails.size <
                                                SUMMARY_DETAIL_LIMIT) {
                                                addedDetails +=
                                                    candidate.displayPath
                                            }
                                        }
                                        (previous.sizeBytes != null &&
                                            candidate.sizeBytes != null &&
                                            previous.sizeBytes !=
                                                candidate.sizeBytes) ||
                                            (previous.modifiedAtEpochMillis !=
                                                null &&
                                                candidate
                                                    .modifiedAtEpochMillis !=
                                                    null &&
                                                previous
                                                    .modifiedAtEpochMillis !=
                                                    candidate
                                                        .modifiedAtEpochMillis) -> {
                                            modifiedCount++
                                            if (modifiedDetails.size <
                                                SUMMARY_DETAIL_LIMIT) {
                                                modifiedDetails +=
                                                    candidate.displayPath
                                            }
                                        }
                                        else -> unchangedCount++
                                    }
                                }
                    }
                repository.updateScanSession(session)
                onProgress(
                    ScanProgress(
                        session = session, latestItem = event.displayPath))
            }

            if (isCancelled()) {
                session = session.cancelled()
            } else {
                val completedAt = now()
                val isMediaStore =
                    source.platformKind ==
                        LibraryPlatformKind.AndroidMediaStoreAudio
                var missingCount = 0
                val missingDetails = buildList {
                    for (track in previousTracks) {
                        val key = track.sourceLocalKey
                        if (key !in observedKeys) {
                            missingCount++
                            if (size < SUMMARY_DETAIL_LIMIT) {
                                add(
                                    if (isMediaStore)
                                        "${track.displayName} ($key)"
                                    else key)
                            }
                        }
                    }
                }
                session =
                    session.copy(
                        status = ScanStatus.Completed,
                        completedAtEpochMillis = completedAt,
                        changeSummary =
                            ScanChangeSummary(
                                addedCount = addedCount,
                                modifiedCount = modifiedCount,
                                unchangedCount = unchangedCount,
                                missingCount = missingCount,
                                addedDetails = addedDetails,
                                modifiedDetails = modifiedDetails,
                                missingDetails = missingDetails,
                            ),
                    )
                repository.upsertSource(
                    source.copy(lastScanAtEpochMillis = completedAt))
            }
            repository.updateScanSession(session)
            onProgress(ScanProgress(session = session))
            session
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            session =
                session.copy(
                    status = ScanStatus.Failed,
                    completedAtEpochMillis = now(),
                    terminalMessage =
                        throwable.message
                            ?: throwable::class.simpleName
                            ?: "Scan failed",
                )
            repository.updateScanSession(session)
            onProgress(ScanProgress(session = session))
            session
        }
    }

    private val PlatformScanEvent.displayPath: String
        get() =
            when (this) {
                is PlatformScanEvent.AudioCandidate -> candidate.displayPath
                is PlatformScanEvent.FolderVisited -> displayPath
                is PlatformScanEvent.Skipped -> displayPath
            }

    private fun ScanSession.recordSkipped(
        scanId: String,
        event: PlatformScanEvent.Skipped,
    ): ScanSession {
        repository.insertScanError(
            ScanError(
                id = idFactory("scan-error"),
                scanId = scanId,
                sourceLocalKey = event.sourceLocalKey,
                displayPath = event.displayPath,
                reason = event.reason,
                recoverable = event.recoverable,
                createdAtEpochMillis = now(),
            ),
        )
        return copy(
            filesVisited = filesVisited + 1,
            filesSkipped = filesSkipped + 1,
        )
    }

    private fun ScanSession.importCandidate(
        scanId: String,
        candidate: AudioScanCandidate,
    ): ScanSession {
        val track =
            candidate.toLibraryTrack(
                scanId = scanId,
                timestamp = now(),
                trackId = idFactory("track"),
                metadataReader = metadataReader,
            )
        return when (repository.upsertTrack(track)) {
            TrackUpsertResult.Added ->
                copy(
                    filesVisited = filesVisited + 1,
                    tracksAdded = tracksAdded + 1,
                )

            TrackUpsertResult.Updated ->
                copy(
                    filesVisited = filesVisited + 1,
                    tracksUpdated = tracksUpdated + 1,
                )
        }
    }

    private fun ScanSession.cancelled(): ScanSession =
        copy(
            status = ScanStatus.Cancelled,
            completedAtEpochMillis = now(),
            terminalMessage = "Scan cancelled",
        )
}

private const val SUMMARY_DETAIL_LIMIT = 100
private const val MAX_STORED_LYRICS_BYTES = 512 * 1024

private fun AudioScanCandidate.toLibraryTrack(
    scanId: String,
    timestamp: Long,
    trackId: String,
    metadataReader: AudioMetadataReader,
): LibraryTrack =
    try {
        val resolvedSource =
            when (val source = metadataAudioSource) {
                is AudioSource.FilePath ->
                    source.copy(path = resolvePathForMetadata(source.path))
                is AudioSource.FileDescriptor -> source
                is AudioSource.Uri -> source
            }
        val metadata = metadataReader.readOrNull(resolvedSource)
        LibraryTrack(
            id = trackId,
            sourceId = sourceId,
            sourceLocalKey = sourceLocalKey,
            audioSource = audioSource,
            displayName = displayName,
            title = metadata?.title ?: displayName.fallbackTitle(),
            artist = metadata?.artist ?: "Local file",
            album = metadata?.album ?: "Imported audio",
            durationMillis = metadata?.durationMillis,
            sizeBytes = sizeBytes,
            modifiedAtEpochMillis = modifiedAtEpochMillis,
            lastSeenScanId = scanId,
            createdAtEpochMillis = timestamp,
            updatedAtEpochMillis = timestamp,
            trackNumber = metadata?.trackNumber,
            discNumber = metadata?.discNumber,
            artworkBytes = metadata?.artworkBytes,
            artworkMimeType = metadata?.artworkMimeType,
            replayGainTrackGainDb = metadata?.replayGainTrackGainDb,
            replayGainTrackPeak = metadata?.replayGainTrackPeak,
            replayGainAlbumGainDb = metadata?.replayGainAlbumGainDb,
            replayGainAlbumPeak = metadata?.replayGainAlbumPeak,
            lyrics =
                sidecarLyrics?.toStoredLyricsOrNull()
                    ?: metadata?.lyrics?.toStoredLyricsOrNull(),
            albumArtist = metadata?.albumArtist,
        )
    } finally {
        cleanupMetadataAudioSource?.invoke()
    }

private fun AudioMetadataReader.readOrNull(
    source: AudioSource
): AudioMetadata? =
    try {
        read(source)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }

private fun String.toStoredLyricsOrNull(): String? {
    val trimmed = trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.length > MAX_STORED_LYRICS_BYTES) return null
    return trimmed.takeIf {
        it.encodeToByteArray().size <= MAX_STORED_LYRICS_BYTES
    }
}

private fun String.fallbackTitle(): String =
    substringBeforeLast('.', missingDelimiterValue = this)
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
        .ifBlank { "Untitled audio" }
