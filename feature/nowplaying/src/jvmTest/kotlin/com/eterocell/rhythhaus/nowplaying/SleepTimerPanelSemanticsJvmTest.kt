package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.FakePlaybackEngine
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackStatus
import com.eterocell.rhythhaus.SleepTimerMode
import com.eterocell.rhythhaus.SleepTimerState
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.TrackAccent
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.hausPalette
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

private val lightHausPalette = hausPalette(HausPaletteId.Moss, isDark = false)

public class SleepTimerPanelSemanticsJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun singularTimerSummariesUseLocalizedQuantity(): Unit =
        withLocale(Locale.ENGLISH) {
            runComposeUiTest {
                var state by
                    mutableStateOf(
                        SleepTimerState(
                            mode = SleepTimerMode.Timed,
                            remainingMillis = 1_000L),
                    )
                setContent {
                    Text(sleepTimerActiveSummary(state, "on", "off").orEmpty())
                }
                onNode(hasText("Stops in 1 second; 10-second fade off"))
                    .assertExists()
                runOnIdle { state = state.copy(remainingMillis = 60_000L) }
                onNode(hasText("Stops in 1 minute; 10-second fade off"))
                    .assertExists()
                runOnIdle {
                    state =
                        SleepTimerState(
                            mode = SleepTimerMode.TrackCount,
                            remainingTracks = 1)
                }
                onNode(
                        hasText(
                            "Stops after 1 remaining track; 10-second fade off"))
                    .assertExists()
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun cancellingAnArmedFadeResetsTheNextTimerChoice(): Unit =
        withLocale(Locale.ENGLISH) {
            runComposeUiTest {
                val controller = sleepTimerController()
                try {
                    mountSleepTimer(controller)
                    onNodeWithTag(NowPlayingTimerButtonTestTag)
                        .performScrollTo()
                        .performClick()
                    onNodeWithTag(NowPlayingSleepTimerFadeTestTag)
                        .performClick()
                    onNodeWithTag(NowPlayingSleepTimer15MinutesTestTag)
                        .performScrollTo()
                        .performClick()
                    waitUntil(timeoutMillis = 5_000) {
                        controller.sleepTimerState.value.fadeEnabled
                    }
                    onNodeWithTag(NowPlayingSleepTimerCancelTestTag)
                        .performClick()
                    waitUntil(timeoutMillis = 5_000) {
                        controller.sleepTimerState.value == SleepTimerState()
                    }
                    waitForIdle()
                    onNodeWithTag(NowPlayingSleepTimer15MinutesTestTag)
                        .performScrollTo()
                        .performClick()
                    waitUntil(timeoutMillis = 5_000) {
                        controller.sleepTimerState.value.mode ==
                            SleepTimerMode.Timed
                    }
                    assertEquals(
                        false, controller.sleepTimerState.value.fadeEnabled)
                } finally {
                    controller.release()
                }
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun activeTimerStatusSurvivesLeavingSetupAndClearsAfterCancellation():
        Unit =
        withLocale(Locale.ENGLISH) {
            listOf(390.dp to 844.dp, 1280.dp to 800.dp).forEach {
                (width, height) ->
                runComposeUiTest {
                    val controller = sleepTimerController()
                    try {
                        mountSleepTimer(controller, width, height)
                        onNodeWithTag(NowPlayingTimerButtonTestTag)
                            .performScrollTo()
                            .performClick()
                        onNodeWithTag(NowPlayingSleepTimer15MinutesTestTag)
                            .performScrollTo()
                            .performClick()
                        waitUntil(timeoutMillis = 5_000) {
                            controller.sleepTimerState.value.mode ==
                                SleepTimerMode.Timed
                        }
                        onNodeWithTag(NowPlayingPanelBackTestTag).performClick()
                        val timedSummary =
                            "Stops in 15 minutes; 10-second fade off"
                        onNode(hasText(timedSummary))
                            .performScrollTo()
                            .assertIsDisplayed()
                        onNodeWithTag(NowPlayingTimerButtonTestTag)
                            .assert(
                                SemanticsMatcher.expectValue(
                                    SemanticsProperties.StateDescription,
                                    timedSummary))

                        controller.armSleepTimerAfterCompletions(
                            3, fadeEnabled = true)
                        waitUntil(timeoutMillis = 5_000) {
                            controller.sleepTimerState.value.remainingTracks ==
                                3
                        }
                        val trackSummary =
                            "Stops after 3 remaining tracks; 10-second fade on"
                        onNode(hasText(trackSummary))
                            .performScrollTo()
                            .assertIsDisplayed()
                        onNode(hasText(timedSummary)).assertDoesNotExist()

                        controller.cancelSleepTimer()
                        waitUntil(timeoutMillis = 5_000) {
                            controller.sleepTimerState.value.mode == null
                        }
                        onNode(hasText(trackSummary)).assertDoesNotExist()
                        onNodeWithTag(NowPlayingTimerButtonTestTag)
                            .assert(
                                SemanticsMatcher.keyNotDefined(
                                    SemanticsProperties.StateDescription))
                    } finally {
                        controller.release()
                    }
                }
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun focusedFadeToggleUsesTwoToneContrastOnItsPulseFill(): Unit =
        withLocale(Locale.ENGLISH) {
            runSleepTimerUiTest { controller ->
                mountSleepTimer(controller)
                onNodeWithTag(NowPlayingTimerButtonTestTag)
                    .performScrollTo()
                    .performClick()
                waitForIdle()
                onNodeWithTag(NowPlayingSleepTimerFadeTestTag).performClick()
                waitForIdle()

                val fadeToggle = onNodeWithTag(NowPlayingSleepTimerFadeTestTag)
                fadeToggle.performSemanticsAction(
                    SemanticsActions.RequestFocus,
                )
                fadeToggle.assertIsFocused()
                val pixels = fadeToggle.captureToImage().toPixelMap()
                val centerY = pixels.height / 2
                assertEquals(
                    lightHausPalette.essentialBoundary.toArgb(),
                    pixels[1, centerY].toArgb(),
                    "Fade toggle should draw an outer boundary against its parent",
                )
                assertEquals(
                    lightHausPalette.background.toArgb(),
                    pixels[3, centerY].toArgb(),
                    "Fade toggle should draw an inner boundary against its pulse fill",
                )
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun timerPanelReturnsToPrimaryTransport(): Unit =
        withLocale(Locale.ENGLISH) {
            listOf(390.dp to 844.dp, 800.dp to 600.dp).forEach { (width, height)
                ->
                runComposeUiTest {
                    val controller = sleepTimerController()
                    try {
                        mountSleepTimer(
                            controller = controller,
                            width = width,
                            height = height)
                        onNodeWithTag(NowPlayingTimerButtonTestTag)
                            .performScrollTo()
                            .performClick()
                        onNodeWithTag(NowPlayingTimerPanelTestTag)
                            .assertIsDisplayed()
                        onNodeWithTag(NowPlayingPanelBackTestTag).performClick()
                        onNodeWithTag(NowPlayingPlayPauseTestTag)
                            .performScrollTo()
                            .assertIsDisplayed()
                        onNodeWithTag(NowPlayingPreviousTestTag)
                            .assertIsDisplayed()
                        onNodeWithTag(NowPlayingNextTestTag).assertIsDisplayed()
                    } finally {
                        controller.release()
                    }
                }
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun idleTimerControlsArmWithSelectedFadeAndCancelWithoutLeakingActiveState():
        Unit =
        withLocale(Locale.ENGLISH) {
            runSleepTimerUiTest { controller ->
                mountSleepTimer(controller)
                onNodeWithTag(NowPlayingTimerButtonTestTag)
                    .performScrollTo()
                    .performClick()
                waitForIdle()

                onNodeWithTag(NowPlayingSleepTimerActiveSummaryTestTag)
                    .assertDoesNotExist()
                onNodeWithTag(NowPlayingSleepTimerCancelTestTag)
                    .assertDoesNotExist()
                onNode(
                        hasContentDescription("10-second fade") and
                            SemanticsMatcher.expectValue(
                                SemanticsProperties.ToggleableState,
                                ToggleableState.Off,
                            ),
                    )
                    .performClick()
                onNode(
                        hasContentDescription("10-second fade") and
                            SemanticsMatcher.expectValue(
                                SemanticsProperties.ToggleableState,
                                ToggleableState.On,
                            ),
                    )
                    .assertIsDisplayed()
                onNodeWithTag(NowPlayingSleepTimer15MinutesTestTag)
                    .performScrollTo()
                    .performClick()
                waitUntil(timeoutMillis = 5_000) {
                    controller.sleepTimerState.value.mode ==
                        SleepTimerMode.Timed
                }
                waitForIdle()

                assertEquals(
                    SleepTimerMode.Timed,
                    controller.sleepTimerState.value.mode,
                )
                assertEquals(true, controller.sleepTimerState.value.fadeEnabled)
                assertEquals(
                    true,
                    controller.sleepTimerState.value.remainingMillis?.let {
                        it in 1L..900_000L
                    } == true,
                )
                onNode(
                        hasContentDescription(
                            "Stops in 15 minutes; 10-second fade on",
                        ),
                    )
                    .assertIsDisplayed()
                onNode(
                        hasContentDescription("10-second fade") and
                            SemanticsMatcher.expectValue(
                                SemanticsProperties.ToggleableState,
                                ToggleableState.On,
                            ),
                    )
                    .assertHasClickAction()
                    .performClick()
                assertEquals(true, controller.sleepTimerState.value.fadeEnabled)
                onNode(
                        hasContentDescription(
                            "Stops in 15 minutes; 10-second fade on",
                        ),
                    )
                    .assertIsDisplayed()
                onNodeWithTag(NowPlayingSleepTimer3TracksTestTag)
                    .performScrollTo()
                    .performClick()
                waitUntil(timeoutMillis = 5_000) {
                    controller.sleepTimerState.value.remainingTracks == 3
                }
                assertEquals(
                    false, controller.sleepTimerState.value.fadeEnabled)
                onNodeWithTag(NowPlayingSleepTimerCancelTestTag).performClick()
                waitUntil(timeoutMillis = 5_000) {
                    controller.sleepTimerState.value == SleepTimerState()
                }
                waitForIdle()

                assertEquals(
                    SleepTimerState(), controller.sleepTimerState.value)
                onNodeWithTag(NowPlayingSleepTimerActiveSummaryTestTag)
                    .assertDoesNotExist()
                onNodeWithTag(NowPlayingSleepTimerCancelTestTag)
                    .assertDoesNotExist()
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun everyTimerChoiceIsReachableInCompactAndShortSplitLayouts():
        Unit =
        withLocale(Locale.ENGLISH) {
            listOf(
                    TimerViewport(
                        width = 320.dp,
                        height = 400.dp,
                        panelTag = NowPlayingTimerPanelTestTag,
                    ),
                    TimerViewport(
                        width = 800.dp,
                        height = 600.dp,
                        panelTag = NowPlayingTimerPanelTestTag,
                    ),
                )
                .forEach { viewport ->
                    runSleepTimerUiTest { controller ->
                        mountSleepTimer(
                            controller = controller,
                            width = viewport.width,
                            height = viewport.height,
                            fontScale = 2f,
                        )
                        onNodeWithTag(NowPlayingTimerButtonTestTag)
                            .performScrollTo()
                            .performClick()
                        waitForIdle()
                        onNodeWithTag(viewport.panelTag).assertIsDisplayed()
                        for (tag in listOf(NowPlayingSleepTimerFadeTestTag, NowPlayingSleepTimer15MinutesTestTag)) {
                            onNodeWithTag(tag).performScrollTo().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                        }

                        listOf(
                                NowPlayingSleepTimer15MinutesTestTag to
                                    15 * 60_000L,
                                NowPlayingSleepTimer30MinutesTestTag to
                                    30 * 60_000L,
                                NowPlayingSleepTimer45MinutesTestTag to
                                    45 * 60_000L,
                                NowPlayingSleepTimer60MinutesTestTag to
                                    60 * 60_000L,
                            )
                            .forEach { (tag, expectedMillis) ->
                                onNodeWithTag(tag)
                                    .performScrollTo()
                                    .assertHasClickAction()
                                    .performClick()
                                waitUntil(timeoutMillis = 5_000) {
                                    controller.sleepTimerState.value
                                        .remainingMillis
                                        ?.let {
                                            it in
                                                (expectedMillis -
                                                    5_000L)..expectedMillis
                                        } == true
                                }
                                assertEquals(
                                    SleepTimerMode.Timed,
                                    controller.sleepTimerState.value.mode,
                                )
                                assertEquals(
                                    true,
                                    controller.sleepTimerState.value
                                        .remainingMillis
                                        ?.let {
                                            it in
                                                (expectedMillis -
                                                    5_000L)..expectedMillis
                                        } == true,
                                )
                                onNodeWithTag(NowPlayingSleepTimerCancelTestTag)
                                    .performScrollTo()
                                    .performClick()
                                waitUntil(timeoutMillis = 5_000) {
                                    controller.sleepTimerState.value ==
                                        SleepTimerState()
                                }
                            }

                        listOf(
                                NowPlayingSleepTimerCurrentTrackTestTag to 1,
                                NowPlayingSleepTimer3TracksTestTag to 3,
                                NowPlayingSleepTimer5TracksTestTag to 5,
                            )
                            .forEach { (tag, expectedTracks) ->
                                onNodeWithTag(tag)
                                    .performScrollTo()
                                    .assertHasClickAction()
                                    .performClick()
                                waitUntil(timeoutMillis = 5_000) {
                                    controller.sleepTimerState.value
                                        .remainingTracks == expectedTracks
                                }
                                assertEquals(
                                    SleepTimerMode.TrackCount,
                                    controller.sleepTimerState.value.mode,
                                )
                                assertEquals(
                                    expectedTracks,
                                    controller.sleepTimerState.value
                                        .remainingTracks,
                                )
                                onNodeWithTag(NowPlayingSleepTimerCancelTestTag)
                                    .performScrollTo()
                                    .performClick()
                                waitUntil(timeoutMillis = 5_000) {
                                    controller.sleepTimerState.value ==
                                        SleepTimerState()
                                }
                            }
                    }
                }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun activeTimerSummaryLocalizesModeRemainingAmountAndFadeSetting():
        Unit {
        withLocale(Locale.ENGLISH) {
            runSleepTimerUiTest { controller ->
                mountSleepTimer(
                    controller = controller,
                    timerState =
                        SleepTimerState(
                            mode = SleepTimerMode.Timed,
                            remainingMillis = 61_000L,
                            fadeEnabled = true,
                        ),
                )
                onNodeWithTag(NowPlayingTimerButtonTestTag)
                    .performScrollTo()
                    .performClick()
                waitForIdle()

                onNode(
                        hasContentDescription(
                            "Stops in 2 minutes; 10-second fade on",
                        ),
                    )
                    .assertIsDisplayed()
            }
        }
        withLocale(Locale.SIMPLIFIED_CHINESE) {
            runSleepTimerUiTest { controller ->
                mountSleepTimer(
                    controller = controller,
                    timerState =
                        SleepTimerState(
                            mode = SleepTimerMode.TrackCount,
                            remainingTracks = 3,
                            fadeEnabled = false,
                        ),
                )
                onNodeWithTag(NowPlayingTimerButtonTestTag)
                    .performScrollTo()
                    .performClick()
                waitForIdle()

                onNode(hasContentDescription("将在剩余 3 首歌曲后停止；10 秒淡出：关闭"))
                    .assertIsDisplayed()
                listOf(
                        "15 分钟",
                        "30 分钟",
                        "45 分钟",
                        "60 分钟",
                        "当前歌曲",
                        "3 首歌曲",
                        "5 首歌曲",
                        "取消定时器",
                    )
                    .forEach { label ->
                        onNode(hasContentDescription(label))
                            .assertHasClickAction()
                    }
                onNode(hasContentDescription("10 秒淡出")).assertHasClickAction()
            }
        }
    }
}

@OptIn(ExperimentalTestApi::class)
private fun runSleepTimerUiTest(
    block: ComposeUiTest.(PlaybackController) -> Unit,
): Unit = runComposeUiTest {
    val controller = sleepTimerController()
    try {
        block(controller)
    } finally {
        controller.release()
    }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.mountSleepTimer(
    controller: PlaybackController,
    width: Dp = 390.dp,
    height: Dp = 844.dp,
    timerState: SleepTimerState? = null,
    fontScale: Float = 1f,
): Unit {
    val panel = mutableStateOf(NowPlayingPanel.Controls)
    setContent {
        val playbackState by controller.state.collectAsState()
        val controllerTimerState by controller.sleepTimerState.collectAsState()
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, fontScale),
        ) {
        Box(Modifier.size(width, height)) {
            NowPlayingContent(
                track = sleepTimerTrack(),
                playbackState = playbackState,
                playbackController = controller,
                labels = sleepTimerLabels,
                artworkLoader = { null },
                onBack = {},
                sleepTimerState = timerState ?: controllerTimerState,
                onArmSleepTimer = controller::armSleepTimer,
                onArmSleepTimerAfterCompletions =
                    controller::armSleepTimerAfterCompletions,
                onCancelSleepTimer = controller::cancelSleepTimer,
                activePanel = panel.value,
                onPanelChange = { panel.value = it },
                queueContent = { TestQueueContent {} },
            )
        }
        }
    }
    waitForIdle()
    waitUntil(timeoutMillis = 5_000) {
        controller.state.value.currentTrack?.id == "sleep-timer-track" &&
            controller.state.value.status == PlaybackStatus.Paused
    }
}

private fun sleepTimerController(): PlaybackController =
    PlaybackController(FakePlaybackEngine()).also { controller ->
        val track = sleepTimerTrack()
        controller.setQueue(
            listOf(
                PlayableTrack(
                    id = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    durationMillis = track.durationSeconds * 1_000L,
                    source = track.source,
                ),
            ),
            selectedTrackId = track.id,
        )
    }

private data class TimerViewport(
    val width: Dp,
    val height: Dp,
    val panelTag: String,
)

private fun sleepTimerTrack(): Track =
    Track(
        id = "sleep-timer-track",
        title = "Sleep timer track",
        artist = "Artist",
        album = "Album",
        durationSeconds = 180,
        accent = TrackAccent(0xFF123456, 0xFF654321),
        source = AudioSource.FilePath("sleep-timer.mp3"),
    )

private val sleepTimerLabels =
    NowPlayingScreenLabels(
        play = "Play",
        pause = "Pause",
        albumArtwork = "Album art",
        currentTrackArtistAlbum = "Artist - Album",
    )

private fun withLocale(locale: Locale, block: () -> Unit): Unit {
    val previousLocale = Locale.getDefault()
    try {
        Locale.setDefault(locale)
        block()
    } finally {
        Locale.setDefault(previousLocale)
    }
}
