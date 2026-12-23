package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.QueueMutationRejection
import com.eterocell.rhythhaus.QueueMutationResult
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.ui.FeatureDestination
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.FeatureDismissalDispatch
import com.eterocell.rhythhaus.ui.FeatureDismissalPublisher
import com.eterocell.rhythhaus.ui.HausWindowOverlayHost
import com.eterocell.rhythhaus.ui.HausWindowOverlayPublisher
import com.eterocell.rhythhaus.ui.LocalHausWindowOverlayPublisher
import com.eterocell.rhythhaus.ui.rememberFeatureAppearanceSource
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout

class PlaybackQueueSaveJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun wideQueueSaveDialogBlocksControlsOutsideSidebar() = runComposeUiTest {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var outsideClicks = 0
            setContent {
                HausWindowOverlayHost(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.align(Alignment.CenterStart)
                                .size(160.dp)
                                .clickable { outsideClicks++ }
                                .testTag("outside-player-control"),
                        )
                        Box(
                            Modifier.align(Alignment.CenterEnd)
                                .width(280.dp)
                                .fillMaxSize()
                                .testTag("queue-sidebar"),
                        ) {
                            QueueContentTestHost(
                                playbackState =
                                    playbackState(
                                        "current",
                                        "current" to "a",
                                        "upcoming" to "b",
                                    ),
                                destinationId = "wide-queue-modal",
                                windowOverlayPublisher =
                                    LocalHausWindowOverlayPublisher.current,
                                onSaveQueueAsPlaylist = { _, _, _ -> },
                            )
                        }
                    }
                }
            }

            val outsideControlBounds =
                onNodeWithTag("outside-player-control")
                    .fetchSemanticsNode()
                    .boundsInRoot
            val sidebarWidth =
                onNodeWithTag("queue-sidebar")
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .width
            onNode(hasText("Save queue as playlist")).performClick()
            onNode(hasText("Create playlist")).assertExists()
            val saveDialogWidth =
                onNode(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.PaneTitle,
                            "Save queue as playlist",
                        ),
                    )
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .width
            assertTrue(saveDialogWidth > sidebarWidth)
            onNodeWithTag("outside-player-control").assertDoesNotExist()
            onRoot().performTouchInput {
                click(outsideControlBounds.center)
            }

            assertEquals(0, outsideClicks)
            onNodeWithText("Create playlist").assertExists()
            onNodeWithText("Cancel").performClick()

            onNodeWithText("Clear upcoming").performClick()
            val clearDialog =
                onAllNodes(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.PaneTitle,
                        "Clear upcoming tracks",
                    ),
                )
            clearDialog.assertCountEquals(1)
            val clearDialogWidth =
                clearDialog[0].fetchSemanticsNode().boundsInRoot.width
            assertTrue(clearDialogWidth > sidebarWidth)
            onRoot().performTouchInput {
                click(outsideControlBounds.center)
            }
            assertEquals(0, outsideClicks)
            clearDialog.assertCountEquals(1)
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun queueDragTargetUsesNearestOccurrenceAndFallsBackToDraggedOccurrence() {
        val upcomingIds = listOf("up-1", "up-2", "up-3")
        val rowCenters = mapOf("up-1" to 80f, "up-2" to 170f, "up-3" to 280f)

        assertEquals(
            2,
            queueDragTargetIndex(
                pointerY = 265f,
                rowCenters = rowCenters,
                upcomingIds = upcomingIds,
                fallbackOccurrenceId = "up-1",
            ),
        )
        assertEquals(
            1,
            queueDragTargetIndex(
                pointerY = 400f,
                rowCenters = emptyMap(),
                upcomingIds = upcomingIds,
                fallbackOccurrenceId = "up-2",
            ),
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun pendingConfirmationDoesNotDuplicateAndOldCompletionCannotDismissReopenedDraft() =
        runComposeUiTest {
            val originalLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
            try {
                val completions = mutableListOf<(QueueSaveOutcome) -> Unit>()
                var attempts = 0
                setContent {
                    QueueContentTestHost(
                        playbackState =
                            playbackState("current", "current" to "a"),
                        destinationId = "async-queue-save",
                        onSaveQueueAsPlaylist = { _, _, done ->
                            attempts++
                            completions += done
                        },
                    )
                }
                onAllNodes(hasText("Save queue as playlist"))[0].performClick()
                onAllNodes(hasText("Playlist name"))[0].performTextInput(
                    "First")
                onAllNodes(hasText("Create playlist"))[0].performClick()
                onAllNodes(hasText("Create playlist"))[0].performClick()
                assertEquals(1, attempts)

                onAllNodes(hasText("Cancel"))[0].performClick()
                onAllNodes(hasText("Save queue as playlist"))[0].performClick()
                onAllNodes(hasText("Playlist name"))[0].performTextInput(
                    "Second")
                onAllNodes(hasText("Create playlist"))[0].assertExists()
                completions[0](QueueSaveOutcome.Confirmed)
                waitForIdle()
                onAllNodes(hasText("Create playlist"))[0].assertExists()
                onAllNodes(hasText("Create playlist"))[0].performClick()
                assertEquals(2, attempts)
                completions[1](QueueSaveOutcome.Failed)
                waitForIdle()
                onAllNodes(hasText("Could not save playlist changes"))[0]
                    .assertExists()
                onAllNodes(hasText("Create playlist"))[0].performClick()
                assertEquals(3, attempts)
            } finally {
                Locale.setDefault(originalLocale)
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun unselectedQueueDoesNotOfferSaveAction() = runComposeUiTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var attempts = 0
            setContent {
                QueueContentTestHost(
                    playbackState = playbackState(null, "next" to "a"),
                    destinationId = "empty-queue",
                    onSaveQueueAsPlaylist = { _, _, _ -> attempts++ },
                )
            }
            onAllNodes(hasText("Save queue as playlist")).assertCountEquals(0)
            onAllNodes(hasText("a")).assertCountEquals(1)
            assertEquals(0, attempts)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun failedSaveRetainsFrozenDraftForRetryAndCancelWritesNothing() =
        runComposeUiTest {
            val originalLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
            try {
                var playback by
                    mutableStateOf(
                        playbackState(
                            "current", "current" to "a", "next" to "b"))
                var request: Pair<String, List<String>>? = null
                var attempts = 0
                setContent {
                    QueueContentTestHost(
                        playbackState = playback,
                        destinationId = "queue-retry",
                        onSaveQueueAsPlaylist = { name, ids, done ->
                            attempts++
                            request = name to ids
                            done(QueueSaveOutcome.Failed)
                        },
                    )
                }
                onAllNodes(hasText("Save queue as playlist"))[0].performClick()
                onAllNodes(hasText("Cancel"))[0].performClick()
                assertNull(request)
                onAllNodes(hasText("Save queue as playlist"))[0].performClick()
                onAllNodes(hasText("Playlist name"))[0].performTextInput(
                    "Keep this")
                playback = playbackState("other", "other" to "c")
                waitForIdle()
                onAllNodes(hasText("Create playlist"))[0].performClick()
                onAllNodes(hasText("Could not save playlist changes"))[0]
                    .assertExists()
                onAllNodes(hasText("Create playlist"))[0].performClick()
                assertEquals(2, attempts)
                assertEquals("Keep this" to listOf("a", "b"), request)
            } finally {
                Locale.setDefault(originalLocale)
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun saveDraftSurvivesTrackChangeAndResize() = runComposeUiTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var playback by
                mutableStateOf(
                    playbackState(
                        "current",
                        "past" to "old",
                        "current" to "a",
                        "next" to "b",
                        "again" to "a",
                    ),
                )
            var request: Pair<String, List<String>>? = null
            var width by mutableStateOf(390.dp)
            setContent {
                Box(Modifier.size(width, 640.dp)) {
                    QueueContentTestHost(
                        playbackState = playback,
                        destinationId = "queue-save",
                        onSaveQueueAsPlaylist = { name, ids, done ->
                            request = name to ids
                            done(QueueSaveOutcome.Confirmed)
                        },
                    )
                }
            }
            onAllNodes(hasText("old")).assertCountEquals(1)
            onAllNodes(hasText("Save queue as playlist"))[0].performClick()
            onNodeWithTag("playlist-name-field").performTextInput(" Road trip ")
            playback = playbackState("replacement", "replacement" to "new")
            width = 1040.dp
            waitForIdle()
            onNodeWithTag("playlist-name-field")
                .assertTextContains(" Road trip ")
            onAllNodes(hasText("Create playlist"))[0].performClick()
            assertEquals("Road trip" to listOf("a", "b", "a"), request)
            assertEquals("replacement", playback.currentOccurrenceId)
            onAllNodes(hasText("Playlist name")).assertCountEquals(0)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun narrowQueueCanMoveUpcomingRowsWithoutDragging() = runComposeUiTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var playback by
                mutableStateOf(
                    playbackState(
                        "current",
                        "current" to "a",
                        "next-b" to "b",
                        "next-c" to "c",
                    ),
                )
            val moves = mutableListOf<Pair<String, Int>>()
            setContent {
                Box(Modifier.size(390.dp, 600.dp)) {
                    QueueContentTestHost(
                        playbackState = playback,
                        destinationId = "queue-move",
                        onSaveQueueAsPlaylist = { _, _, _ -> },
                        onReorderUpcoming = { occurrenceId, targetIndex ->
                            moves += occurrenceId to targetIndex
                            val currentIndex =
                                playback.queue.indexOfFirst {
                                    it.id == playback.currentOccurrenceId
                                }
                            val fromIndex =
                                playback.queue.indexOfFirst {
                                    it.id == occurrenceId
                                }
                            val absoluteTargetIndex =
                                (currentIndex + 1 + targetIndex).coerceIn(
                                    currentIndex + 1,
                                    playback.queue.lastIndex,
                                )
                            val nextQueue = playback.queue.toMutableList()
                            val moved = nextQueue.removeAt(fromIndex)
                            nextQueue.add(absoluteTargetIndex, moved)
                            playback = playback.copy(queue = nextQueue)
                            QueueMutationResult.Applied
                        },
                    )
                }
            }

            onNode(hasContentDescription("Queue actions for b")).performScrollTo().performClick()
            onNode(hasContentDescription("Move b down in queue")).performClick()
            waitForIdle()
            assertEquals(listOf("next-b" to 1), moves)
            assertTrue(
                onNode(hasText("c")).fetchSemanticsNode().boundsInRoot.top <
                    onNode(hasText("b")).fetchSemanticsNode().boundsInRoot.top,
            )

            onNode(hasContentDescription("Queue actions for b")).performScrollTo().performClick()
            onNode(hasContentDescription("Move b up in queue")).performClick()
            waitForIdle()
            assertEquals(listOf("next-b" to 1, "next-b" to 0), moves)
            assertTrue(
                onNode(hasText("b")).fetchSemanticsNode().boundsInRoot.top <
                    onNode(hasText("c")).fetchSemanticsNode().boundsInRoot.top,
            )
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun progressSnapshotCannotUndoConfirmedQueueReorder() = runComposeUiTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var playback by
                mutableStateOf(
                    playbackState(
                        "current",
                        "current" to "a",
                        "next-b" to "b",
                        "next-c" to "c"),
                )
            setContent {
                QueueContentTestHost(
                    playbackState = playback,
                    destinationId = "queue-stale-progress",
                    onSaveQueueAsPlaylist = { _, _, _ -> },
                    onReorderUpcoming = { _, _ ->
                        playback =
                            playback.copy(
                                queue =
                                    listOf(
                                        playback.queue[0],
                                        playback.queue[2],
                                        playback.queue[1],
                                    ),
                            )
                        QueueMutationResult.Applied
                    },
                )
            }
            onNode(hasContentDescription("Queue actions for b")).performScrollTo().performClick()
            onNode(hasContentDescription("Move b down in queue")).performClick()
            waitForIdle()
            runOnIdle { playback = playback.copy(positionMillis = 100) }
            waitForIdle()
            assertTrue(
                onNode(hasText("c")).fetchSemanticsNode().boundsInRoot.top <
                    onNode(hasText("b")).fetchSemanticsNode().boundsInRoot.top,
            )
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dragCanReachUnmovedRowAfterReorder() = runComposeUiTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            var playback by
                mutableStateOf(
                    playbackState(
                        "current",
                        "current" to "a",
                        "b" to "b",
                        "c" to "c",
                        "d" to "d"),
                )
            val moves = mutableListOf<Pair<String, Int>>()
            setContent {
                Box(Modifier.size(600.dp, 900.dp)) {
                    QueueContentTestHost(
                        playbackState = playback,
                        destinationId = "queue-drag-after-move",
                        onSaveQueueAsPlaylist = { _, _, _ -> },
                        onReorderUpcoming = { id, target ->
                            moves += id to target
                            val queue = playback.queue.toMutableList()
                            val moved =
                                queue.removeAt(
                                    queue.indexOfFirst { it.id == id })
                            queue.add(target + 1, moved)
                            playback = playback.copy(queue = queue)
                            QueueMutationResult.Applied
                        },
                    )
                }
            }
            onNode(hasContentDescription("Queue actions for b")).performScrollTo().performClick()
            onNode(hasContentDescription("Move b down in queue")).performClick()
            waitForIdle()
            val handle = onNode(hasContentDescription("Reorder c in queue"))
            val from = handle.fetchSemanticsNode().boundsInRoot.center
            val to =
                onNode(hasContentDescription("Reorder d in queue"))
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .center
            handle.performTouchInput {
                down(center)
                advanceEventTime(600)
                moveBy(Offset(0f, to.y - from.y))
                up()
            }
            waitForIdle()
            assertEquals(listOf("b" to 1, "c" to 2), moves)
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dragTargetsTheAdjacentRowInAScaledQueue() = runQueueDragTest {
        val moves =
            showQueueDragFixture(Modifier.graphicsLayer { scaleY = 0.6f })
        val from = queueDragHandleCenter("b")
        val to = queueDragHandleCenter("c")

        onRoot().performTouchInput {
            down(from)
            advanceEventTime(600)
            moveTo(to)
            up()
        }

        runOnIdle { assertEquals(listOf("b" to 2), moves) }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun dragUsesRowsUnderTheDropPointAfterTheListScrolls() = runQueueDragTest {
        val moves = showQueueDragFixture()
        val from = queueDragHandleCenter("b")
        val to = queueDragHandleCenter("c")
        val rowSpacing = queueDragHandleCenter("d").y - to.y

        onRoot().performTouchInput {
            down(from)
            advanceEventTime(600)
            moveTo(to)
        }
        onNodeWithTag("NowPlayingQueueList").performSemanticsAction(
            SemanticsActions.ScrollBy) { scrollBy ->
                assertTrue(scrollBy(0f, rowSpacing))
            }
        waitForIdle()
        assertTrue(kotlin.math.abs(queueDragHandleCenter("d").y - to.y) < 1f)

        onRoot().performTouchInput { up() }

        runOnIdle { assertEquals(listOf("b" to 3), moves) }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun lateMutationResultCannotRestoreARemovedOccurrence() = runQueueDragTest {
        var playback by
            mutableStateOf(
                playbackState(
                    "current", "current" to "a", "b" to "b", "c" to "c"),
            )
        val reorderPublished = CompletableDeferred<Unit>()
        val returnResult = CompletableDeferred<Unit>()
        setContent {
            QueueContentTestHost(
                playbackState = playback,
                destinationId = "queue-late-result",
                onSaveQueueAsPlaylist = { _, _, _ -> },
                onReorderUpcoming = { _, _ ->
                    playback =
                        playback.copy(
                            queue =
                                listOf(
                                    playback.queue[0],
                                    playback.queue[2],
                                    playback.queue[1]),
                        )
                    reorderPublished.complete(Unit)
                    returnResult.await()
                    QueueMutationResult.Applied
                },
            )
        }

        onNode(hasContentDescription("Queue actions for b")).performScrollTo().performClick()
        onNode(hasContentDescription("Move b down in queue")).performClick()
        withTimeout(5_000) { reorderPublished.await() }
        assertTrue(
            onNode(hasText("c")).fetchSemanticsNode().boundsInRoot.top <
                onNode(hasText("b")).fetchSemanticsNode().boundsInRoot.top,
        )
        runOnIdle {
            playback = playback.copy(queue = playback.queue.dropLast(1))
        }
        onNode(hasText("b")).assertDoesNotExist()

        returnResult.complete(Unit)
        waitForIdle()
        onNode(hasText("b")).assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rejectedMutationShowsQueueChangedAlongsideTheLatestQueue() =
        runQueueDragTest {
            var playback by
                mutableStateOf(
                    playbackState("current", "current" to "a", "b" to "b"))
            setContent {
                QueueContentTestHost(
                    playbackState = playback,
                    destinationId = "queue-rejected-result",
                    onSaveQueueAsPlaylist = { _, _, _ -> },
                    onRemoveUpcoming = {
                        playback = playback.copy(queue = playback.queue.take(1))
                        QueueMutationResult.Rejected(
                            QueueMutationRejection.StaleOccurrence)
                    },
                )
            }

            onNode(hasContentDescription("Queue actions for b")).performScrollTo().performClick()
            onNode(hasContentDescription("Remove b from queue")).performClick()
            onNode(hasText("b")).assertDoesNotExist()
            onNodeWithText("The queue changed. Review it and try again.")
                .assertExists()
        }

    @OptIn(ExperimentalTestApi::class)
    private fun runQueueDragTest(block: suspend ComposeUiTest.() -> Unit) {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            runComposeUiTest { block() }
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun ComposeUiTest.showQueueDragFixture(
        modifier: Modifier = Modifier,
    ): List<Pair<String, Int>> {
        val playback =
            playbackState(
                "current",
                "current" to "now",
                *('a'..'j').map { "$it" to "$it" }.toTypedArray(),
            )
        val moves = mutableListOf<Pair<String, Int>>()
        setContent {
            Box(Modifier.size(600.dp, 900.dp).then(modifier)) {
                QueueContentTestHost(
                    playbackState = playback,
                    destinationId = "queue-drag-coordinates",
                    onSaveQueueAsPlaylist = { _, _, _ -> },
                    onReorderUpcoming = { id, target ->
                        moves += id to target
                        QueueMutationResult.Applied
                    },
                )
            }
        }
        return moves
    }

    @OptIn(ExperimentalTestApi::class)
    private fun ComposeUiTest.queueDragHandleCenter(title: String): Offset =
        onNode(hasContentDescription("Reorder $title in queue"))
            .fetchSemanticsNode()
            .boundsInRoot
            .center

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun narrowQueueCanRemoveOneDuplicateTrackOccurrenceWithoutDragging() =
        runComposeUiTest {
            val originalLocale = Locale.getDefault()
            Locale.setDefault(Locale.ENGLISH)
            try {
                var playback by
                    mutableStateOf(
                        playbackState(
                            "current",
                            "current" to "a",
                            "first-a" to "a",
                            "second-a" to "a",
                        ),
                    )
                val removed = mutableListOf<String>()
                setContent {
                    Box(Modifier.size(390.dp, 600.dp)) {
                        QueueContentTestHost(
                            playbackState = playback,
                            destinationId = "queue-remove",
                            onSaveQueueAsPlaylist = { _, _, _ -> },
                            onRemoveUpcoming = { occurrenceId ->
                                removed += occurrenceId
                                playback =
                                    playback.copy(
                                        queue =
                                            playback.queue.filterNot {
                                                it.id == occurrenceId
                                            },
                                    )
                                QueueMutationResult.Applied
                            },
                        )
                    }
                }

                val removeActions =
                    onAllNodes(hasContentDescription("Queue actions for a"))
                removeActions.assertCountEquals(2)
                removeActions[1].performScrollTo().performClick()
                onNode(hasContentDescription("Remove a from queue")).performClick()
                waitForIdle()

                assertEquals(listOf("second-a"), removed)
                onAllNodes(hasText("a")).assertCountEquals(2)
            } finally {
                Locale.setDefault(originalLocale)
            }
        }

    private fun playbackState(
        current: String?,
        vararg occurrences: Pair<String, String>
    ) =
        PlaybackState(
            currentOccurrenceId = current,
            queue =
                occurrences.map { (id, track) ->
                    QueueOccurrence(
                        id,
                        PlayableTrack(
                            track,
                            track,
                            "artist",
                            "album",
                            1000,
                            AudioSource.FilePath("/$track")),
                    )
                },
        )

    @Composable
    private fun QueueContentTestHost(
        playbackState: PlaybackState,
        destinationId: String,
        windowOverlayPublisher: HausWindowOverlayPublisher? = null,
        onSaveQueueAsPlaylist:
            (String, List<String>, (QueueSaveOutcome) -> Unit) -> Unit,
        onReorderUpcoming: suspend (String, Int) -> QueueMutationResult =
            { _, _ ->
                QueueMutationResult.Applied
            },
        onRemoveUpcoming: suspend (String) -> QueueMutationResult = {
            QueueMutationResult.Applied
        },
    ) {
        val destination = FeatureDestination(destinationId)
        PlaybackQueueContent(
            playbackState = playbackState,
            destination = destination,
            appearanceSource = rememberFeatureAppearanceSource(destination),
            dismissalPublisher = noDismissalPublisher(),
            windowOverlayPublisher = windowOverlayPublisher,
            onClose = {},
            modifier = Modifier.fillMaxSize().testTag("queue-content"),
            onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
            onReorderUpcoming = onReorderUpcoming,
            onRemoveUpcoming = onRemoveUpcoming,
            onClearUpcoming = { QueueMutationResult.Applied },
        )
    }

    private fun noDismissalPublisher() =
        object : FeatureDismissalPublisher {
            override fun publish(
                dismissal: FeatureDismissal?,
                dispatch: (FeatureDismissal) -> FeatureDismissalDispatch,
            ): () -> Unit = {}
        }
}
