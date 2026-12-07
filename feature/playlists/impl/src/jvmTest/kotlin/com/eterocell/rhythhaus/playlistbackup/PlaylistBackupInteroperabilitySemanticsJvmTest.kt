package com.eterocell.rhythhaus.playlistbackup

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.ui.PlaylistDismissalAppearance
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDestination
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDismissal
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDismissalDispatch
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDismissalPublisher
import com.eterocell.rhythhaus.library.ui.PlaylistSnapshot
import com.eterocell.rhythhaus.library.ui.rememberPlaylistFeatureAppearanceSource
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import rhythhaus.feature.playlists.generated.resources.Res
import rhythhaus.feature.playlists.generated.resources.playlist_backup_export_invalid_backup_data_error
import rhythhaus.feature.playlists.generated.resources.playlist_backup_export_limit_exceeded_error
import rhythhaus.feature.playlists.generated.resources.playlist_backup_read_error

@OptIn(ExperimentalTestApi::class)
class PlaylistBackupInteroperabilitySemanticsJvmTest {
    @Test
    fun jsonExportShowsDistinctMessagesForInvalidTextAndExceededLimits() =
        runComposeUiTest {
            suspend fun exportError(playlists: List<PlaylistSummary>) =
                assertIs<PlaylistBackupExportPreparation.Failed>(
                        preparePlaylistBackupExport(
                            PlaylistSnapshot(playlists = playlists),
                            emptyList(),
                            0,
                            Dispatchers.Unconfined,
                        ),
                    )
                    .error
            val (invalid, overLimit) =
                runBlocking {
                    exportError(listOf(PlaylistSummary("p", "\uD800", 0, 0))) to
                        exportError(
                            List(PlaylistBackupLimits.MAX_PLAYLISTS + 1) {
                                PlaylistSummary("p-$it", "Playlist $it", 0, 0)
                            },
                        )
                }
            val (invalidMessage, limitMessage) =
                runBlocking {
                    getString(
                        Res.string
                            .playlist_backup_export_invalid_backup_data_error) to
                        getString(
                            Res.string
                                .playlist_backup_export_limit_exceeded_error)
                }
            val error = mutableStateOf(invalid)
            setContent {
                PlaylistBackupSettingsSection(
                    state = PlaylistBackupUiState(error = error.value),
                    launcherAvailable = true,
                    labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                    onExport = {},
                    onOpen = {},
                    onAction = {},
                )
            }
            onNodeWithText(invalidMessage).assertIsDisplayed()
            onNodeWithText(limitMessage).assertDoesNotExist()
            runOnIdle { error.value = overLimit }
            onNodeWithText(limitMessage).assertIsDisplayed()
            onNodeWithText(invalidMessage).assertDoesNotExist()
        }

    @Test
    fun inactiveSectionCannotClearTheSharedOperationError() = runComposeUiTest {
        val actions = mutableListOf<PlaylistBackupUiAction>()
        val readError = runBlocking {
            getString(Res.string.playlist_backup_read_error)
        }
        setContent {
            PlaylistBackupSettingsSection(
                state =
                    PlaylistBackupUiState(
                        error = PlaylistBackupUiError.ReadFailed),
                launcherAvailable = false,
                labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                onExport = {},
                onOpen = {},
                onAction = { actions += it },
            )
        }
        onNodeWithText("Close").assertIsNotEnabled().performTouchInput {
            click()
        }
        onNodeWithText(readError).assertIsDisplayed()
        runOnIdle { assertEquals(emptyList(), actions) }
    }

    @Test
    fun confirmationFailureStaysVisibleAndStalePreviewCannotBeResubmitted() =
        runComposeUiTest {
            val state =
                mutableStateOf(
                    PlaylistBackupUiState(
                        preview =
                            PlaylistBackupPreview(
                                1,
                                emptyList(),
                                emptyList(),
                                PlaylistBackupCounts(1, 0, 0),
                                true)))
            var confirms = 0
            val destination = PlaylistFeatureDestination("feedback")
            setContent {
                PlaylistBackupSettingsHost(
                    state = state.value,
                    launcherAvailable = true,
                    showEntryActions = false,
                    destination = destination,
                    appearanceSource =
                        rememberPlaylistFeatureAppearanceSource(destination),
                    dismissalPublisher = noDismissalPublisher,
                    labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                    onExport = {},
                    onOpen = {},
                    onAction = {},
                    onDismissPreview = {},
                    onConfirmPreview = {
                        confirms++
                        state.value =
                            state.value.copy(
                                error = PlaylistBackupUiError.RepositoryFailed)
                    },
                    onDismissResult = {},
                )
            }
            onNodeWithTag("playlist-backup-preview-confirm").performClick()
            onNodeWithTag("playlist-backup-preview-error").assertIsDisplayed()
            onNodeWithTag("playlist-backup-preview-confirm").performClick()
            assertEquals(
                2,
                confirms,
                "repository failure permits retry of the same preview")
            runOnIdle {
                state.value =
                    state.value.copy(error = PlaylistBackupUiError.StalePreview)
            }
            onNodeWithTag("playlist-backup-preview-error").assertIsDisplayed()
            onNodeWithTag("playlist-backup-preview-confirm")
                .assertIsNotEnabled()
                .performTouchInput { click() }
            runOnIdle {
                assertEquals(2, confirms, "a stale preview cannot be submitted")
            }
        }

    @Test
    fun importResultUsesEnglishCountLabelsForOneAndSeveralEntries() =
        runComposeUiTest {
            val locale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
            try {
                val result =
                    mutableStateOf(
                        PlaylistBackupImportResult(
                            playlistsToCreate = 1,
                            playlistsSkipped = 1,
                            entries = PlaylistBackupCounts(1, 1, 1),
                        ))
                setContent {
                    PlaylistBackupResultDialog(
                        result = result.value,
                        destination =
                            PlaylistFeatureDestination("backup-result"),
                        appearance =
                            PlaylistDismissalAppearance("backup-result"),
                        dismissalPublisher = noDismissalPublisher,
                        labels =
                            PlaylistBackupSettingsLabels("Cancel", "Close"),
                        onDismiss = {},
                    )
                }

                onNodeWithText("1 playlist created").assertIsDisplayed()
                onNodeWithText("1 playlist skipped").assertIsDisplayed()
                onNodeWithText("1 track restored").assertIsDisplayed()
                onNodeWithText("1 unmatched").assertIsDisplayed()
                onNodeWithText("1 ambiguous").assertIsDisplayed()

                runOnIdle {
                    result.value =
                        PlaylistBackupImportResult(
                            playlistsToCreate = 2,
                            playlistsSkipped = 0,
                            entries = PlaylistBackupCounts(3, 4, 5),
                        )
                }

                onNodeWithText("2 playlists created").assertIsDisplayed()
                onNodeWithText("0 playlists skipped").assertIsDisplayed()
                onNodeWithText("3 tracks restored").assertIsDisplayed()
                onNodeWithText("4 unmatched").assertIsDisplayed()
                onNodeWithText("5 ambiguous").assertIsDisplayed()
            } finally {
                Locale.setDefault(locale)
            }
        }

    @Test
    fun jsonActionsNeverDispatchInteroperabilityOperations() =
        runComposeUiTest {
            var jsonExports = 0
            var jsonImports = 0
            val exports = mutableListOf<Pair<String, PlaylistDocumentFormat>>()
            val imports = mutableListOf<PlaylistDocumentFormat>()
            setContent {
                PlaylistBackupSettingsSection(
                    state = PlaylistBackupUiState(),
                    launcherAvailable = true,
                    labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                    onExport = { jsonExports++ },
                    onOpen = { jsonImports++ },
                    onAction = {},
                    staticPlaylists = listOf(playlist("saved")),
                    onExportPlaylistFormat = { id, format ->
                        exports += id to format
                    },
                    onOpenPlaylistFormat = { imports += it },
                )
            }

            onNodeWithTag("playlist-backup-json-export").performClick()
            onNodeWithTag("playlist-backup-json-import").performClick()

            assertEquals(1, jsonExports)
            assertEquals(1, jsonImports)
            assertEquals(emptyList(), exports)
            assertEquals(emptyList(), imports)
        }

    @Test
    fun interchangeActionsUseSelectedStaticPlaylistAndEachFormat() =
        runComposeUiTest {
            val exports = mutableListOf<Pair<String, PlaylistDocumentFormat>>()
            val imports = mutableListOf<PlaylistDocumentFormat>()
            setContent {
                PlaylistBackupSettingsSection(
                    state = PlaylistBackupUiState(),
                    launcherAvailable = true,
                    labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                    onExport = {},
                    onOpen = {},
                    onAction = {},
                    staticPlaylists = listOf(playlist("one"), playlist("two")),
                    onExportPlaylistFormat = { id, format ->
                        exports += id to format
                    },
                    onOpenPlaylistFormat = { imports += it },
                )
            }

            onNodeWithTag("playlist-backup-static-two").performClick()
            waitForIdle()
            listOf(
                    "playlist-backup-format-m3u" to PlaylistDocumentFormat.M3u,
                    "playlist-backup-format-m3u8" to
                        PlaylistDocumentFormat.M3u8,
                    "playlist-backup-format-pls" to PlaylistDocumentFormat.Pls,
                )
                .forEach { (tag, format) ->
                    onNodeWithTag(tag).performClick()
                    waitForIdle()
                    onNodeWithTag(PlaylistBackupStaticExportTag).performClick()
                    onNodeWithTag(PlaylistBackupFormatImportTag).performClick()
                    waitForIdle()
                    assertEquals("two" to format, exports.last())
                    assertEquals(format, imports.last())
                }
            assertEquals(3, exports.size)
            assertEquals(3, imports.size)
        }

    @Test
    fun staticExportStaysDisabledWithoutSavedPlaylist() = runComposeUiTest {
        setContent {
            PlaylistBackupSettingsSection(
                state = PlaylistBackupUiState(),
                launcherAvailable = true,
                labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                onExport = {},
                onOpen = {},
                onAction = {},
                onExportPlaylistFormat = { _, _ -> },
                onOpenPlaylistFormat = {},
            )
        }
        onNodeWithTag(PlaylistBackupStaticExportTag).assertIsNotEnabled()
    }

    // setContent may only run once per compose test: the busy case needs its
    // own fresh composition to actually exercise the disabled state.
    @Test
    fun formatExportsStayDisabledDuringBusyOperation() = runComposeUiTest {
        setContent {
            PlaylistBackupSettingsSection(
                state =
                    PlaylistBackupUiState(
                        operation = PlaylistBackupOperation.Exporting,
                    ),
                launcherAvailable = true,
                labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                onExport = {},
                onOpen = {},
                onAction = {},
                staticPlaylists = listOf(playlist("saved")),
                onExportPlaylistFormat = { _, _ -> },
                onOpenPlaylistFormat = {},
            )
        }
        onNodeWithTag(PlaylistBackupStaticExportTag).assertIsNotEnabled()
        onNodeWithTag(PlaylistBackupFormatImportTag).assertIsNotEnabled()
    }

    private val noDismissalPublisher =
        object : PlaylistFeatureDismissalPublisher {
            override fun publish(
                dismissal: PlaylistFeatureDismissal?,
                dispatch:
                    (
                        PlaylistFeatureDismissal) -> PlaylistFeatureDismissalDispatch,
            ): () -> Unit = {}
        }

    private fun playlist(id: String) =
        PlaylistSummary(id, "Playlist $id", 1L, 1L)
}
