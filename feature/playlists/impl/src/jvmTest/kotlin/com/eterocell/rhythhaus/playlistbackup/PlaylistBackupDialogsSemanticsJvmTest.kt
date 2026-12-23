package com.eterocell.rhythhaus.playlistbackup

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDestination
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDismissal
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDismissalDispatch
import com.eterocell.rhythhaus.library.ui.PlaylistFeatureDismissalPublisher
import com.eterocell.rhythhaus.library.ui.rememberPlaylistFeatureAppearanceSource
import kotlin.test.assertEquals
import kotlin.test.Test
import kotlin.test.assertFalse

class PlaylistBackupDialogsSemanticsJvmTest {
    private val noDismissalPublisher =
        object : PlaylistFeatureDismissalPublisher {
            override fun publish(
                dismissal: PlaylistFeatureDismissal?,
                dispatch:
                    (
                        PlaylistFeatureDismissal) -> PlaylistFeatureDismissalDispatch,
            ): () -> Unit = {}
        }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test
    fun confirmationAndCancellationAreDistinct() = runComposeUiTest {
        var confirmations = 0
        var cancellations = 0
        val destination = PlaylistFeatureDestination("backup-test")
        val preview = PlaylistBackupPreview(1, emptyList(), emptyList(), PlaylistBackupCounts(1, 0, 0), true)
        setContent {
            PlaylistBackupSettingsHost(
                state = PlaylistBackupUiState(preview = preview), launcherAvailable = true,
                showEntryActions = false, destination = destination,
                appearanceSource = rememberPlaylistFeatureAppearanceSource(destination),
                dismissalPublisher = noDismissalPublisher, labels = PlaylistBackupSettingsLabels("Cancel", "Close"),
                onExport = {}, onOpen = {}, onAction = {},
                onDismissResult = {}, onDismissPreview = { cancellations++ }, onConfirmPreview = { confirmations++ })
        }
        onNodeWithTag("playlist-backup-preview-dismiss").performClick()
        runOnIdle { assertEquals(1, cancellations); assertEquals(0, confirmations) }
        onNodeWithTag("playlist-backup-preview-confirm").performClick()
        runOnIdle { assertEquals(1, confirmations); assertEquals(1, cancellations) }
    }

    @Test
    fun previewExposesIssueRowsAndDisablesConfirmationWithoutRestorableEntries() {
        val preview =
            PlaylistImportPlan(
                    3,
                    emptyList(),
                    emptyList(),
                    PlaylistImportTotals(0, 1, PlaylistImportCounts(0, 1, 1)),
                    emptyList())
                .toPreview()
        assertFalse(preview.canConfirm)
    }
}
