package com.eterocell.rhythhaus.library

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

/** JVM SQLDelight database backed by a local SQLite file. */
public actual class LibraryDatabase(
    private val databaseFile: File = defaultDatabaseFile()
) {
    private val jdbcDriver: JdbcSqliteDriver by lazy {
        databaseFile.parentFile?.let { parent ->
            check(parent.isDirectory || parent.mkdirs()) {
                "Cannot create library database directory: $parent"
            }
        }
        val url = "jdbc:sqlite:${databaseFile.absolutePath}"
        val properties = foreignKeyProperties()
        bootstrapLegacyVersionZeroDatabase(url, properties)
        JdbcSqliteDriver(
            url = url,
            properties = properties,
            schema = RhythHausDatabase.Schema,
        )
    }

    /** JVM SQLite driver for this library database. */
    public actual val driver: SqlDriver
        get() = jdbcDriver

    /** Generated query facade backed by the JVM SQLite driver. */
    public actual val database: RhythHausDatabase by lazy {
        RhythHausDatabase(driver)
    }
}

private val libraryTables =
    setOf("library_source", "library_track", "scan_session", "scan_error")
private val playlistTables = setOf("playlist", "playlist_entry")
private val favoriteTables = setOf("track_favorite")
private val playHistoryTables = setOf("track_play_history")
private val smartPlaylistTables = setOf("smart_playlist")
private val metadataOverrideTables = setOf("track_metadata_override")
private val lyricsTables =
    libraryTables +
        playlistTables +
        favoriteTables +
        playHistoryTables +
        smartPlaylistTables +
        metadataOverrideTables
private val sessionTables =
    lyricsTables + setOf("playback_session_meta", "playback_session_queue")
private const val changeSummarySchemaVersion = 7L
private const val replayGainSchemaVersion = 8L
private const val lyricsSchemaVersion = 10L

private fun foreignKeyProperties(): Properties =
    Properties().apply { put("foreign_keys", "true") }

private fun bootstrapLegacyVersionZeroDatabase(
    url: String,
    properties: Properties
) {
    val driver = JdbcSqliteDriver(url, properties)
    try {
        val version = driver.userVersion()
        check(version <= RhythHausDatabase.Schema.version) {
            "Library database schema version $version is newer than supported version ${RhythHausDatabase.Schema.version}"
        }
        if (version != 0L) return
        val tables = driver.userTables()
        if (tables.isEmpty()) return
        val legacyVersion =
            when {
                tables == libraryTables -> 1L
                tables == libraryTables + playlistTables -> 2L
                tables == libraryTables + playlistTables + favoriteTables -> 3L
                tables ==
                    libraryTables +
                        playlistTables +
                        favoriteTables +
                        playHistoryTables -> 4L
                tables ==
                    libraryTables +
                        playlistTables +
                        favoriteTables +
                        playHistoryTables +
                        smartPlaylistTables -> 5L
                tables == sessionTables ->
                    if (driver.hasColumn("library_track", "albumArtist")) 12L
                    else 11L
                tables == lyricsTables ->
                    when {
                        driver.hasColumn("library_track", "lyrics") ->
                            lyricsSchemaVersion
                        driver.hasColumn(
                            "library_track", "replayGainTrackGainDb") ->
                            replayGainSchemaVersion
                        driver.hasColumn("scan_session", "changeSummaryJson") ->
                            changeSummarySchemaVersion
                        else -> 6L
                    }
                else ->
                    error(
                        "Unrecognized unversioned library database schema; tables=${tables.sorted()}"
                    )
            }
        driver.execute(null, "PRAGMA user_version = $legacyVersion", 0).value
    } finally {
        driver.close()
    }
}

private fun JdbcSqliteDriver.userVersion(): Long =
    executeQuery(
            identifier = null,
            sql = "PRAGMA user_version",
            mapper = { cursor ->
                QueryResult.Value(
                    if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L)
            },
            parameters = 0,
        )
        .value

private fun JdbcSqliteDriver.hasColumn(table: String, column: String): Boolean =
    executeQuery(
            identifier = null,
            sql = "PRAGMA table_info($table)",
            mapper = { cursor ->
                var found = false
                while (cursor.next().value) {
                    if (cursor.getString(1) == column) found = true
                }
                QueryResult.Value(found)
            },
            parameters = 0,
        )
        .value

private fun JdbcSqliteDriver.userTables(): Set<String> =
    executeQuery(
            identifier = null,
            sql =
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'",
            mapper = { cursor ->
                val tables = mutableSetOf<String>()
                while (cursor.next().value) cursor
                    .getString(0)
                    ?.let(tables::add)
                QueryResult.Value(tables)
            },
            parameters = 0,
        )
        .value

private fun defaultDatabaseFile(): File =
    File(
        System.getProperty("user.home"),
        "Library/Application Support/RhythHaus/$LIBRARY_DATABASE_FILE_NAME",
    )

/** Creates the JVM database in the default application-support location. */
public actual fun createLibraryDatabase(): LibraryDatabase = LibraryDatabase()
