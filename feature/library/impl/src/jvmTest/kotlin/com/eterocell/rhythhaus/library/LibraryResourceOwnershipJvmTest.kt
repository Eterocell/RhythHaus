package com.eterocell.rhythhaus.library

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Deterministically asserts the library resource ownership ledger by reading
 * the actual catalog XML files. The feature catalog owns the complete expected
 * library key set in both locales; `library_queue` and `album_artwork` remain
 * Shared-owned; `folder_picker_error_prepare` moved to Shared ownership with
 * the iOS import launcher (the feature iOS picker was removed); `selected` is
 * absent from both Shared catalogs; and no key from the library keys or the
 * Shared-owned keys is duplicated across the feature and Shared catalogs.
 */
class LibraryResourceOwnershipJvmTest {
    private val libraryKeys =
        listOf(
            "folder_picker_error_access",
            "folder_picker_error_select",
            "folder_picker_no_folder_selected",
            "unknown_artist",
            "artist_artwork",
            "album_accessibility_format",
            "artist_accessibility_format",
            "album_track_count_format",
            "track_count_format",
            "album_count",
            "folder_count",
            "file_count",
            "track_more_actions_format",
            "album_detail_subtitle_format",
            "artist_detail_subtitle_format",
            "artist_album_tracks_format",
            "browse_mode_albums",
            "browse_mode_artists",
            "browse_mode_songs",
            "browse_mode_favorites",
            "browse_mode_recently_played",
            "browse_mode_recently_added",
            "browse_mode_more",
            "browse_mode_more_views",
            "favorites_empty",
            "recently_played_empty",
            "recently_added_empty",
            "favorite_add",
            "favorite_remove",
            "metadata_edit_action",
            "metadata_edit_title",
            "metadata_title",
            "metadata_artist",
            "metadata_album",
            "metadata_track_number",
            "metadata_disc_number",
            "metadata_scanned_value",
            "metadata_restore_field",
            "metadata_restore_all",
            "metadata_invalid_number",
            "metadata_save",
            "metadata_cancel",
            "metadata_failure",
            "metadata_load_failure",
            "metadata_info",
            "metadata_numbers",
            "browse_controls_heading",
            "browse_controls_sort",
            "browse_controls_order",
            "browse_controls_filters",
            "browse_controls_source",
            "browse_controls_sort_value_format",
            "browse_controls_direction_value_format",
            "browse_controls_source_value_format",
            "browse_sort_title",
            "browse_sort_artist",
            "browse_sort_album",
            "browse_sort_added",
            "browse_sort_modified",
            "browse_sort_play_count",
            "browse_sort_favorite",
            "browse_sort_direction",
            "browse_sort_ascending",
            "browse_sort_descending",
            "browse_filter_favorite",
            "browse_filter_artwork",
            "browse_filter_source",
            "browse_filter_all_sources",
            "browse_filter_source_unavailable",
            "browse_filter_clear_all",
            "browse_filter_remove_format",
            "browse_selected_state",
            "browse_unselected_state",
            "browse_source_format",
            "filtered_empty",
            "scanning",
            "scan_progress_format",
            "import_card_title",
            "import_card_title_with_tracks",
            "import_card_description",
            "scan_completed",
            "scan_empty",
            "scan_partial",
            "scan_cancelled",
            "scan_failed",
            "scan_summary_format",
            "rescan",
            "retry_scan",
            "remove_missing",
            "view_scan_report",
            "hide_scan_report",
            "scan_report_empty",
            "scan_report_error_format",
            "scan_changes_format",
            "scan_changes_details",
            "latest_completed_scan_format",
        )

    private val sharedOwnedKeys =
        listOf(
            "add_music_folder",
            "folder_picker_unavailable",
            "folder_picker_error_prepare",
            "clear_library",
            "cancel",
            "playlists",
            "playlists_accessibility",
            "library_queue",
            "album_art",
            "album_artwork",
            "now_playing_badge",
            "select_track_format",
            "track_artist_album_format",
            "ios_import_summary_format",
        )

    private val featureValues =
        resourceCatalog(
            "feature/library/impl/src/commonMain/composeResources/values/strings.xml")
    private val featureValuesZh =
        resourceCatalog(
            "feature/library/impl/src/commonMain/composeResources/values-zh/strings.xml")
    private val sharedValues =
        resourceCatalog(
            "shared/src/commonMain/composeResources/values/strings.xml")
    private val sharedValuesZh =
        resourceCatalog(
            "shared/src/commonMain/composeResources/values-zh/strings.xml")

    @Test
    fun featureOwnsExactlyTheExpectedLibraryKeysInBothLocales() {
        assertEquals(libraryKeys.toSet(), featureKeys(featureValues))
        assertEquals(libraryKeys.toSet(), featureKeys(featureValuesZh))
    }

    @Test
    fun featureCatalogsHaveFullEnZhParity() {
        assertEquals(featureKeys(featureValues), featureKeys(featureValuesZh))
    }

    @Test
    fun sharedCatalogsHaveFullEnZhParity() {
        assertEquals(featureKeys(sharedValues), featureKeys(sharedValuesZh))
    }

    @Test
    fun libraryRowLabelsAreOwnedByTheFeatureCatalogs() {
        val libraryValues = featureKeys(featureValues)
        val libraryValuesZh = featureKeys(featureValuesZh)
        val sharedValues = featureKeys(this.sharedValues)
        val sharedValuesZh = featureKeys(this.sharedValuesZh)

        assertTrue("track_count_format" in libraryValues)
        assertTrue("track_count_format" in libraryValuesZh)
        assertTrue("track_more_actions_format" in libraryValues)
        assertTrue("track_more_actions_format" in libraryValuesZh)
        assertFalse("library_track_count_format" in sharedValues)
        assertFalse("library_track_count_format" in sharedValuesZh)
        assertFalse("track_more_actions_format" in sharedValues)
        assertFalse("track_more_actions_format" in sharedValuesZh)
    }

    @Test
    fun libraryQueueAndAlbumArtworkRemainSharedOwned() {
        val sharedKeys = featureKeys(sharedValues)
        val featureKeys = featureKeys(featureValues)
        assertTrue("library_queue" in sharedKeys)
        assertTrue("album_artwork" in sharedKeys)
        assertFalse("library_queue" in featureKeys)
        assertFalse("album_artwork" in featureKeys)
    }

    @Test
    fun selectedIsAbsentFromBothSharedCatalogs() {
        assertFalse("selected" in featureKeys(sharedValues))
        assertFalse("selected" in featureKeys(sharedValuesZh))
    }

    @Test
    fun libraryAndInjectedKeysAreOwnedByExactlyOneCatalog() {
        val featureKeys = featureKeys(featureValues)
        val sharedKeys = featureKeys(sharedValues)
        val sharedZhKeys = featureKeys(sharedValuesZh)
        (libraryKeys + sharedOwnedKeys).forEach { key ->
            val featureOwned = key in featureKeys
            val sharedOwned = key in sharedKeys
            assertTrue(
                featureOwned != sharedOwned,
                "key $key must be owned by exactly one of feature or shared")
            if (key in libraryKeys) {
                assertTrue(
                    featureOwned, "library key $key must be feature-owned")
                assertFalse(
                    key in sharedZhKeys,
                    "library key $key must not be in shared ZH")
            } else {
                assertTrue(
                    sharedOwned,
                    "shared-owned key $key must not be feature-owned")
            }
        }
    }

    private fun featureKeys(catalog: File): Set<String> =
        Regex("""<(?:string|plurals)\s+name="([^"]+)"""")
            .findAll(catalog.readText())
            .map { it.groupValues[1] }
            .toSet()

    private fun resourceCatalog(relativePath: String): File {
        var dir = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = dir.parentFile
        }
        val root = checkNotNull(dir) { "repo root not found" }
        return File(root, relativePath).also {
            assertTrue(it.isFile, "missing resource catalog: ${it.path}")
        }
    }
}
