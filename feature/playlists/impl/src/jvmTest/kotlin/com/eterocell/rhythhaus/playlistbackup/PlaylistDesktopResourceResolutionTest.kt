package com.eterocell.rhythhaus.playlistbackup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import rhythhaus.feature.playlists.generated.resources.*

class PlaylistDesktopResourceResolutionTest {
    @Test
    fun featureLocaleResolvesAllBackupDialogKeys() = runBlocking {
        val keys: List<StringResource> =
            listOf(
                Res.string.playlist_backup_section,
                Res.string.playlist_backup_export,
                Res.string.playlist_backup_import,
                Res.string.playlist_backup_export_json,
                Res.string.playlist_backup_import_json,
                Res.string.playlist_backup_interoperability,
                Res.string.playlist_backup_static_playlist,
                Res.string.playlist_backup_no_static_playlists,
                Res.string.playlist_backup_export_selected,
                Res.string.playlist_backup_import_format,
                Res.string.playlist_backup_selected,
                Res.string.playlist_backup_not_selected,
                Res.string.playlist_backup_preview_title,
                Res.string.playlist_backup_result_title,
                Res.string.playlist_backup_repository_error,
                Res.string.playlist_backup_missing_playlist_error,
            )
        // Duplicate accessors would silently shrink the effective coverage.
        assertEquals(16, keys.distinct().size)

        // An accessor is only a key holder: it resolves to the key name when
        // the translation is missing, so assert the resolved text itself.
        keys.forEach { key ->
            val resolved = getString(key)
            assertTrue(
                resolved.isNotBlank() && resolved != key.key,
                "backup dialog string did not resolve: ${key.key}",
            )
        }
    }
}
