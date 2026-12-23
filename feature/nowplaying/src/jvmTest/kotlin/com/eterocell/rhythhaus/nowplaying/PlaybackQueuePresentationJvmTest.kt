package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.QueueMutationResult
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.ui.FeatureDestination
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.FeatureDismissalDispatch
import com.eterocell.rhythhaus.ui.FeatureDismissalPublisher
import com.eterocell.rhythhaus.ui.rememberFeatureAppearanceSource
import java.util.Base64
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PlaybackQueuePresentationJvmTest {
    private lateinit var previousLocale: Locale

    @BeforeTest
    fun setEnglishLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun restoreLocale() {
        Locale.setDefault(previousLocale)
    }

    @Test
    fun queueRowActionTargetsFollowShellDensity() {
        assertEquals(
            48.dp,
            queueRowLayoutPolicy(
                    800.dp,
                    isEditable = true,
                    desktopDensity = false,
                )
                .minimumInteractiveTarget,
        )
        assertEquals(
            44.dp,
            queueRowLayoutPolicy(
                    360.dp,
                    isEditable = true,
                    desktopDensity = true,
                )
                .minimumInteractiveTarget,
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun queueRowResolvesLazyArtworkByTrackId() = runComposeUiTest {
        val loadCalls = AtomicInteger()
        val queueTrack =
            PlayableTrack(
                id = "queue-track",
                title = "Queue track",
                artist = "Artist",
                album = "Album",
                durationMillis = 1_000,
                source = AudioSource.FilePath("/queue-track"),
            )
        val playbackState =
            PlaybackState(
                currentOccurrenceId = "current",
                queue = listOf(QueueOccurrence("current", queueTrack)),
            )
        val destination = FeatureDestination("queue-artwork")
        setContent {
            PlaybackQueueContent(
                playbackState = playbackState,
                destination = destination,
                appearanceSource = rememberFeatureAppearanceSource(destination),
                dismissalPublisher = silentPublisher(),
                windowOverlayPublisher = null,
                modifier = Modifier.testTag("queue-artwork-surface"),
                onClose = {},
                onSaveQueueAsPlaylist = { _, _, _ -> },
                artworkLoader = { id ->
                    loadCalls.incrementAndGet()
                    if (id == "queue-track") artworkBytes() else null
                },
                onReorderUpcoming = { _, _ -> QueueMutationResult.Applied },
                onRemoveUpcoming = { QueueMutationResult.Applied },
                onClearUpcoming = { QueueMutationResult.Applied },
            )
        }
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasContentDescription("Queue track"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        assertEquals(1, loadCalls.get())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun queueClearConfirmationBackDismissalDoesNotClearUpcoming() =
        runComposeUiTest {
            val publisher = RecordingQueueDismissalPublisher()
            val destination = FeatureDestination("queue-destination")
            val track = playableTrack()
            val playbackState =
                PlaybackState(
                    currentOccurrenceId = "current",
                    queue =
                        listOf(
                            QueueOccurrence("current", track),
                            QueueOccurrence("next", track),
                        ),
                )
            var clearCalls = 0
            setContent {
                PlaybackQueueContent(
                    playbackState = playbackState,
                    destination = destination,
                    appearanceSource =
                        rememberFeatureAppearanceSource(destination),
                    dismissalPublisher = publisher,
                    windowOverlayPublisher = null,
                    modifier = Modifier.fillMaxSize(),
                    onClose = {},
                    onSaveQueueAsPlaylist = { _, _, _ ->
                        error("Queue save is not part of this test")
                    },
                    onReorderUpcoming = { _, _ -> QueueMutationResult.Applied },
                    onRemoveUpcoming = { QueueMutationResult.Applied },
                    onClearUpcoming = {
                        clearCalls++
                        QueueMutationResult.Applied
                    },
                )
            }
            waitForIdle()
            publisher.assertNoActive()

            onAllNodes(hasContentDescription("Clear upcoming"))[0]
                .performClick()
            waitForIdle()
            publisher.requireOnlyStem("queue")
            assertEquals(0, clearCalls)
            publisher.dispatchCurrent()
            waitForIdle()
            publisher.assertNoActive()
            assertEquals(0, clearCalls)
            onAllNodes(hasText(track.title)).assertCountEquals(2)

            onAllNodes(hasContentDescription("Clear upcoming"))[0]
                .performClick()
            waitForIdle()
            val confirmAction =
                onAllNodes(
                    hasText("Clear upcoming tracks") and hasClickAction())
            confirmAction.assertCountEquals(1)
            confirmAction[0].performClick()
            waitForIdle()
            assertEquals(1, clearCalls)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun queueRowsKeepDuplicateOccurrencesAndTheirState() = runComposeUiTest {
        val track = playableTrack()
        val playbackState =
            PlaybackState(
                currentOccurrenceId = "current",
                queue =
                    listOf(
                        QueueOccurrence("played", track),
                        QueueOccurrence("current", track),
                        QueueOccurrence("up-1", track),
                        QueueOccurrence("up-2", track),
                    ),
            )
        val removed = androidx.compose.runtime.mutableStateOf<String?>(null)
        var reordered: Pair<String, Int>? = null
        var closeCalls = 0
        val destination = FeatureDestination("queue-rows")
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, 2f),
            ) {
                Box(Modifier.size(320.dp, 900.dp)) {
                    PlaybackQueueContent(
                        playbackState = playbackState.copy(queue = playbackState.queue.filterNot { it.id == removed.value }),
                        destination = destination,
                        modifier = Modifier.fillMaxSize().testTag("queue-rows"),
                        appearanceSource =
                            rememberFeatureAppearanceSource(destination),
                        dismissalPublisher = silentPublisher(),
                        windowOverlayPublisher = null,
                        onClose = { closeCalls++ },
                        onSaveQueueAsPlaylist = { _, _, _ -> },
                        onReorderUpcoming = { occurrenceId, targetIndex ->
                            reordered = occurrenceId to targetIndex
                            QueueMutationResult.Applied
                        },
                        onRemoveUpcoming = { occurrenceId ->
                            removed.value = occurrenceId
                            QueueMutationResult.Applied
                        },
                        onClearUpcoming = { QueueMutationResult.Applied },
                        artworkLoader = { null },
                    )
                }
            }
        }
        waitForIdle()

        onNodeWithTag("queue-rows").assertExists()
        onNode(hasContentDescription("Clear upcoming"))
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        onAllNodes(hasText("Track")).assertCountEquals(4)
        onAllNodes(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Current queue track",
                ),
            )
            .assertCountEquals(1)
        onAllNodes(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Previously played queue track",
                ),
            )
            .assertCountEquals(1)
        onAllNodes(hasContentDescription("Remove Track from queue")).assertCountEquals(0)
        val removeActions =
            onAllNodes(hasContentDescription("Queue actions for Track"))
        removeActions.assertCountEquals(2)
        removeActions[0]
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        val reorderActions =
            onAllNodes(hasContentDescription("Reorder Track in queue"))
        reorderActions.assertCountEquals(2)
        reorderActions[0]
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        removeActions[0].performClick()
        onNode(hasContentDescription("Move Track up in queue")).assertIsNotEnabled()
        onAllNodes(hasContentDescription("Move Track down in queue"))[0]
            .performClick()
        waitForIdle()
        assertEquals("up-1" to 1, reordered)

        removeActions[1].requestFocus().performClick()
        onNode(hasContentDescription("Move Track down in queue")).assertIsNotEnabled()
        onNode(hasContentDescription("Remove Track from queue"))
            .performClick()
        waitForIdle()
        assertEquals("up-2", removed.value)
        removeActions.assertCountEquals(1)
        onNode(hasContentDescription("Back to player")).assertIsFocused()

        onAllNodes(hasContentDescription("Back to player"))[0].performClick()
        assertEquals(1, closeCalls)
    }

    private fun playableTrack(): PlayableTrack =
        PlayableTrack(
            id = "track-1",
            title = "Track",
            artist = "Artist",
            album = "Album",
            durationMillis = 1_000,
            source = AudioSource.FilePath("/track-1"),
        )

    private fun silentPublisher(): FeatureDismissalPublisher =
        object : FeatureDismissalPublisher {
            override fun publish(
                dismissal: FeatureDismissal?,
                dispatch: (FeatureDismissal) -> FeatureDismissalDispatch,
            ): () -> Unit = {}
        }

    private fun artworkBytes(): ByteArray =
        Base64.getDecoder()
            .decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
            )

    private class RecordingQueueDismissalPublisher : FeatureDismissalPublisher {
        private var current: FeatureDismissal? = null
        private var currentDispatch:
            ((FeatureDismissal) -> FeatureDismissalDispatch)? =
            null

        override fun publish(
            dismissal: FeatureDismissal?,
            dispatch: (FeatureDismissal) -> FeatureDismissalDispatch,
        ): () -> Unit {
            current = dismissal
            currentDispatch = if (dismissal != null) dispatch else null
            return {
                if (current == dismissal) {
                    current = null
                    currentDispatch = null
                }
            }
        }

        fun assertNoActive() {
            assertEquals(null, current)
        }

        fun requireOnlyStem(stem: String): FeatureDismissal {
            val active = assertNotNull(current)
            assertTrue(
                active.appearance.value.startsWith("$stem-"),
                "Expected appearance starting with '$stem-', got ${active.appearance.value}",
            )
            return active
        }

        fun dispatchCurrent() {
            val target = assertNotNull(current)
            val dispatch = assertNotNull(currentDispatch)
            assertEquals(FeatureDismissalDispatch.Started, dispatch(target))
        }
    }
}
