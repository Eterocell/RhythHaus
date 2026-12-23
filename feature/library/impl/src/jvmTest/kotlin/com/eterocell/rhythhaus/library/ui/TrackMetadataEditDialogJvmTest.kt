package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.TrackMetadataEditorData
import com.eterocell.rhythhaus.library.TrackMetadataOverride
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class TrackMetadataEditDialogJvmTest {
    private var previousLocale: Locale? = null

    @BeforeTest
    fun setEnglishLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun restoreLocale() {
        previousLocale?.let(Locale::setDefault)
    }

    @Test
    fun restoreAllChangesOnlyTheDraftUntilSave() = runComposeUiTest {
        var draft by
            mutableStateOf(
                TrackMetadataDraft(
                    "Edited", "Edited artist", "Edited album", "2", "3"))
        var saved: TrackMetadataOverride? = null
        setContent {
            TrackMetadataEditDialog(
                data(), draft, false, false, { draft = it }, {}, { saved = it })
        }
        onNodeWithTag("metadata-restore-all").performScrollTo().performClick()
        assertEquals(TrackMetadataDraft(), draft)
        assertNull(saved)
        onNodeWithTag("metadata-save").performClick()
        assertEquals(TrackMetadataOverride(), saved)
    }

    @Test
    fun invalidNumberExplainsFailureAndPreventsPersistence() =
        runComposeUiTest {
            var saved: TrackMetadataOverride? = null
            setContent {
                TrackMetadataEditDialog(
                    data(),
                    TrackMetadataDraft(trackNumber = "0"),
                    false,
                    false,
                    {},
                    {},
                    { saved = it })
            }
            onNodeWithText(
                    "Track and disc numbers must be positive whole numbers.")
                .assertExists()
            onNodeWithTag("metadata-track-number")
                .assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.Error,
                        "Track and disc numbers must be positive whole numbers."))
            onNodeWithTag("metadata-disc-number")
                .assert(
                    SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
            onNodeWithTag("metadata-save").assertIsNotEnabled()
            assertNull(saved)
        }

    @Test
    fun cancelDismissesEditedDraftWithoutSaving() = runComposeUiTest {
        var draft by mutableStateOf(TrackMetadataDraft(title = "Unsaved title"))
        var saved: TrackMetadataOverride? = null
        var dismissals = 0
        setContent {
            TrackMetadataEditDialog(
                data(),
                draft,
                false,
                false,
                { draft = it },
                { dismissals++ },
                { saved = it })
        }

        onNodeWithText("Cancel").performClick()

        assertEquals(1, dismissals)
        assertNull(saved)
        assertEquals("Unsaved title", draft.title)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun failedSaveKeepsDraftAndAllowsRetryWhileLoadFailureCannotWrite() = runComposeUiTest {
        var loaded by mutableStateOf(true)
        var saved: TrackMetadataOverride? = null
        setContent {
            TrackMetadataEditDialog(if (loaded) data() else null,
                TrackMetadataDraft(title = "Unsaved title"), false, true, {}, {}, { saved = it })
        }
        onNodeWithText("Unsaved title").performScrollTo()
        onNodeWithText("Could not save changes. Your edits are still here.").performScrollTo()
        onNodeWithTag("metadata-save").performClick()
        runOnIdle { assertEquals("Unsaved title", saved?.title); loaded = false }
        onNodeWithTag("metadata-save").assertDoesNotExist()
        onNodeWithText("Could not load track information.").performScrollTo()
    }

    private fun data() =
        TrackMetadataEditorData(
            LibraryTrack(
                id = "track",
                sourceId = "source",
                sourceLocalKey = "track.mp3",
                audioSource = AudioSource.FilePath("/music/track.mp3"),
                displayName = "track.mp3",
                title = "Raw",
                artist = "Artist",
                album = "Album",
                durationMillis = null,
                sizeBytes = null,
                modifiedAtEpochMillis = null,
                lastSeenScanId = null,
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L,
            ),
            TrackMetadataOverride(),
        )
}
