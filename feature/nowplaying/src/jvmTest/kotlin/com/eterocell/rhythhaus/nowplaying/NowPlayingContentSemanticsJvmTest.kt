package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.LoadedPlayback
import com.eterocell.rhythhaus.PlatformPlaybackEngine
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackEngineListener
import com.eterocell.rhythhaus.PlaybackError
import com.eterocell.rhythhaus.PlaybackFailureException
import com.eterocell.rhythhaus.PlaybackFailureKind
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.PlaybackStatus
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.RepeatMode
import com.eterocell.rhythhaus.ShuffleMode
import com.eterocell.rhythhaus.SleepTimerState
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.TrackAccent
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.LocalHausColors
import com.eterocell.rhythhaus.theme.hausPalette
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.nowplaying.generated.resources.Res
import rhythhaus.feature.nowplaying.generated.resources.close_player

private val lightHausPalette = hausPalette(HausPaletteId.Moss, isDark = false)
private val darkHausPalette = hausPalette(HausPaletteId.Moss, isDark = true)

public class NowPlayingContentSemanticsJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun negativePlaybackDurationStillShowsTransport(): Unit =
        runComposeUiTest {
            val controller = PlaybackController(ImmediatePlaybackEngine())
            try {
                setContent {
                    mountedRecoveryNowPlaying(
                        track = displayTrack(),
                        playbackState = PlaybackState(durationMillis = -1L),
                        controller = controller,
                    )
                }
                onNodeWithTag(NowPlayingPlayPauseTestTag)
                    .performScrollTo()
                    .assertIsDisplayed()
            } finally {
                controller.release()
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun pulseBackedControlsUseDarkPaletteOnPulseForeground(): Unit =
        runComposeUiTest {
            val palette = darkHausPalette
            setContent {
                CompositionLocalProvider(LocalHausColors provides palette) {
                    mountedRecoveryNowPlaying(
                        displayTrack(),
                        PlaybackState(
                            status = PlaybackStatus.Playing,
                            repeatMode = RepeatMode.RepeatPlaylist,
                            shuffleMode = ShuffleMode.On,
                        ),
                        PlaybackController(ImmediatePlaybackEngine()),
                    )
                }
            }

            for (testTag in
                listOf(
                    NowPlayingPlayPauseTestTag,
                    NowPlayingShuffleTestTag,
                    NowPlayingRepeatTestTag,
                )) {
                val pixels =
                    onNodeWithTag(testTag)
                        .performScrollTo()
                        .captureToImage()
                        .toPixelMap()
                var onPulsePixels = 0
                for (y in 0 until pixels.height) {
                    for (x in 0 until pixels.width) {
                        if (pixels[x, y].toArgb() ==
                            palette.onPrimaryAction.toArgb()) {
                            onPulsePixels += 1
                        }
                    }
                }
                assertTrue(
                    onPulsePixels > 0,
                    "$testTag should render its icon with the dark on-pulse color",
                )
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun focusedPulseControlsUseTwoToneContrastBoundary(): Unit =
        runComposeUiTest {
            val palette = darkHausPalette
            setContent {
                CompositionLocalProvider(LocalHausColors provides palette) {
                    mountedRecoveryNowPlaying(
                        displayTrack(),
                        PlaybackState(
                            status = PlaybackStatus.Playing,
                            repeatMode = RepeatMode.RepeatPlaylist,
                            shuffleMode = ShuffleMode.On,
                        ),
                        PlaybackController(ImmediatePlaybackEngine()),
                    )
                }
            }

            for (testTag in
                listOf(
                    NowPlayingPlayPauseTestTag,
                    NowPlayingShuffleTestTag,
                    NowPlayingRepeatTestTag,
                )) {
                val action = onNodeWithTag(testTag)
                action.performSemanticsAction(SemanticsActions.RequestFocus)
                action.assertIsFocused()
                val pixels = action.captureToImage().toPixelMap()
                val centerY = pixels.height / 2
                assertEquals(
                    palette.essentialBoundary.toArgb(),
                    pixels[1, centerY].toArgb(),
                    "$testTag should draw an outer boundary contrasting its surface",
                )
                assertEquals(
                    palette.onPrimaryAction.toArgb(),
                    pixels[3, centerY].toArgb(),
                    "$testTag should draw an inner boundary contrasting its pulse fill",
                )
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun lyricsActionIsAbsentWhenCurrentTrackHasNoLyrics(): Unit =
        runComposeUiTest {
            setContent {
                mountedRecoveryNowPlaying(
                    displayTrack().copy(lyrics = null),
                    PlaybackState(),
                    PlaybackController(ImmediatePlaybackEngine()),
                )
            }
            onNodeWithTag(NowPlayingLyricsButtonTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingLyricsDialogTestTag).assertDoesNotExist()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun keyboardLyricsUseLocalizedResumeUnderReducedMotion() {
        val locale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.SIMPLIFIED_CHINESE)
            runComposeUiTest(effectContext = object : androidx.compose.ui.MotionDurationScale {
                override val scaleFactor = 0f
            }) {
                val lines = List(60) { com.eterocell.rhythhaus.LyricLine(it * 1000L, "歌词 $it") }
                setContent { LyricsPanel(lines, "歌词", 20000L) {} }
                val list = onNodeWithTag(NowPlayingLyricsListTestTag)
                list.performSemanticsAction(SemanticsActions.RequestFocus)
                list.performKeyInput { pressKey(Key.PageDown) }
                onNodeWithContentDescription("回到当前歌词").performClick()
                onNodeWithTag("$NowPlayingLyricLineTestTag-20").assertIsDisplayed()
            }
        } finally {
            java.util.Locale.setDefault(locale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun manualLyricsStayPutUntilResumeOrAnotherOccurrence(): Unit = runComposeUiTest {
        val playback = mutableStateOf(PlaybackState(currentOccurrenceId = "one", positionMillis = 20000L, durationMillis = 60000L))
        val track = displayTrack().copy(lyrics = (0..59).joinToString("\n") { "[00:${it.toString().padStart(2, '0')}.00]Line $it" })
        val controller = PlaybackController(ImmediatePlaybackEngine())
        setContent {
            Box(Modifier.size(390.dp, 500.dp)) {
                NowPlayingContent(
                    track = track, playbackState = playback.value,
                    playbackController = controller, labels = recoveryLabels,
                    artworkLoader = { null }, onBack = {}, sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> }, onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {}, activePanel = NowPlayingPanel.Lyrics,
                    onPanelChange = {}, queueContent = { TestQueueContent {} },
                )
            }
        }
        val list = onNodeWithTag(NowPlayingLyricsListTestTag)
        fun centered(index: Int) {
            waitForIdle()
            val line = onNodeWithTag("$NowPlayingLyricLineTestTag-$index").fetchSemanticsNode().boundsInRoot
            assertTrue(kotlin.math.abs(line.center.y - list.fetchSemanticsNode().boundsInRoot.center.y) < 3f)
        }
        centered(20)
        fun browse() {
            list.performTouchInput { swipe(Offset(center.x, height * .8f), Offset(center.x, height * .2f), 800) }
            waitForIdle()
        }
        browse()
        runOnIdle { playback.value = playback.value.copy(positionMillis = 45000L) }
        onNodeWithTag("$NowPlayingLyricLineTestTag-45").assertDoesNotExist()
        onNodeWithTag("LyricsResume").performClick()
        centered(45)
        browse()
        runOnIdle { playback.value = playback.value.copy(currentOccurrenceId = "two", positionMillis = 10000L) }
        centered(10)
        onNodeWithTag("LyricsResume").assertDoesNotExist()
        controller.release()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun lyricsDialogTracksPlaybackPositionWithoutChangingPlayback():
        Unit = runComposeUiTest {
        val controller = PlaybackController(ImmediatePlaybackEngine())
        val playback =
            mutableStateOf(
                PlaybackState(
                    positionMillis = 0L,
                    durationMillis = 60_000L,
                    status = PlaybackStatus.Playing,
                ),
            )
        val track =
            displayTrack()
                .copy(
                    lyrics = "[00:01.00]First line\n[00:02.00]Second line",
                )
        val before = controller.state.value
        val panel = mutableStateOf(NowPlayingPanel.Controls)
        setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = track,
                    playbackState = playback.value,
                    playbackController = controller,
                    labels = recoveryLabels,
                    artworkLoader = { null },
                    onBack = {},
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    activePanel = panel.value,
                    onPanelChange = { panel.value = it },
                    queueContent = { TestQueueContent {} },
                )
            }
        }

        onNodeWithTag(NowPlayingLyricsButtonTestTag)
            .assertExists()
            .performClick()
        onNodeWithTag(NowPlayingLyricsDialogTestTag).assertExists()
        onNodeWithTag(NowPlayingLyricLineTestTag + "-0").assertExists()
        playback.value = playback.value.copy(positionMillis = 2_000L)
        waitForIdle()
        onNodeWithTag(NowPlayingLyricLineTestTag + "-1").assertExists()
        val activeLineSemantics =
            onNodeWithTag(NowPlayingLyricLineTestTag + "-1")
                .fetchSemanticsNode()
                .config
        assertEquals(
            true,
            activeLineSemantics.contains(SemanticsProperties.StateDescription),
        )
        assertEquals(before, controller.state.value)
        onNodeWithTag(NowPlayingLyricsCloseTestTag).performClick()
        onNodeWithTag(NowPlayingLyricsDialogTestTag).assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun plainLyricsRemainScrollableAtCompactAndSplitWindowSizes(): Unit =
        runComposeUiTest {
            val lyrics = List(30) { "Plain line ${it + 1}" }.joinToString("\n")
            val track = displayTrack().copy(lyrics = lyrics)
            val panel = mutableStateOf(NowPlayingPanel.Controls)
            for ((width, height) in
                listOf(390.dp to 844.dp, 800.dp to 600.dp)) {
                panel.value = NowPlayingPanel.Controls
                setContent {
                    Box(Modifier.size(width, height)) {
                        NowPlayingContent(
                            track = track,
                            playbackState = PlaybackState(),
                            playbackController =
                                PlaybackController(ImmediatePlaybackEngine()),
                            labels = recoveryLabels,
                            artworkLoader = { null },
                            onBack = {},
                            sleepTimerState = SleepTimerState(),
                            onArmSleepTimer = { _, _ -> },
                            onArmSleepTimerAfterCompletions = { _, _ -> },
                            onCancelSleepTimer = {},
                            activePanel = panel.value,
                            onPanelChange = { panel.value = it },
                            queueContent = { TestQueueContent {} },
                        )
                    }
                }
                onNodeWithTag(NowPlayingLyricsButtonTestTag)
                    .performScrollTo()
                    .performClick()
                repeat(8) {
                    onNodeWithTag(NowPlayingLyricsListTestTag)
                        .performTouchInput {
                            swipe(
                                Offset(center.x, center.y + 120f),
                                Offset(center.x, center.y - 120f),
                            )
                        }
                }
                onAllNodes(hasText("Plain line 30"))[0].assertExists()
                onNodeWithTag(NowPlayingLyricsCloseTestTag).performClick()
                onNodeWithTag(NowPlayingLyricsDialogTestTag)
                    .assertDoesNotExist()
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun favoriteActionExposesCheckedStateAndOnlyMutatesFavoriteCallback():
        Unit = runComposeUiTest {
        val controller = PlaybackController(ImmediatePlaybackEngine())
        controller.setQueue(playableTracks(), selectedTrackId = "first")
        val requests = mutableListOf<Pair<String, Boolean>>()
        setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState = displayPlaybackState(),
                    playbackController = controller,
                    labels = recoveryLabels,
                    artworkLoader = { null },
                    onBack = {},
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    favoriteTrackIds = emptySet(),
                    onSetTrackFavorite = { id, favorite ->
                        requests += id to favorite
                    },
                    isCurrentTrackAvailableInLibrary = true,
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }
        onNode(
                hasTestTag(NowPlayingFavoriteTestTag) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ToggleableState,
                        ToggleableState.Off,
                    ),
                useUnmergedTree = true,
            )
            .assertHasClickAction()
            .performClick()
        waitForIdle()
        assertEquals(listOf(displayTrack().id to true), requests)
        assertEquals(displayTrack().id, controller.state.value.currentTrack?.id)

        setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState = displayPlaybackState(),
                    playbackController = controller,
                    labels = recoveryLabels,
                    artworkLoader = { null },
                    onBack = {},
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    favoriteTrackIds = setOf(displayTrack().id),
                    onSetTrackFavorite = { id, favorite ->
                        requests += id to favorite
                    },
                    isCurrentTrackAvailableInLibrary = true,
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }
        onNode(
                hasTestTag(NowPlayingFavoriteTestTag) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ToggleableState,
                        ToggleableState.On,
                    ),
                useUnmergedTree = true,
            )
            .performClick()
        waitForIdle()
        assertEquals(
            listOf(displayTrack().id to true, displayTrack().id to false),
            requests,
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun favoriteActionIsAbsentForUnavailableCurrentTrack(): Unit =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(390.dp, 844.dp)) {
                    NowPlayingContent(
                        track = displayTrack(),
                        playbackState = PlaybackState(),
                        playbackController =
                            PlaybackController(ImmediatePlaybackEngine()),
                        labels = recoveryLabels,
                        artworkLoader = { null },
                        onBack = {},
                        sleepTimerState = SleepTimerState(),
                        onArmSleepTimer = { _, _ -> },
                        onArmSleepTimerAfterCompletions = { _, _ -> },
                        onCancelSleepTimer = {},
                        favoriteTrackIds = setOf(displayTrack().id),
                        onSetTrackFavorite = { _, _ ->
                            error("unavailable action invoked")
                        },
                        isCurrentTrackAvailableInLibrary = false,
                        activePanel = NowPlayingPanel.Controls,
                        onPanelChange = {},
                        queueContent = { TestQueueContent {} },
                    )
                }
            }
            onNodeWithTag(NowPlayingFavoriteTestTag).assertDoesNotExist()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun retainedFavoriteActionDoesNothingAfterPlaybackAdvances(): Unit =
        runComposeUiTest {
            val controller = PlaybackController(ImmediatePlaybackEngine())
            controller.setQueue(playableTracks(), selectedTrackId = "first")
            val requests = mutableListOf<Pair<String, Boolean>>()
            setContent {
                Box(Modifier.size(390.dp, 844.dp)) {
                    NowPlayingContent(
                        track = displayTrack(),
                        playbackState = controller.state.value,
                        playbackController = controller,
                        labels = recoveryLabels,
                        artworkLoader = { null },
                        onBack = {},
                        sleepTimerState = SleepTimerState(),
                        onArmSleepTimer = { _, _ -> },
                        onArmSleepTimerAfterCompletions = { _, _ -> },
                        onCancelSleepTimer = {},
                        favoriteTrackIds = emptySet(),
                        onSetTrackFavorite = { id, favorite ->
                            requests += id to favorite
                        },
                        isCurrentTrackAvailableInLibrary = true,
                        activePanel = NowPlayingPanel.Controls,
                        onPanelChange = {},
                        queueContent = { TestQueueContent {} },
                    )
                }
            }

            controller.setQueue(playableTracks(), selectedTrackId = "second")
            onNodeWithTag(NowPlayingFavoriteTestTag).performClick()
            waitForIdle()

            assertEquals(emptyList(), requests)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun errorWithoutDetailsUsesLocalizedPlaybackStatus(): Unit {
        listOf(
                Locale.ENGLISH to "Playback error",
                Locale.SIMPLIFIED_CHINESE to "播放错误",
            )
            .forEach { (locale, expected) ->
                withLocale(locale) {
                    runComposeUiTest {
                        val controller =
                            PlaybackController(ImmediatePlaybackEngine())
                        try {
                            setContent {
                                mountedRecoveryNowPlaying(
                                    track = displayTrack(),
                                    playbackState =
                                        PlaybackState(
                                            status = PlaybackStatus.Error),
                                    controller = controller,
                                )
                            }
                            onNode(
                                    hasTestTag(NowPlayingStatusTestTag) and
                                        hasText(expected))
                                .assertIsDisplayed()
                        } finally {
                            controller.release()
                        }
                    }
                }
            }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun transportFollowsOccurrenceTraversalAcrossModes(): Unit = runComposeUiTest {
        val controller = PlaybackController(ImmediatePlaybackEngine())
        val tracks = playableTracks()
        controller.setQueue(tracks, selectedTrackId = "third")
        setContent {
            mountedRecoveryNowPlaying(displayTrack(), controller.state.collectAsState().value, controller)
        }
        fun checkActions() {
            waitForIdle()
            val snapshot = controller.state.value
            val prev = onNodeWithTag(NowPlayingPreviousTestTag)
            val next = onNodeWithTag(NowPlayingNextTestTag)
            if (controller.canSkipToPrevious(snapshot)) prev.assertIsEnabled() else prev.assertIsNotEnabled()
            if (controller.canSkipToNext(snapshot)) next.assertIsEnabled() else next.assertIsNotEnabled()
        }
        checkActions()
        controller.setRepeatMode(RepeatMode.RepeatPlaylist)
        checkActions()
        controller.setRepeatMode(RepeatMode.RepeatOne)
        checkActions()
        controller.setQueue(listOf(tracks.first()), selectedTrackId = "first")
        checkActions()
        controller.setQueue(tracks + tracks.first(), selectedTrackId = "first")
        controller.setShuffleMode(ShuffleMode.On)
        checkActions()
        repeat(3) {
            onNodeWithTag(NowPlayingNextTestTag).performScrollTo().performClick()
            checkActions()
        }
        onNodeWithTag(NowPlayingNextTestTag).assertIsNotEnabled()
        controller.release()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun expandedContentRendersErrorAndDispatchesModeAndTransportControls():
        Unit = runComposeUiTest {
        val engine = ImmediatePlaybackEngine()
        val controller = PlaybackController(engine)
        controller.setQueue(playableTracks(), selectedTrackId = "second")
        var backCallbacks = 0
        setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState =
                        controller.state.collectAsState().value.copy(
                            positionMillis = 9_999L,
                            durationMillis = 1_000L,
                            status = PlaybackStatus.Error,
                            error = PlaybackError("Unavailable locally"),
                            repeatMode = RepeatMode.StopAfterQueue,
                            shuffleMode = ShuffleMode.Off,
                        ),
                    playbackController = controller,
                    labels =
                        NowPlayingScreenLabels(
                            "Play", "Pause", "Album art", "Artist - Album"),
                    artworkLoader = { null },
                    onBack = { backCallbacks += 1 },
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }

        onAllNodes(hasText("Unavailable locally"))[0].assertExists()
        onAllNodes(hasText(displayTrack().title)).assertCountEquals(1)
        onAllNodes(hasText("Artist - Album")).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingContentRootTestTag))
            .assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingPreviousTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingPlayPauseTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingNextTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingShuffleTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingRepeatTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingProgressTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingTrackNumberTestTag))
            .assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingStatusTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingTitleTestTag)).assertCountEquals(1)
        onAllNodes(hasTestTag(NowPlayingSubtitleTestTag)).assertCountEquals(1)
        onNodeWithTag(NowPlayingPreviousTestTag)
            .performScrollTo()
            .performClick()
        waitForIdle()
        val afterPrevious = controller.state.value.currentTrack?.id
        assertEquals(ShuffleMode.Off, controller.state.value.shuffleMode)
        assertEquals("first", afterPrevious)
        onNodeWithTag(NowPlayingPreviousTestTag).assertIsNotEnabled()
        onNodeWithTag(NowPlayingNextTestTag).assertIsEnabled()
        onNodeWithTag(NowPlayingPlayPauseTestTag)
            .performScrollTo()
            .performClick()
        waitForIdle()
        val loadCallsAfterPlay = engine.loadCalls
        assertEquals(true, loadCallsAfterPlay > 0)
        onNodeWithTag(NowPlayingNextTestTag).performScrollTo().performClick()
        waitForIdle()
        val afterNext = controller.state.value.currentTrack?.id
        assertEquals("second", afterNext)
        onNodeWithTag(NowPlayingShuffleTestTag).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(NowPlayingRepeatTestTag).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(NowPlayingProgressTestTag)
            .performScrollTo()
            .performTouchInput {
                click(Offset(0f, center.y))
            }
        waitForIdle()
        onNodeWithTag(NowPlayingProgressTestTag).performTouchInput {
            swipe(center, Offset(width.toFloat(), center.y))
        }
        waitForIdle()
        onNodeWithTag(NowPlayingContentRootTestTag).performTouchInput {
            swipe(Offset(1f, center.y), Offset(120f, center.y))
        }
        waitForIdle()

        assertEquals(ShuffleMode.On, controller.state.value.shuffleMode)
        assertEquals(
            RepeatMode.RepeatPlaylist, controller.state.value.repeatMode)
        assertEquals("first", afterPrevious)
        assertEquals("second", afterNext)
        assertEquals("second", controller.state.value.currentTrack?.id)
        assertEquals(true, loadCallsAfterPlay > 0)
        assertEquals(listOf(0L, 1_000L), engine.seekPositions)
        assertEquals(1, backCallbacks)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun expandedContentUsesCompactAndSplitProductionLayoutBranches():
        Unit = runComposeUiTest {
        val controller = PlaybackController(ImmediatePlaybackEngine())
        setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState = PlaybackState(),
                    playbackController = controller,
                    labels =
                        NowPlayingScreenLabels(
                            "Play", "Pause", "Album art", "Artist - Album"),
                    artworkLoader = { null },
                    onBack = {},
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }
        onNodeWithTag(NowPlayingCompactLayoutTestTag).assertExists()
        onNodeWithTag(NowPlayingSplitLayoutTestTag).assertDoesNotExist()
        setContent {
            Box(Modifier.size(1_200.dp, 800.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState = PlaybackState(),
                    playbackController = controller,
                    labels =
                        NowPlayingScreenLabels(
                            "Play", "Pause", "Album art", "Artist - Album"),
                    artworkLoader = { null },
                    onBack = {},
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }
        onNodeWithTag(NowPlayingSplitLayoutTestTag).assertExists()
        onNodeWithTag(NowPlayingCompactLayoutTestTag).assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun compactShortHeightPrioritizesControlsOverArtwork(): Unit =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides
                        androidx.compose.ui.unit.Density(1f, 2f),
                ) {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        NowPlayingContent(
                            track = displayTrack(),
                            playbackState = PlaybackState(),
                            playbackController =
                                PlaybackController(ImmediatePlaybackEngine()),
                            labels = recoveryLabels,
                            artworkLoader = { null },
                            onBack = {},
                            sleepTimerState = SleepTimerState(),
                            onArmSleepTimer = { _, _ -> },
                            onArmSleepTimerAfterCompletions = { _, _ -> },
                            onCancelSleepTimer = {},
                            activePanel = NowPlayingPanel.Controls,
                            onPanelChange = {},
                            queueContent = { TestQueueContent {} },
                        )
                    }
                }
            }
            waitForIdle()
            val artwork =
                onNodeWithTag(NowPlayingArtworkPaneTestTag)
                    .fetchSemanticsNode()
                    .boundsInRoot
            assertTrue(artwork.height <= 220f)
            onNodeWithTag(NowPlayingCompactLayoutTestTag).assertExists()
            onNodeWithTag(NowPlayingPlayPauseTestTag)
                .performScrollTo()
                .assertIsDisplayed()
                .performClick()
            onNodeWithTag(NowPlayingNextTestTag)
                .performScrollTo()
                .assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun queueSidebarAppearsOnlyWhenEveryPaneFits(): Unit =
        runComposeUiTest {
            val controller = PlaybackController(ImmediatePlaybackEngine())
            val panel = mutableStateOf(NowPlayingPanel.Queue)
            for ((width, expectsSidebar) in
                listOf(1_015.dp to false, 1_016.dp to true)) {
                setContent {
                    Box(Modifier.size(width, 800.dp)) {
                        NowPlayingContent(
                            track = displayTrack(),
                            playbackState = PlaybackState(),
                            playbackController = controller,
                            labels = recoveryLabels,
                            artworkLoader = { null },
                            onBack = {},
                            sleepTimerState = SleepTimerState(),
                            onArmSleepTimer = { _, _ -> },
                            onArmSleepTimerAfterCompletions = { _, _ -> },
                            onCancelSleepTimer = {},
                            activePanel = panel.value,
                            onPanelChange = { panel.value = it },
                            queueContent = { TestQueueContent {} },
                        )
                    }
                }
                if (expectsSidebar) {
                    val queueBounds =
                        onNodeWithTag(NowPlayingQueuePanelTestTag)
                            .fetchSemanticsNode()
                            .boundsInRoot
                    assertEquals(280f, queueBounds.width)
                    onNodeWithTag(NowPlayingSplitLayoutTestTag).assertExists()
                    onNodeWithTag(NowPlayingPlayPauseTestTag)
                        .assertIsDisplayed()
                } else {
                    val queueBounds =
                        onNodeWithTag(NowPlayingQueuePanelTestTag)
                            .fetchSemanticsNode()
                            .boundsInRoot
                    assertTrue(queueBounds.width > 280f)
                    onAllNodes(hasTestTag(NowPlayingSplitLayoutTestTag))
                        .assertCountEquals(0)
                    onAllNodes(hasTestTag(NowPlayingPlayPauseTestTag))
                        .assertCountEquals(0)
                    onNodeWithText("Queue fixture").assertExists()
                }
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun expandedControlsKeepArtworkInsideSafeAreaAndOfferNamedClose():
        Unit = runComposeUiTest {
        var closes = 0
        var closeLabel = ""
        setContent {
            closeLabel = stringResource(Res.string.close_player)
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState = PlaybackState(),
                    playbackController =
                        PlaybackController(ImmediatePlaybackEngine()),
                    labels = recoveryLabels,
                    artworkLoader = { null },
                    onBack = { closes++ },
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }

        val root =
            onNodeWithTag(NowPlayingContentRootTestTag)
                .fetchSemanticsNode()
                .boundsInRoot
        val artwork =
            onNodeWithTag(NowPlayingArtworkPaneTestTag)
                .fetchSemanticsNode()
                .boundsInRoot
        assertTrue(artwork.top > root.top)
        assertTrue(artwork.bottom < root.bottom)
        onNodeWithTag("NowPlayingClose")
            .assertIsDisplayed()
            .assertHasClickAction()
        onNodeWithContentDescription(closeLabel)
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, closes)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun queuePanelSharesWidePlayerSpaceAndBackRestoresControls(): Unit =
        runComposeUiTest {
            val controller = PlaybackController(ImmediatePlaybackEngine())
            val panel = mutableStateOf(NowPlayingPanel.Queue)
            val queueContent: @Composable () -> Unit = {
                TestQueueContent {
                    panel.value = NowPlayingPanel.Controls
                }
            }

            setContent {
                Box(Modifier.size(1_280.dp, 800.dp)) {
                    NowPlayingContent(
                        track = displayTrack(),
                        playbackState = PlaybackState(),
                        playbackController = controller,
                        labels = recoveryLabels,
                        artworkLoader = { null },
                        onBack = {},
                        sleepTimerState = SleepTimerState(),
                        onArmSleepTimer = { _, _ -> },
                        onArmSleepTimerAfterCompletions = { _, _ -> },
                        onCancelSleepTimer = {},
                        activePanel = panel.value,
                        onPanelChange = { panel.value = it },
                        queueContent = queueContent,
                    )
                }
            }

            onAllNodes(hasText("Queue fixture")).assertCountEquals(1)
            onAllNodes(hasTestTag(NowPlayingPlayPauseTestTag))
                .assertCountEquals(1)
            onAllNodes(hasTestTag(NowPlayingContentRootTestTag))
                .assertCountEquals(1)
            onAllNodes(hasText("Back to player"))[0].performClick()
            waitForIdle()
            onAllNodes(hasText("Queue fixture")).assertCountEquals(0)
            onAllNodes(hasTestTag(NowPlayingPlayPauseTestTag))
                .assertCountEquals(1)

            panel.value = NowPlayingPanel.Queue
            setContent {
                Box(Modifier.size(800.dp, 600.dp)) {
                    NowPlayingContent(
                        track = displayTrack(),
                        playbackState = PlaybackState(),
                        playbackController = controller,
                        labels = recoveryLabels,
                        artworkLoader = { null },
                        onBack = {},
                        sleepTimerState = SleepTimerState(),
                        onArmSleepTimer = { _, _ -> },
                        onArmSleepTimerAfterCompletions = { _, _ -> },
                        onCancelSleepTimer = {},
                        activePanel = panel.value,
                        onPanelChange = { panel.value = it },
                        queueContent = queueContent,
                    )
                }
            }
            onAllNodes(hasText("Queue fixture")).assertCountEquals(1)
            onAllNodes(hasTestTag(NowPlayingPlayPauseTestTag))
                .assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun expandedContentRendersNormalStatus(): Unit = runComposeUiTest {
        val controller = PlaybackController(ImmediatePlaybackEngine())
        setContent {
            Box(Modifier.size(390.dp, 844.dp)) {
                NowPlayingContent(
                    track = displayTrack(),
                    playbackState =
                        PlaybackState(status = PlaybackStatus.Playing),
                    playbackController = controller,
                    labels =
                        NowPlayingScreenLabels(
                            "Play", "Pause", "Album art", "Artist - Album"),
                    artworkLoader = { null },
                    onBack = {},
                    sleepTimerState = SleepTimerState(),
                    onArmSleepTimer = { _, _ -> },
                    onArmSleepTimerAfterCompletions = { _, _ -> },
                    onCancelSleepTimer = {},
                    activePanel = NowPlayingPanel.Controls,
                    onPanelChange = {},
                    queueContent = { TestQueueContent {} },
                )
            }
        }
        onAllNodes(hasTestTag(NowPlayingStatusTestTag)).assertCountEquals(1)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun errorStateRendersExactlyOneFailureRecoveryActionPerCommandWithLocalizedSummary():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.MissingFile,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = controller.state.collectAsState().value,
                    controller = controller,
                    width = 1200.dp,
                    height = 800.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onAllNodes(hasTestTag(NowPlayingRetryFailureTestTag))
                .assertCountEquals(1)
            onAllNodes(hasTestTag(NowPlayingSkipFailureTestTag))
                .assertCountEquals(1)
            onAllNodes(hasTestTag(NowPlayingRemoveFailureTestTag))
                .assertCountEquals(1)
            onAllNodes(hasText("Unavailable locally")).assertCountEquals(1)
            onAllNodes(hasText("This media file is missing"))
                .assertCountEquals(1)
            onAllNodes(hasText("Retry")).assertCountEquals(1)
            onAllNodes(hasText("Skip")).assertCountEquals(1)
            onAllNodes(hasText("Remove from queue")).assertCountEquals(1)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun focusedRecoveryActionContrastsWithPrimaryFillAndSurface():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.MissingFile,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "second")
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette,
                ) {
                    mountedRecoveryNowPlaying(
                        track = displayTrack(),
                        playbackState = controller.state.collectAsState().value,
                        controller = controller,
                        width = 1_200.dp,
                        height = 800.dp,
                    )
                }
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }

            val retry = onNodeWithTag(NowPlayingRetryFailureTestTag)
            retry.performSemanticsAction(SemanticsActions.RequestFocus)
            retry.assertIsFocused()
            val pixels = retry.captureToImage().toPixelMap()
            val centerY = pixels.height / 2
            assertEquals(
                lightHausPalette.essentialBoundary.toArgb(),
                pixels[0, centerY].toArgb(),
                "Primary action should draw an outer boundary against its surface",
            )
            assertEquals(
                lightHausPalette.onPrimaryAction.toArgb(),
                pixels[3, centerY].toArgb(),
                "Primary action should draw an inner boundary against its primary fill",
            )
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun splitErrorStateKeepsRecoveryAndTransportControlsReachableAtShortViewport():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.MissingFile,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = controller.state.collectAsState().value,
                    controller = controller,
                    width = 800.dp,
                    height = 416.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingSplitLayoutTestTag).assertExists()
            val cover = onNodeWithTag(NowPlayingArtworkPaneTestTag).fetchSemanticsNode().boundsInRoot
            assertEquals(cover.width, cover.height)
            assertTrue(cover.height <= 416 - 48 - 48)
            onNodeWithTag(NowPlayingRetryFailureTestTag)
                .performScrollTo()
                .assertHasClickAction()
            onNodeWithTag(NowPlayingNextTestTag)
                .performScrollTo()
                .assertHasClickAction()
            onNodeWithTag(NowPlayingProgressTestTag)
                .performScrollTo()
                .assertExists()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun retryFailureRecoveryReloadsOnlyTheFailedOccurrenceAndClearsTheSection():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.DecoderFailure,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = controller.state.collectAsState().value,
                    controller = controller,
                    width = 1200.dp,
                    height = 800.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingRetryFailureTestTag).assertExists()
            engine.failLoadWith = null
            onNodeWithTag(NowPlayingRetryFailureTestTag).performClick()
            waitUntil(timeoutMillis = 5_000) {
                engine.events() ==
                    listOf(
                        EngineEvent.Load("second"),
                        EngineEvent.Play,
                    )
            }
            waitForIdle()
            assertEquals(
                listOf(EngineEvent.Load("second"), EngineEvent.Play),
                engine.events(),
            )
            assertEquals("second", controller.state.value.currentTrack?.id)
            assertEquals(null, controller.state.value.error)
            onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun skipFailureRecoveryLoadsTheEffectiveSuccessorWithoutWrapping():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.UnsupportedFormat,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = controller.state.collectAsState().value,
                    controller = controller,
                    width = 1200.dp,
                    height = 800.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingSkipFailureTestTag).assertExists()
            engine.failLoadWith = null
            onNodeWithTag(NowPlayingSkipFailureTestTag).performClick()
            waitUntil(timeoutMillis = 5_000) {
                engine.events() ==
                    listOf(
                        EngineEvent.Load("third"),
                        EngineEvent.Play,
                    )
            }
            waitForIdle()
            assertEquals("third", controller.state.value.currentTrack?.id)
            assertEquals(
                listOf("first", "second", "third"),
                controller.state.value.queue.map { it.track.id },
            )
            assertEquals(null, controller.state.value.error)
            onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun removeFailureRecoveryRemovesOnlyTheFailedOccurrenceAndAutoplaysItsSuccessor():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.AccessLost,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = controller.state.collectAsState().value,
                    controller = controller,
                    width = 1200.dp,
                    height = 800.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingRemoveFailureTestTag).assertExists()
            engine.failLoadWith = null
            onNodeWithTag(NowPlayingRemoveFailureTestTag).performClick()
            waitUntil(timeoutMillis = 5_000) {
                engine.events() ==
                    listOf(
                        EngineEvent.Load("third"),
                        EngineEvent.Play,
                    )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.currentTrack?.id == "third"
            }
            waitForIdle()
            assertEquals(
                listOf("first", "third"),
                controller.state.value.queue.map { it.track.id },
            )
            assertEquals(null, controller.state.value.error)
            onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun finalOccurrenceFailureRecoveryRemovalClearsEngineAndKeepsRemainingQueueIdle():
        Unit = withEnglishLocale {
        runComposeUiTest {
            val engine = RecoveryPlaybackEngine()
            val controller = PlaybackController(engine)
            engine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.MissingFile,
                )
            controller.setQueue(playableTracks(), selectedTrackId = "third")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = controller.state.collectAsState().value,
                    controller = controller,
                    width = 1200.dp,
                    height = 800.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingRemoveFailureTestTag).assertExists()
            engine.failLoadWith = null
            onNodeWithTag(NowPlayingRemoveFailureTestTag).performClick()
            waitUntil(timeoutMillis = 5_000) {
                controller.state.value.status == PlaybackStatus.Idle &&
                    controller.state.value.currentTrack == null
            }
            waitForIdle()
            assertEquals(
                listOf("first", "second"),
                controller.state.value.queue.map { it.track.id },
            )
            assertEquals(emptyList(), engine.events())
            onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
            onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun pausedLoadingAndOccurrenceLessErrorStatesExposeNoFailureRecoveryNodes():
        Unit = runComposeUiTest {
        val controller = PlaybackController(ImmediatePlaybackEngine())
        val occurrence = QueueOccurrence("current", playableTracks()[0])
        val failedWithoutOccurrence =
            PlaybackState(
                status = PlaybackStatus.Error,
                error = PlaybackError("Unavailable locally"),
            )
        setContent {
            mountedRecoveryNowPlaying(
                track = displayTrack(),
                playbackState =
                    PlaybackState(
                        status = PlaybackStatus.Paused,
                        queue = listOf(occurrence),
                        currentOccurrenceId = occurrence.id,
                    ),
                controller = controller,
            )
        }
        waitForIdle()
        onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
        onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
        onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
        setContent {
            mountedRecoveryNowPlaying(
                track = displayTrack(),
                playbackState =
                    PlaybackState(
                        status = PlaybackStatus.Loading,
                        queue = listOf(occurrence),
                        currentOccurrenceId = occurrence.id,
                    ),
                controller = controller,
            )
        }
        waitForIdle()
        onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
        onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
        onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
        setContent {
            mountedRecoveryNowPlaying(
                track = displayTrack(),
                playbackState = failedWithoutOccurrence,
                controller = controller,
            )
        }
        waitForIdle()
        onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()
        onNodeWithTag(NowPlayingSkipFailureTestTag).assertDoesNotExist()
        onNodeWithTag(NowPlayingRemoveFailureTestTag).assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun compactErrorStateKeepsRecoveryProgressAndTransportControlsReachable():
        Unit = withEnglishLocale {
        runComposeUiTest {
            // Production compact viewport (narrow 390dp phone, bounded 700dp
            // height): the error-only recovery section plus the existing
            // scrubber and transport row overflow a fixed non-scrollable pane,
            // so every control must stay reachable through real pointer paths.
            // Each scenario uses a fresh active-error controller.

            // Scenario 1: recovery actions are reachable and clickable; Retry
            // actually dispatches through a pointer click.
            val retryEngine = RecoveryPlaybackEngine()
            val retryController = PlaybackController(retryEngine)
            retryEngine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.MissingFile,
                )
            retryController.setQueue(
                playableTracks(), selectedTrackId = "second")
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, 2f),
                ) {
                    mountedRecoveryNowPlaying(
                        track = displayTrack(),
                        playbackState =
                            retryController.state.collectAsState().value,
                        controller = retryController,
                        width = 320.dp,
                        height = 700.dp,
                    )
                }
            }
            waitUntil(timeoutMillis = 5_000) {
                retryController.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingRetryFailureTestTag)
                .performScrollTo()
                .assertHasClickAction()
            onNodeWithTag(NowPlayingSkipFailureTestTag)
                .performScrollTo()
                .assertHasClickAction()
            onNodeWithTag(NowPlayingRemoveFailureTestTag)
                .performScrollTo()
                .assertHasClickAction()
            for (tag in listOf(NowPlayingRetryFailureTestTag, NowPlayingSkipFailureTestTag,
                NowPlayingRemoveFailureTestTag, NowPlayingTimerButtonTestTag,
                NowPlayingShuffleTestTag, NowPlayingRepeatTestTag)) {
                onNodeWithTag(tag).performScrollTo().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            }
            retryEngine.failLoadWith = null
            onNodeWithTag(NowPlayingRetryFailureTestTag)
                .performScrollTo()
                .performTouchInput { click(center) }
            waitUntil(timeoutMillis = 5_000) {
                retryEngine.events() ==
                    listOf(
                        EngineEvent.Load("second"),
                        EngineEvent.Play,
                    )
            }
            waitForIdle()
            assertEquals(
                listOf(EngineEvent.Load("second"), EngineEvent.Play),
                retryEngine.events(),
            )
            assertEquals("second", retryController.state.value.currentTrack?.id)
            onNodeWithTag(NowPlayingRetryFailureTestTag).assertDoesNotExist()

            // Scenario 2: the next-track transport control below the recovery
            // section stays reachable in the bounded compact viewport and
            // dispatches through a real pointer click while the error is
            // active.
            val nextEngine = RecoveryPlaybackEngine()
            val nextController = PlaybackController(nextEngine)
            nextEngine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.DecoderFailure,
                )
            nextController.setQueue(
                playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState = nextController.state.collectAsState().value,
                    controller = nextController,
                    height = 700.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                nextController.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            nextEngine.failLoadWith = null
            onNodeWithTag(NowPlayingNextTestTag)
                .performScrollTo()
                .performTouchInput { click(center) }
            waitUntil(timeoutMillis = 5_000) {
                nextEngine.events() ==
                    listOf(
                        EngineEvent.Load("third"),
                        EngineEvent.Play,
                    )
            }
            waitForIdle()
            assertEquals(
                listOf(EngineEvent.Load("third"), EngineEvent.Play),
                nextEngine.events(),
            )
            assertEquals("third", nextController.state.value.currentTrack?.id)

            // Scenario 3: the progress scrubber stays reachable in the same
            // bounded compact viewport while the error is active and seeks
            // through a real pointer gesture.
            val scrubEngine = RecoveryPlaybackEngine()
            val scrubController = PlaybackController(scrubEngine)
            scrubEngine.failLoadWith =
                PlaybackError(
                    "Unavailable locally",
                    kind = PlaybackFailureKind.AccessLost,
                )
            scrubController.setQueue(
                playableTracks(), selectedTrackId = "second")
            setContent {
                mountedRecoveryNowPlaying(
                    track = displayTrack(),
                    playbackState =
                        scrubController.state.collectAsState().value,
                    controller = scrubController,
                    height = 700.dp,
                )
            }
            waitUntil(timeoutMillis = 5_000) {
                scrubController.state.value.status == PlaybackStatus.Error
            }
            waitForIdle()
            onNodeWithTag(NowPlayingProgressTestTag)
                .performScrollTo()
                .performTouchInput {
                    swipe(center, Offset(width.toFloat(), center.y))
                }
            waitUntil(timeoutMillis = 5_000) {
                scrubEngine.seekPositions.isNotEmpty()
            }
            assertEquals(1_000L, scrubEngine.seekPositions.last())
        }
    }

    private fun displayPlaybackState(): PlaybackState =
        PlaybackState(
            currentOccurrenceId = "display",
            queue = listOf(QueueOccurrence("display", playableTracks()[0])),
        )

    private fun displayTrack(): Track =
        Track(
            id = "first",
            title =
                "A deliberately long title that remains bounded in the content pane",
            artist = "Artist",
            album = "Album",
            durationSeconds = 1,
            accent = TrackAccent(0xFF123456, 0xFF654321),
            source = AudioSource.FilePath("first.mp3"),
            trackNumber = 3,
        )

    private fun playableTracks(): List<PlayableTrack> =
        listOf("first", "second", "third").map { id ->
            PlayableTrack(
                id = id,
                title = id,
                artist = "Artist",
                album = "Album",
                durationMillis = 1_000L,
                source = AudioSource.FilePath("$id.mp3"),
            )
        }

    private class ImmediatePlaybackEngine : PlatformPlaybackEngine {
        var loadCalls: Int = 0
        val seekPositions: MutableList<Long> = mutableListOf()
        override var listener: PlaybackEngineListener? = null

        override suspend fun loadPaused(
            track: PlayableTrack,
            generation: Long
        ): LoadedPlayback {
            loadCalls += 1
            return LoadedPlayback(generation, track.durationMillis)
        }

        override fun clear(generation: Long): Unit = Unit

        override fun setUserTransportEnabled(enabled: Boolean): Unit = Unit

        override fun setPlaybackGain(gain: Float): Unit = Unit

        override fun play(playbackRunId: Long): Unit = Unit

        override fun pause(): Unit = Unit

        override fun stop(): Unit = Unit

        override fun seekTo(positionMillis: Long): Unit {
            seekPositions += positionMillis
        }

        override fun release(): Unit = Unit
    }
}

private sealed interface EngineEvent {
    data class Load(val trackId: String) : EngineEvent

    data object Play : EngineEvent
}

/**
 * Engine double that records successful loads and plays, and fails its next
 * load with a structured [PlaybackError] while [failLoadWith] is set. A failed
 * load never records an event, so recovery transitions are observed exactly.
 */
private class RecoveryPlaybackEngine : PlatformPlaybackEngine {
    var failLoadWith: PlaybackError? = null
    private val recordedEvents = CopyOnWriteArrayList<EngineEvent>()
    val seekPositions = CopyOnWriteArrayList<Long>()
    override var listener: PlaybackEngineListener? = null

    fun events(): List<EngineEvent> = recordedEvents

    override suspend fun loadPaused(
        track: PlayableTrack,
        generation: Long
    ): LoadedPlayback {
        failLoadWith?.let { throw PlaybackFailureException(it) }
        recordedEvents += EngineEvent.Load(track.id)
        return LoadedPlayback(generation, track.durationMillis)
    }

    override fun clear(generation: Long): Unit = Unit

    override fun setUserTransportEnabled(enabled: Boolean): Unit = Unit

    override fun setPlaybackGain(gain: Float): Unit = Unit

    override fun play(playbackRunId: Long): Unit {
        recordedEvents += EngineEvent.Play
    }

    override fun pause(): Unit = Unit

    override fun stop(): Unit = Unit

    override fun seekTo(positionMillis: Long): Unit {
        seekPositions += positionMillis
    }

    override fun release(): Unit = Unit
}

private val recoveryLabels =
    NowPlayingScreenLabels(
        play = "Play",
        pause = "Pause",
        albumArtwork = "Album art",
        currentTrackArtistAlbum = "Artist - Album",
    )

@androidx.compose.runtime.Composable
private fun mountedRecoveryNowPlaying(
    track: Track,
    playbackState: PlaybackState,
    controller: PlaybackController,
    width: Dp = 390.dp,
    height: Dp = 844.dp,
): Unit {
    val panel = remember { mutableStateOf(NowPlayingPanel.Controls) }
    Box(Modifier.size(width, height)) {
        NowPlayingContent(
            track = track,
            playbackState = playbackState,
            playbackController = controller,
            labels = recoveryLabels,
            artworkLoader = { null },
            onBack = {},
            sleepTimerState = SleepTimerState(),
            onArmSleepTimer = { _, _ -> },
            onArmSleepTimerAfterCompletions = { _, _ -> },
            onCancelSleepTimer = {},
            activePanel = panel.value,
            onPanelChange = { panel.value = it },
            queueContent = { TestQueueContent {} },
        )
    }
}

private fun withEnglishLocale(block: () -> Unit): Unit =
    withLocale(Locale.ENGLISH, block)

private fun withLocale(locale: Locale, block: () -> Unit): Unit {
    val original = Locale.getDefault()
    try {
        Locale.setDefault(locale)
        block()
    } finally {
        Locale.setDefault(original)
    }
}
