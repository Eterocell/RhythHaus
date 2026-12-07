package com.eterocell.rhythhaus.library

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.impl.IOSAppLocalSourceAccess
import com.eterocell.rhythhaus.library.impl.PlatformScanEvent
import com.eterocell.rhythhaus.library.impl.createPlatformSourceAccess
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs

@OptIn(ExperimentalForeignApi::class)
class PlatformSourceAccessIosTest {
    @Test
    fun iosFactoryCreatesAppLocalAccessAndReportsMissingSourcesLost() {
        val access = createPlatformSourceAccess()
        assertIs<IOSAppLocalSourceAccess>(access)

        assertEquals(
            LibrarySourceAccessStatus.LostAccess,
            access.accessStatus(
                LibrarySource(
                    id = "missing",
                    platformKind = LibraryPlatformKind.IosAppLocal,
                    displayName = "Music",
                    handle = "/nonexistent-app-local-music-folder",
                    createdAtEpochMillis = 1,
                ),
            ),
        )
        assertEquals(
            LibrarySourceAccessStatus.LostAccess,
            access.accessStatus(
                LibrarySource(
                    id = "jvm",
                    platformKind = LibraryPlatformKind.JvmFolder,
                    displayName = "Music",
                    handle = "/tmp/music",
                    createdAtEpochMillis = 1,
                ),
            ),
        )
    }

    @Test
    fun nonAppLocalSourcesGuardTheirScan() {
        val access = createPlatformSourceAccess()
        assertFails {
            access
                .scan(
                    LibrarySource(
                        id = "jvm",
                        platformKind = LibraryPlatformKind.JvmFolder,
                        displayName = "Music",
                        handle = "/tmp/music",
                        createdAtEpochMillis = 1,
                    ),
                )
                .toList()
        }
    }

    @Test
    fun appLocalScanReportsFolderAndAudioCandidates() {
        val fileManager = NSFileManager.defaultManager
        val folder =
            NSTemporaryDirectory() +
                "rhythhaus-ios-scan-${Random.nextInt(0, Int.MAX_VALUE)}"
        fileManager.createDirectoryAtPath(
            path = folder,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        try {
            assertEquals(true, fileManager.fileExistsAtPath(folder))
            val songPath = "$folder/ 01 First.mp3"
            assertEquals(
                true,
                fileManager.createFileAtPath(
                    path = songPath, contents = null, attributes = null),
            )
            val sidecar =
                fopen("$folder/ 01 First.LRC", "wb")
                    ?: error("Cannot create lyrics fixture")
            try {
                assertTrue(fputs("[00:01.00]First line", sidecar) >= 0)
            } finally {
                fclose(sidecar)
            }
            val coverPath = "$folder/cover.jpg"
            assertEquals(
                true,
                fileManager.createFileAtPath(
                    path = coverPath, contents = null, attributes = null),
            )

            val access = createPlatformSourceAccess()
            val source =
                LibrarySource(
                    id = "ios",
                    platformKind = LibraryPlatformKind.IosAppLocal,
                    displayName = "Music",
                    handle = folder,
                    createdAtEpochMillis = 1,
                )
            assertEquals(
                LibrarySourceAccessStatus.Available,
                access.accessStatus(source),
            )

            val events = access.scan(source).toList()
            val foldersVisited =
                events.filterIsInstance<PlatformScanEvent.FolderVisited>().map {
                    it.displayPath
                }
            assertTrue(
                "Music" in foldersVisited,
                "root folder must be reported with its display name: " +
                    foldersVisited)

            val candidates =
                events
                    .filterIsInstance<PlatformScanEvent.AudioCandidate>()
                    .map { it.candidate }
            val first = candidates.single { it.displayName == " 01 First.mp3" }
            assertEquals("01 First.mp3", first.sourceLocalKey)
            assertEquals("01 First.mp3", first.displayPath)
            assertEquals(
                AudioSource.FilePath(" 01 First.mp3"), first.audioSource)
            assertEquals(
                AudioSource.FilePath(songPath), first.metadataAudioSource)
            assertEquals("[00:01.00]First line", first.sidecarLyrics)

            val skipped =
                events.filterIsInstance<PlatformScanEvent.Skipped>().map {
                    it.sourceLocalKey to it.reason
                }
            assertTrue(
                ("cover.jpg" to "Unsupported audio type") in skipped,
                "unsupported audio files must be skipped: $skipped")
        } finally {
            fileManager.removeItemAtPath(folder, error = null)
        }
    }

    @Test
    fun sidecarMatchingPreservesUnicodeCaseAndStaysInsideEachFolder() {
        val fileManager = NSFileManager.defaultManager
        val folder =
            NSTemporaryDirectory() +
                "rhythhaus-ios-sidecar-${Random.nextInt(0, Int.MAX_VALUE)}"
        assertTrue(fileManager.createDirectoryAtPath(folder, false, null, null))
        try {
            val album = "$folder/album"
            assertTrue(
                fileManager.createDirectoryAtPath(album, false, null, null))
            val song = "Take-\u03c2.mp3"
            assertTrue(
                fileManager.createFileAtPath("$folder/$song", null, null))
            assertTrue(fileManager.createFileAtPath("$album/$song", null, null))
            val lyrics = "[00:01.00]First line"
            val sidecar = checkNotNull(fopen("$folder/take-\u03a3.LRC", "wb"))
            try {
                assertTrue(fputs(lyrics, sidecar) >= 0)
            } finally {
                fclose(sidecar)
            }
            val source =
                LibrarySource(
                    id = "ios-sidecar",
                    platformKind = LibraryPlatformKind.IosAppLocal,
                    displayName = "Music",
                    handle = folder,
                    createdAtEpochMillis = 1,
                )
            val lyricsByTrack =
                createPlatformSourceAccess()
                    .scan(source)
                    .filterIsInstance<PlatformScanEvent.AudioCandidate>()
                    .associate {
                        it.candidate.sourceLocalKey to
                            it.candidate.sidecarLyrics
                    }
            assertEquals(
                mapOf(song to lyrics, "album/$song" to null), lyricsByTrack)
        } finally {
            fileManager.removeItemAtPath(folder, error = null)
        }
    }

    @Test
    fun failedSubdirectoryListingCannotAuthorizeMissingTrackRemoval() {
        val fileManager = NSFileManager.defaultManager
        val folder =
            NSTemporaryDirectory() +
                "rhythhaus-ios-interrupted-scan-${Random.nextInt(0, Int.MAX_VALUE)}"
        val album = "$folder/album"
        assertTrue(
            fileManager.createDirectoryAtPath(
                path = album,
                withIntermediateDirectories = true,
                attributes = null,
                error = null,
            ),
        )
        try {
            assertTrue(
                fileManager.createFileAtPath("$album/song.mp3", null, null))
            val source =
                LibrarySource(
                    id = "ios",
                    platformKind = LibraryPlatformKind.IosAppLocal,
                    displayName = "Music",
                    handle = folder,
                    createdAtEpochMillis = 1,
                )
            val repository = InMemoryLibraryRepository()
            var tick = 0L
            var nextId = 0
            val scanner =
                LibraryScanner(
                    repository,
                    createPlatformSourceAccess(),
                    now = { ++tick }) { kind ->
                        "$kind-${++nextId}"
                    }
            assertEquals(ScanStatus.Completed, scanner.scan(source).status)
            val original = repository.tracksForSource(source.id).single()
            assertEquals("album/song.mp3", original.sourceLocalKey)

            val interrupted =
                scanner.scan(source) { progress ->
                    if (progress.latestItem == "album") {
                        assertTrue(
                            fileManager.moveItemAtPath(
                                album, "$folder/.album", error = null))
                    }
                }

            assertEquals(ScanStatus.Failed, interrupted.status)
            assertTrue(interrupted.terminalMessage.orEmpty().contains("album"))
            assertEquals(
                RemoveMissingTracksResult.Rejected(
                    RemoveMissingTracksRejectionReason.NotCompleted),
                repository.removeMissingTracks(source.id, interrupted.id),
            )
            assertEquals(
                listOf(original), repository.tracksForSource(source.id))
        } finally {
            fileManager.removeItemAtPath(folder, error = null)
        }
    }

    @Test
    fun appLocalScanExcludesHiddenDirectoryContents() {
        val fileManager = NSFileManager.defaultManager
        val folder =
            NSTemporaryDirectory() +
                "rhythhaus-ios-hidden-scan-${Random.nextInt(0, Int.MAX_VALUE)}"
        fileManager.createDirectoryAtPath(
            path = "$folder/.Trash",
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        try {
            assertTrue(
                fileManager.createFileAtPath(
                    path = "$folder/visible.mp3",
                    contents = null,
                    attributes = null,
                ),
            )
            assertTrue(
                fileManager.createFileAtPath(
                    path = "$folder/.Trash/duplicate.mp3",
                    contents = null,
                    attributes = null,
                ),
            )
            val source =
                LibrarySource(
                    id = "ios",
                    platformKind = LibraryPlatformKind.IosAppLocal,
                    displayName = "Music",
                    handle = folder,
                    createdAtEpochMillis = 1,
                )

            val events = createPlatformSourceAccess().scan(source).toList()

            assertEquals(
                listOf("visible.mp3"),
                events
                    .filterIsInstance<PlatformScanEvent.AudioCandidate>()
                    .map { it.candidate.sourceLocalKey },
            )
            assertTrue(
                events
                    .filterIsInstance<PlatformScanEvent.FolderVisited>()
                    .none { it.displayPath == ".Trash" },
            )
        } finally {
            fileManager.removeItemAtPath(folder, error = null)
        }
    }
}
