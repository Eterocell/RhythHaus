package com.eterocell.rhythhaus.library

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExistingDatabaseMigrationTest {
    @Test
    fun newerSchemaIsRejectedWithoutRewritingItsVersion() {
        val file =
            Files.createTempFile("rhythhaus-newer-schema", ".db").toFile()
        val newerVersion = RhythHausDatabase.Schema.version + 1L
        try {
            DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")
                .use { connection ->
                    connection.createStatement().use { statement ->
                        statement.execute("PRAGMA user_version = $newerVersion")
                    }
                }
            val failure =
                assertFailsWith<IllegalStateException> {
                    LibraryDatabase(file).driver
                }
            assertTrue(
                failure.message.orEmpty().contains("newer than supported"))
            DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")
                .use { connection ->
                    connection.createStatement().use { statement ->
                        statement.executeQuery("PRAGMA user_version").use {
                            result ->
                            assertTrue(result.next())
                            assertEquals(newerVersion, result.getLong(1))
                        }
                    }
                }
        } finally {
            file.delete()
        }
    }

    @Test
    fun unrecognizedUnversionedDatabaseReportsItsTables() {
        val file =
            Files.createTempFile("rhythhaus-unknown-schema", ".db").toFile()
        try {
            DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")
                .use { connection ->
                    connection.createStatement().use { statement ->
                        statement.execute(
                            "CREATE TABLE old_library (id INTEGER)")
                    }
                }
            val failure =
                assertFailsWith<IllegalStateException> {
                    LibraryDatabase(file).driver
                }
            assertTrue(failure.message.orEmpty().contains("old_library"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun versionSevenAndUnversionedSummaryDatabasesPreserveUserStateThroughMigrationAndReopen() {
        for (priorVersion in listOf(7, 0)) {
            val file = copyVersionSevenDatabase(priorVersion)
            try {
                LibraryDatabase(file).let { migrated ->
                    try {
                        assertMigratedReplayGainUserState(migrated)
                    } finally {
                        migrated.driver.close()
                    }
                }
                LibraryDatabase(file).let { reopened ->
                    try {
                        assertMigratedReplayGainUserState(reopened)
                    } finally {
                        reopened.driver.close()
                    }
                }
            } finally {
                file.delete()
            }
        }
    }

    @Test
    fun unversionedHistoryDatabaseBootstrapsAsFourBeforeSmartMigration() {
        val file =
            Files.createTempFile("rhythhaus-v4-unversioned", ".db").toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/4.db").toPath(),
            file.toPath(),
            StandardCopyOption.REPLACE_EXISTING)
        seedVersionTwoLibrary(file)
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use {
            connection ->
            connection.createStatement().use { statement ->
                statement.execute("PRAGMA user_version = 0")
            }
        }
        val database = LibraryDatabase(file)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(database.driver))
            assertEquals(
                "legacy-track",
                database.database.playlistQueries
                    .selectEntries("playlist-1")
                    .executeAsOne()
                    .trackId)
            assertTrue(
                database.database.smartPlaylistQueries
                    .selectAll()
                    .executeAsList()
                    .isEmpty())
        } finally {
            database.driver.close()
            file.delete()
        }
    }

    @Test
    fun versionFourFixtureMigratesPreservingPlayHistoryAndPlaylistRows() {
        val file = Files.createTempFile("rhythhaus-v4", ".db").toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/4.db").toPath(),
            file.toPath(),
            StandardCopyOption.REPLACE_EXISTING)
        seedVersionTwoLibrary(file)
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use {
            connection ->
            connection.createStatement().use { statement ->
                statement.execute(
                    "INSERT INTO track_play_history(trackId, playCount, lastPlayedAtEpochMillis) VALUES ('legacy-track', 2, 100)")
            }
        }
        val database = LibraryDatabase(file)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(database.driver))
            assertEquals(
                "legacy-track",
                database.database.playlistQueries
                    .selectEntries("playlist-1")
                    .executeAsOne()
                    .trackId)
            assertEquals(
                2L,
                database.database.trackPlayHistoryQueries
                    .selectPlayHistory()
                    .executeAsOne()
                    .playCount)
            assertTrue(
                database.database.smartPlaylistQueries
                    .selectAll()
                    .executeAsList()
                    .isEmpty())
        } finally {
            database.driver.close()
            file.delete()
        }
    }

    @Test
    fun versionOneFixtureMigratesWithoutLosingRowsAndPreservesForeignKeys() {
        val databaseFile = copyVersionOneDatabase()
        assertEquals(1L, jdbcUserVersion(databaseFile))
        seedVersionOneLibrary(databaseFile)

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            val database = libraryDatabase.database
            assertEquals(
                "source-1",
                database.librarySourceQueries
                    .selectAllSources()
                    .executeAsOne()
                    .id)
            assertEquals(
                "legacy-track",
                database.libraryTrackQueries
                    .selectAllTracks()
                    .executeAsOne()
                    .id)
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))

            database.playlistQueries.insertPlaylist(
                "playlist-1", "Migrated", 1, 1)
            database.playlistQueries.insertEntry(
                "entry-1", "playlist-1", "legacy-track", 0, 1)
            assertEquals(
                "legacy-track",
                database.playlistQueries
                    .selectEntries("playlist-1")
                    .executeAsOne()
                    .trackId)
            assertFails {
                database.playlistQueries.insertEntry(
                    "invalid", "playlist-1", "missing-track", 1, 1)
            }

            database.libraryTrackQueries.removeTracksForSource("source-1")
            assertTrue(
                database.playlistQueries
                    .selectEntries("playlist-1")
                    .executeAsList()
                    .isEmpty())
            assertTrue(
                database.trackFavoriteQueries
                    .selectFavoriteTrackIds()
                    .executeAsList()
                    .isEmpty())
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun versionTwoFixtureMigratesWithoutLosingTrackAndPlaylistRows() {
        val databaseFile = copyVersionTwoDatabase()
        assertEquals(2L, jdbcUserVersion(databaseFile))
        seedVersionTwoLibrary(databaseFile)

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            val database = libraryDatabase.database
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
            assertEquals(
                "legacy-track",
                database.libraryTrackQueries
                    .selectAllTracks()
                    .executeAsOne()
                    .id)
            assertEquals(
                "legacy-track",
                database.playlistQueries
                    .selectEntries("playlist-1")
                    .executeAsOne()
                    .trackId)
            assertTrue(
                database.trackFavoriteQueries
                    .selectFavoriteTrackIds()
                    .executeAsList()
                    .isEmpty())
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun migrationFromVersionThreePreservesTracksAndStartsWithNoHistory() {
        val databaseFile = copyVersionThreeDatabase()
        assertEquals(3L, jdbcUserVersion(databaseFile))
        seedVersionTwoLibrary(databaseFile)

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            val database = libraryDatabase.database
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
            assertEquals(
                "legacy-track",
                database.libraryTrackQueries
                    .selectAllTracks()
                    .executeAsOne()
                    .id)
            assertTrue(
                database.trackPlayHistoryQueries
                    .selectPlayHistory()
                    .executeAsList()
                    .isEmpty())
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun legacyVersionZeroDatabaseBootstrapsAtTheCurrentSchemaVersion() {
        val databaseFile =
            Files.createTempFile("rhythhaus-legacy-v0", ".db").toFile()
        databaseFile.delete()
        val rawDriver =
            JdbcSqliteDriver("jdbc:sqlite:${databaseFile.absolutePath}")
        try {
            RhythHausDatabase.Schema.create(rawDriver).value
            rawDriver.execute(
                null,
                "INSERT INTO library_source(id, platformKind, displayName, handle, createdAtEpochMillis, accessStatus) VALUES ('source-1', 'JvmFolder', 'Music', '/Music', 1, 'Available')",
                0,
            )
            rawDriver.execute(
                null,
                "INSERT INTO library_track(id, sourceId, sourceLocalKey, audioSourceKind, audioSourceValue, displayName, title, artist, album, createdAtEpochMillis, updatedAtEpochMillis) VALUES ('legacy-track', 'source-1', 'legacy.mp3', 'FilePath', '/Music/legacy.mp3', 'legacy.mp3', 'Legacy', 'Artist', 'Album', 1, 2)",
                0,
            )
        } finally {
            rawDriver.close()
        }

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            assertEquals(
                "source-1",
                libraryDatabase.database.librarySourceQueries
                    .selectAllSources()
                    .executeAsOne()
                    .id)
            assertEquals(
                "legacy-track",
                libraryDatabase.database.libraryTrackQueries
                    .selectAllTracks()
                    .executeAsOne()
                    .id)
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun unversionedPreSummaryMetadataOverrideDatabaseMigratesThroughVersionSix() {
        val databaseFile =
            Files.createTempFile("rhythhaus-pre-summary-metadata-v0", ".db")
                .toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/4.db").toPath(),
            databaseFile.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        seedVersionTwoLibrary(databaseFile)
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute(
                        "CREATE TABLE smart_playlist (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, ruleKind TEXT NOT NULL, argument TEXT, secondArgument TEXT, itemCount INTEGER, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL)")
                    statement.execute(
                        "CREATE TABLE track_metadata_override (trackId TEXT NOT NULL PRIMARY KEY REFERENCES library_track(id) ON DELETE CASCADE, title TEXT, artist TEXT, album TEXT, trackNumber INTEGER CHECK (trackNumber IS NULL OR trackNumber > 0), discNumber INTEGER CHECK (discNumber IS NULL OR discNumber > 0))")
                    statement.execute(
                        "INSERT INTO track_metadata_override(trackId, title, artist, album, trackNumber, discNumber) VALUES ('legacy-track', 'Edited', NULL, NULL, NULL, NULL)")
                    statement.execute("PRAGMA user_version = 0")
                }
            }

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver),
            )
            assertEquals(
                "Edited",
                libraryDatabase.database.trackMetadataOverrideQueries
                    .selectOverrideForTrack("legacy-track")
                    .executeAsOne()
                    .title,
            )
            assertTrue(
                hasColumn(databaseFile, "scan_session", "changeSummaryJson"))
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun versionTenFixtureMigratesPlaybackSessionTablesWithoutTouchingLibraryRows() {
        val databaseFile = copyVersionTenDatabase()
        seedVersionTwoLibrary(databaseFile)
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("PRAGMA user_version = 10")
                }
            }

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
            val database = libraryDatabase.database
            assertNull(
                database.playbackSessionQueries
                    .selectSessionMeta()
                    .executeAsOneOrNull())
            assertTrue(
                database.playbackSessionQueries
                    .selectQueueEntries()
                    .executeAsList()
                    .isEmpty())

            database.playbackSessionQueries.upsertSessionMeta(
                "occurrence-0", 12L, "StopAfterQueue", "Off")
            database.playbackSessionQueries.insertQueueEntry(
                "occurrence-0", 0L, "legacy-track")
            database.playbackSessionQueries.updatePositionForOccurrence(
                34L, "occurrence-0")

            assertEquals(
                "legacy-track",
                database.playbackSessionQueries
                    .selectQueueEntries()
                    .executeAsOne()
                    .trackId)
            assertEquals(
                34L,
                database.playbackSessionQueries
                    .selectSessionMeta()
                    .executeAsOne()
                    .positionMillis)
            assertEquals(
                "legacy-track",
                database.libraryTrackQueries
                    .selectAllTracks()
                    .executeAsOne()
                    .id)
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun unversionedVersionTenDatabaseBootstrapsPlaybackSessionTables() {
        val databaseFile = copyVersionTenDatabase()
        seedVersionTwoLibrary(databaseFile)

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
            assertTrue(
                libraryDatabase.database.playbackSessionQueries
                    .selectQueueEntries()
                    .executeAsList()
                    .isEmpty())
            assertEquals(
                "legacy-track",
                libraryDatabase.database.libraryTrackQueries
                    .selectAllTracks()
                    .executeAsOne()
                    .id)
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun versionTenFixtureAddsNullableAlbumArtistAndReopensWithArchivedValue() {
        val databaseFile = copyVersionTenDatabase()
        seedVersionTwoLibrary(databaseFile)
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("PRAGMA user_version = 10")
                }
            }

        LibraryDatabase(databaseFile).let { migrated ->
            try {
                assertEquals(
                    RhythHausDatabase.Schema.version,
                    driverUserVersion(migrated.driver))
                assertTrue(
                    hasColumn(databaseFile, "library_track", "albumArtist"))
                assertNull(
                    migrated.database.libraryTrackQueries
                        .selectAllTracks()
                        .executeAsOne()
                        .albumArtist)
            } finally {
                migrated.driver.close()
            }
        }
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute(
                        "UPDATE library_track SET albumArtist = 'Various Artists' WHERE id = 'legacy-track'")
                }
            }
        LibraryDatabase(databaseFile).let { reopened ->
            try {
                assertEquals(
                    "Various Artists",
                    reopened.database.libraryTrackQueries
                        .selectAllTracks()
                        .executeAsOne()
                        .albumArtist)
            } finally {
                reopened.driver.close()
                databaseFile.delete()
            }
        }
    }

    @Test
    fun freshCurrentDatabaseReopensAtCurrentSchemaVersion() {
        val databaseFile =
            Files.createTempFile("rhythhaus-fresh-current", ".db")
                .toFile()
                .also(File::delete)

        LibraryDatabase(databaseFile).let { fresh ->
            try {
                assertEquals(
                    RhythHausDatabase.Schema.version,
                    driverUserVersion(fresh.driver),
                )
                assertTrue(
                    hasColumn(
                        databaseFile, "scan_session", "changeSummaryJson"))
            } finally {
                fresh.driver.close()
            }
        }
        LibraryDatabase(databaseFile).let { reopened ->
            try {
                assertEquals(
                    RhythHausDatabase.Schema.version,
                    driverUserVersion(reopened.driver),
                )
                assertTrue(
                    hasColumn(
                        databaseFile, "scan_session", "changeSummaryJson"))
            } finally {
                reopened.driver.close()
                databaseFile.delete()
            }
        }
    }

    @Test
    fun unversionedPreFavoritesDatabaseBootstrapsAtVersionTwoBeforeMigrating() {
        val databaseFile = copyVersionTwoDatabase()
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("PRAGMA user_version = 0")
                }
            }

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
            assertTrue(
                libraryDatabase.database.trackFavoriteQueries
                    .selectFavoriteTrackIds()
                    .executeAsList()
                    .isEmpty())
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun unversionedPrePlayHistoryDatabaseBootstrapsAtVersionThreeBeforeMigrating() {
        val databaseFile = copyVersionThreeDatabase()
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("PRAGMA user_version = 0")
                }
            }

        val libraryDatabase = LibraryDatabase(databaseFile)
        try {
            assertEquals(
                RhythHausDatabase.Schema.version,
                driverUserVersion(libraryDatabase.driver))
            assertTrue(
                libraryDatabase.database.trackPlayHistoryQueries
                    .selectPlayHistory()
                    .executeAsList()
                    .isEmpty())
        } finally {
            libraryDatabase.driver.close()
            databaseFile.delete()
        }
    }

    @Test
    fun generatedDatabaseIdentityAndFilenameRemainStable() {
        assertEquals("rhythhaus.db", LIBRARY_DATABASE_FILE_NAME)
    }

    private fun copyVersionOneDatabase(): File {
        val target = Files.createTempFile("rhythhaus-v1", ".db").toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/1.db").toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        return target
    }

    private fun copyVersionSevenDatabase(priorVersion: Int): File {
        val file =
            Files.createTempFile("rhythhaus-replaygain-v$priorVersion", ".db")
                .toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/4.db").toPath(),
            file.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        seedVersionTwoLibrary(file)
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use {
            connection ->
            connection.createStatement().use { statement ->
                statement.execute("PRAGMA foreign_keys = ON")
                statement.execute(
                    "CREATE TABLE smart_playlist (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, ruleKind TEXT NOT NULL, argument TEXT, secondArgument TEXT, itemCount INTEGER, createdAtEpochMillis INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL)")
                statement.execute(
                    "CREATE TABLE track_metadata_override (trackId TEXT NOT NULL PRIMARY KEY REFERENCES library_track(id) ON DELETE CASCADE, title TEXT, artist TEXT, album TEXT, trackNumber INTEGER CHECK (trackNumber IS NULL OR trackNumber > 0), discNumber INTEGER CHECK (discNumber IS NULL OR discNumber > 0))")
                statement.execute(
                    "ALTER TABLE scan_session ADD COLUMN changeSummaryJson TEXT")
                statement.execute(
                    "INSERT INTO track_favorite(trackId, favoritedAtEpochMillis) VALUES ('legacy-track', 50)")
                statement.execute(
                    "INSERT INTO track_play_history(trackId, playCount, lastPlayedAtEpochMillis) VALUES ('legacy-track', 3, 100)")
                statement.execute(
                    "INSERT INTO track_metadata_override(trackId, title, artist, album, trackNumber, discNumber) VALUES ('legacy-track', 'Corrected', 'Edited artist', 'Edited album', 4, 2)")
                statement.execute("PRAGMA user_version = $priorVersion")
            }
        }
        return file
    }

    private fun assertMigratedReplayGainUserState(
        libraryDatabase: LibraryDatabase
    ) {
        val database = libraryDatabase.database
        assertEquals(
            RhythHausDatabase.Schema.version.toLong(),
            driverUserVersion(libraryDatabase.driver))
        val source =
            database.librarySourceQueries.selectAllSources().executeAsOne()
        assertEquals("source-1", source.id)
        assertEquals("/Music", source.handle)
        val track =
            database.libraryTrackQueries.selectAllTracks().executeAsOne()
        assertEquals("legacy-track", track.id)
        assertEquals("source-1", track.sourceId)
        assertEquals("legacy.mp3", track.sourceLocalKey)
        assertEquals("Legacy", track.title)
        assertEquals(1L, track.createdAtEpochMillis)
        assertEquals(2L, track.updatedAtEpochMillis)
        assertNull(track.replayGainTrackGainDb)
        assertNull(track.replayGainTrackPeak)
        assertNull(track.replayGainAlbumGainDb)
        assertNull(track.replayGainAlbumPeak)
        assertEquals(
            listOf("legacy-track"),
            database.trackFavoriteQueries
                .selectFavoriteTrackIds()
                .executeAsList())
        assertEquals(
            50L,
            database.trackFavoriteQueries
                .selectFavoriteTrack("legacy-track")
                .executeAsOne()
                .favoritedAtEpochMillis)
        val history =
            database.trackPlayHistoryQueries.selectPlayHistory().executeAsOne()
        assertEquals("legacy-track", history.trackId)
        assertEquals(3L, history.playCount)
        assertEquals(100L, history.lastPlayedAtEpochMillis)
        val correction =
            database.trackMetadataOverrideQueries
                .selectOverrideForTrack("legacy-track")
                .executeAsOne()
        assertEquals("Corrected", correction.title)
        assertEquals("Edited artist", correction.artist)
        assertEquals("Edited album", correction.album)
        assertEquals(4L, correction.trackNumber)
        assertEquals(2L, correction.discNumber)
        assertEquals(
            "Migrated",
            database.playlistQueries.selectAllPlaylists().executeAsOne().name)
        val entry =
            database.playlistQueries.selectEntries("playlist-1").executeAsOne()
        assertEquals("entry-1", entry.id)
        assertEquals("legacy-track", entry.trackId)
        assertEquals(0L, entry.position)
    }

    private fun copyVersionTwoDatabase(): File {
        val target = Files.createTempFile("rhythhaus-v2", ".db").toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/2.db").toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        return target
    }

    private fun copyVersionThreeDatabase(): File {
        val target = Files.createTempFile("rhythhaus-v3", ".db").toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/3.db").toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        return target
    }

    private fun copyVersionTenDatabase(): File {
        val target = Files.createTempFile("rhythhaus-v10", ".db").toFile()
        Files.copy(
            File("src/commonMain/sqldelight/databases/10.db").toPath(),
            target.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
        return target
    }

    private fun seedVersionOneLibrary(databaseFile: File) {
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("PRAGMA foreign_keys = ON")
                    statement.execute(
                        "INSERT INTO library_source(id, platformKind, displayName, handle, createdAtEpochMillis, accessStatus) VALUES ('source-1', 'JvmFolder', 'Music', '/Music', 1, 'Available')",
                    )
                    statement.execute(
                        "INSERT INTO library_track(id, sourceId, sourceLocalKey, audioSourceKind, audioSourceValue, displayName, title, artist, album, createdAtEpochMillis, updatedAtEpochMillis) VALUES ('legacy-track', 'source-1', 'legacy.mp3', 'FilePath', '/Music/legacy.mp3', 'legacy.mp3', 'Legacy', 'Artist', 'Album', 1, 2)",
                    )
                }
            }
    }

    private fun seedVersionTwoLibrary(databaseFile: File) {
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("PRAGMA foreign_keys = ON")
                    statement.execute(
                        "INSERT INTO library_source(id, platformKind, displayName, handle, createdAtEpochMillis, accessStatus) VALUES ('source-1', 'JvmFolder', 'Music', '/Music', 1, 'Available')",
                    )
                    statement.execute(
                        "INSERT INTO library_track(id, sourceId, sourceLocalKey, audioSourceKind, audioSourceValue, displayName, title, artist, album, createdAtEpochMillis, updatedAtEpochMillis) VALUES ('legacy-track', 'source-1', 'legacy.mp3', 'FilePath', '/Music/legacy.mp3', 'legacy.mp3', 'Legacy', 'Artist', 'Album', 1, 2)",
                    )
                    statement.execute(
                        "INSERT INTO playlist(id, name, createdAtEpochMillis, updatedAtEpochMillis) VALUES ('playlist-1', 'Migrated', 1, 1)",
                    )
                    statement.execute(
                        "INSERT INTO playlist_entry(id, playlistId, trackId, position, createdAtEpochMillis) VALUES ('entry-1', 'playlist-1', 'legacy-track', 0, 1)",
                    )
                }
            }
    }

    private fun jdbcUserVersion(databaseFile: File): Long =
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.executeQuery("PRAGMA user_version").use { result
                        ->
                        check(result.next())
                        result.getLong(1)
                    }
                }
            }

    private fun hasColumn(
        databaseFile: File,
        table: String,
        column: String,
    ): Boolean =
        DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
            .use { connection ->
                connection.createStatement().use { statement ->
                    statement.executeQuery("PRAGMA table_info($table)").use {
                        result ->
                        generateSequence {
                            if (result.next()) result.getString(2) else null
                        }
                            .any { it == column }
                    }
                }
            }

    private fun driverUserVersion(
        driver: app.cash.sqldelight.db.SqlDriver
    ): Long =
        driver
            .executeQuery(
                identifier = null,
                sql = "PRAGMA user_version",
                mapper = { cursor ->
                    QueryResult.Value(
                        if (cursor.next().value) cursor.getLong(0) ?: 0 else 0)
                },
                parameters = 0,
            )
            .value
}
