package com.eterocell.rhythhaus.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.GaplessPlaybackMode
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.preferences.AutomaticResumePolicy
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausThemeColorSource
import com.eterocell.rhythhaus.theme.LocalHausColors
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import com.eterocell.rhythhaus.theme.hausPalette
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.jetbrains.compose.resources.stringResource
import rhythhaus.core.ui.generated.resources.Res as CoreUiRes
import rhythhaus.core.ui.generated.resources.back
import rhythhaus.feature.settings.generated.resources.Res as SettingsRes
import rhythhaus.feature.settings.generated.resources.about
import rhythhaus.feature.settings.generated.resources.appearance_palette_moss
import rhythhaus.feature.settings.generated.resources.appearance_save_error
import rhythhaus.feature.settings.generated.resources.appearance_source_fallback
import rhythhaus.feature.settings.generated.resources.appearance_source_monet
import rhythhaus.feature.settings.generated.resources.notification_permission_body
import rhythhaus.feature.settings.generated.resources.notification_permission_request
import rhythhaus.feature.settings.generated.resources.notification_permission_settings
import rhythhaus.feature.settings.generated.resources.notification_permission_title
import rhythhaus.feature.settings.generated.resources.review_onboarding
import rhythhaus.feature.settings.generated.resources.source_access_available
import rhythhaus.feature.settings.generated.resources.source_access_lost
import rhythhaus.feature.settings.generated.resources.source_last_scanned
import rhythhaus.feature.settings.generated.resources.source_never_scanned
import rhythhaus.feature.settings.generated.resources.source_status_format
import rhythhaus.feature.settings.generated.resources.unnamed_folder

private val lightHausPalette = hausPalette(HausPaletteId.Moss, isDark = false)
private val darkHausPalette = hausPalette(HausPaletteId.Moss, isDark = true)

public class SettingsScreenSemanticsJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun wideSettingsKeepsGroupsCenteredAndConstrained(): Unit = runComposeUiTest {
        setContent { Box(Modifier.size(980.dp, 700.dp)) { content() } }
        val list = onNodeWithTag(SettingsListTestTag).fetchSemanticsNode()
        val bounds = list.boundsInRoot
        with(list.layoutInfo.density) {
            assertTrue(bounds.width <= SettingsContentMaxWidth.toPx() + 1f)
            assertEquals(490.dp.toPx(), bounds.center.x, 1f)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun settingsExposesFiveOrderedGroupsAndDistinctPlaybackPreferences():
        Unit = runComposeUiTest {
        val listState = LazyListState()
        val sectionTags =
            listOf(
                "settings-section-appearance",
                "settings-section-playback",
                "settings-section-sources",
                "settings-section-maintenance",
                "settings-section-information",
            )
        val sectionIndexes = mutableListOf<Int>()
        val replayGainRequests = mutableListOf<ReplayGainMode>()
        val crossfadeRequests = mutableListOf<CrossfadeDuration>()
        val gaplessRequests = mutableListOf<GaplessPlaybackMode>()
        val resumeRequests = mutableListOf<AutomaticResumePolicy>()
        setContent {
            Box(Modifier.size(600.dp, 1_200.dp)) {
                content(
                    listState = listState,
                    outputStatus = null,
                    onReplayGain = { replayGainRequests += it },
                    onCrossfade = { crossfadeRequests += it },
                    onGapless = { gaplessRequests += it },
                    onAutomaticResume = { resumeRequests += it },
                )
            }
        }

        sectionTags.forEach { tag ->
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(tag))
            onNodeWithTag(tag)
                .assertExists()
                .assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.Heading,
                        Unit,
                    ),
                )
            runOnIdle {
                sectionIndexes +=
                    listState.layoutInfo.visibleItemsInfo
                        .single { it.key == tag }
                        .index
            }
        }
        assertEquals(sectionIndexes.sorted(), sectionIndexes)

        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsAboutTestTag))
        onNodeWithTag("settings-about-app-icon", useUnmergedTree = true)
            .assertIsDisplayed()

        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag("settings-output-status"))
        onNodeWithTag("settings-output-status")
            .assert(hasText("Active output unavailable"))
            .assertHasNoClickAction()
        onAllNodesWithText("Repeat").assertCountEquals(0)
        onAllNodesWithText("Shuffle").assertCountEquals(0)

        listOf(
                SettingsReplayGainPrefix + "track",
                SettingsCrossfadePrefix + "5",
                SettingsGaplessPrefix + "on",
                "settings-auto-resume-Never",
            )
            .forEach { tag ->
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(hasTestTag(tag))
                onNodeWithTag(tag).performClick()
            }
        assertEquals(listOf(ReplayGainMode.Track), replayGainRequests)
        assertEquals(listOf(CrossfadeDuration.Seconds5), crossfadeRequests)
        assertEquals(listOf(GaplessPlaybackMode.On), gaplessRequests)
        assertEquals(listOf(AutomaticResumePolicy.Never), resumeRequests)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun hiddenRouteHeaderStartsListContentAtDocumentedPagePadding():
        Unit = runComposeUiTest {
        val listState = LazyListState()
        val topContentPadding = 24.dp
        var backLabel = ""
        setContent {
            backLabel = stringResource(CoreUiRes.string.back)
            Box(Modifier.size(600.dp, 1_200.dp)) {
                content(
                    listState = listState,
                    showRouteHeader = false,
                    topContentPadding = topContentPadding,
                )
            }
        }
        val heading =
            onNodeWithTag(SettingsSectionAppearanceTag).fetchSemanticsNode()
        // The heading carries its own `HausSpacing.lg` top padding, so the
        // rendered top is the page padding plus that inset. A retained empty
        // header item would add `itemSpacing` on top of it.
        val expectedTop =
            with(heading.layoutInfo.density) {
                (topContentPadding +
                        CompactSettingsLayoutPolicy.verticalPagePadding +
                        HausSpacing.lg)
                    .toPx()
            }
        assertEquals(
            expectedTop,
            heading.boundsInRoot.top,
            absoluteTolerance = 1f,
            message =
                "the first settings content must begin at the documented " +
                    "page padding without an empty header list item",
        )
        runOnIdle {
            assertEquals(
                SettingsSectionAppearanceTag,
                listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key,
            )
        }
        onAllNodes(
                hasClickAction() and
                    hasAnyDescendant(hasContentDescription(backLabel)),
                useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun settingsGroupHeadingsUseEnglishAndChineseLabels(): Unit {
        verifySettingsGroupLabels(
            Locale.ENGLISH,
            listOf(
                "Appearance",
                "Playback",
                "Music sources",
                "Backup and maintenance",
                "Application information",
            ),
        )
        verifySettingsGroupLabels(
            Locale.SIMPLIFIED_CHINESE,
            listOf("外观", "播放", "音乐来源", "备份与维护", "应用信息"),
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun gaplessChoicesExposeAcceptedStateAndAreInertDuringConfirmation():
        Unit = runComposeUiTest {
        val selected = mutableListOf<GaplessPlaybackMode>()
        var clearVisible by mutableStateOf(false)
        setContent {
            Box(Modifier.size(600.dp, 1_200.dp)) {
                content(
                    gaplessMode = GaplessPlaybackMode.Off,
                    clearSlot =
                        if (clearVisible) ({ slot("confirmation") }) else null,
                    onGapless = { selected += it })
            }
        }
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsGaplessPrefix + "on"))
        onNodeWithTag(SettingsGaplessPrefix + "off").assertIsSelected()
        onNodeWithTag(SettingsGaplessPrefix + "on").assertIsNotSelected()
        runOnIdle { clearVisible = true }
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsGaplessPrefix + "on"))
        onNodeWithTag(SettingsGaplessPrefix + "on")
            .assertIsNotEnabled()
            .assertNoClickOrFocusSemantics()
        runOnIdle { clearVisible = false }
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsGaplessPrefix + "on"))
        onNodeWithTag(SettingsGaplessPrefix + "on").performClick()
        assertEquals(listOf(GaplessPlaybackMode.On), selected)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun crossfadeChoicesAreInertDuringEitherConfirmation(): Unit =
        runComposeUiTest {
            var clearVisible by mutableStateOf(false)
            val requests = mutableListOf<CrossfadeDuration>()
            setContent {
                Box(Modifier.size(600.dp, 1_200.dp)) {
                    content(
                        sources = listOf(item()),
                        clearSlot =
                            if (clearVisible) ({ slot("clear-confirmation") })
                            else null,
                        onCrossfade = { requests += it })
                }
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsCrossfadePrefix + "5"))
            runOnIdle { clearVisible = true }
            onNodeWithTag(SettingsCrossfadePrefix + "5")
                .assertIsNotEnabled()
                .assertNoClickOrFocusSemantics()
            onNodeWithTag(SettingsCrossfadePrefix + "5", useUnmergedTree = true)
                .performTouchInput { click(center) }
            runOnIdle { clearVisible = false }
            onNodeWithTag(SettingsCrossfadePrefix + "5").assertHasClickAction()
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsRemovePrefix + "one"))
            onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsCrossfadePrefix + "5"))
            onNodeWithTag(SettingsCrossfadePrefix + "5")
                .assertIsNotEnabled()
                .assertNoClickOrFocusSemantics()
            assertEquals(emptyList(), requests)
            onNodeWithTag(SettingsRemoveDismissTestTag, useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsCrossfadePrefix + "5").assertHasClickAction()
        }

    @Test
    public fun englishCrossfadeChoicesUseAcceptedSelectionAndRecoverableErrors():
        Unit =
        verifyCrossfadeSemantics(
            Locale.ENGLISH,
            "Crossfade",
            listOf("Off", "3 seconds", "5 seconds", "8 seconds"),
            "Overlaps eligible queue tracks by up to the selected duration. Short tracks use a shorter fade. Disabled with a sleep timer, Repeat One, Stop After Current, or unknown duration.",
            "Could not save crossfade. Your previous duration is still selected. Choose a duration again to retry.")

    @Test
    public fun chineseCrossfadeChoicesUseAcceptedSelectionAndRecoverableErrors():
        Unit =
        verifyCrossfadeSemantics(
            Locale.SIMPLIFIED_CHINESE,
            "交叉淡入淡出",
            listOf("关闭", "3 秒", "5 秒", "8 秒"),
            "符合条件的队列曲目按所选时长上限重叠播放。短曲目会缩短淡入淡出时长。启用睡眠定时器、单曲循环、播放当前曲目后停止或时长未知时不生效。",
            "无法保存交叉淡入淡出设置。仍使用上次选择的时长，请重新选择时长以重试。")

    @OptIn(ExperimentalTestApi::class)
    private fun verifyCrossfadeSemantics(
        locale: Locale,
        title: String,
        optionLabels: List<String>,
        explanation: String,
        failureMessage: String,
    ) {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(locale)
            runComposeUiTest {
                var accepted by mutableStateOf(CrossfadeDuration.Off)
                var busy by mutableStateOf(false)
                var saveFailed by mutableStateOf(false)
                val requests = mutableListOf<CrossfadeDuration>()
                setContent {
                    Box(Modifier.size(600.dp, 1_200.dp)) {
                        content(
                            mutations = false,
                            crossfadeDuration = accepted,
                            crossfadeBusy = busy,
                            crossfadeError = saveFailed,
                            onCrossfade = { requests += it })
                    }
                }
                onNodeWithText(title, useUnmergedTree = true).assertExists()
                val tags = listOf("off", "3", "5", "8")
                tags.forEachIndexed { index, suffix ->
                    val tag = SettingsCrossfadePrefix + suffix
                    onNodeWithTag(SettingsListTestTag)
                        .performScrollToNode(hasTestTag(tag))
                    onNodeWithTag(tag)
                        .assertIsEnabled()
                        .assertHasClickAction()
                        .assert(
                            SemanticsMatcher.expectValue(
                                SemanticsProperties.Role, Role.RadioButton))
                        .assert(hasText(optionLabels[index]))
                }
                onNodeWithTag(SettingsCrossfadePrefix + "off")
                    .assertIsSelected()
                onNodeWithTag(SettingsCrossfadePrefix + "5").performClick()
                assertEquals(listOf(CrossfadeDuration.Seconds5), requests)
                onNodeWithTag(SettingsCrossfadePrefix + "off")
                    .assertIsSelected()
                onNodeWithTag(SettingsCrossfadePrefix + "5")
                    .assertIsNotSelected()
                runOnIdle { accepted = CrossfadeDuration.Seconds5 }
                onNodeWithTag(SettingsCrossfadePrefix + "5").assertIsSelected()

                runOnIdle { busy = true }
                tags.forEach { suffix ->
                    val tag = SettingsCrossfadePrefix + suffix
                    onNodeWithTag(SettingsListTestTag)
                        .performScrollToNode(hasTestTag(tag))
                    onNodeWithTag(tag)
                        .assertIsNotEnabled()
                        .assertNoClickOrFocusSemantics()
                    onNodeWithTag(tag, useUnmergedTree = true)
                        .assertHasNoClickAction()
                        .performTouchInput { click(center) }
                }
                assertEquals(listOf(CrossfadeDuration.Seconds5), requests)
                onNodeWithTag(SettingsCrossfadeSavingTestTag)
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.LiveRegion,
                            LiveRegionMode.Polite))
                runOnIdle {
                    busy = false
                    saveFailed = true
                }
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(
                        hasTestTag(SettingsCrossfadeErrorTestTag))
                onNodeWithText(failureMessage, useUnmergedTree = true)
                    .assertExists()
                onNodeWithTag(SettingsCrossfadeErrorTestTag)
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.LiveRegion,
                            LiveRegionMode.Polite))
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.Error, failureMessage))
                onNodeWithTag(SettingsCrossfadePrefix + "5").assertIsSelected()
                onNodeWithTag(SettingsCrossfadePrefix + "8").performClick()
                assertEquals(
                    listOf(
                        CrossfadeDuration.Seconds5, CrossfadeDuration.Seconds8),
                    requests)
                runOnIdle {
                    accepted = CrossfadeDuration.Seconds8
                    saveFailed = false
                }
                onNodeWithTag(SettingsCrossfadePrefix + "8").assertIsSelected()
                onNodeWithTag(SettingsCrossfadeErrorTestTag)
                    .assertDoesNotExist()
                onNodeWithTag(SettingsCrossfadeSavingTestTag)
                    .assertDoesNotExist()
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(
                        hasTestTag(SettingsCrossfadeExplanationTestTag))
                onNodeWithText(explanation, useUnmergedTree = true)
                    .assertExists()
            }
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun replayGainChoicesAreInertDuringEitherConfirmation(): Unit =
        runComposeUiTest {
            var clearVisible by mutableStateOf(false)
            val requests = mutableListOf<ReplayGainMode>()
            setContent {
                Box(Modifier.size(600.dp, 1_200.dp)) {
                    content(
                        sources = listOf(item()),
                        clearSlot =
                            if (clearVisible) ({ slot("clear-confirmation") })
                            else null,
                        onReplayGain = { requests += it })
                }
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(
                    hasTestTag(SettingsReplayGainPrefix + "track"))
            runOnIdle { clearVisible = true }
            onNodeWithTag(SettingsReplayGainPrefix + "track")
                .assertNoClickOrFocusSemantics()
            runOnIdle { clearVisible = false }
            onNodeWithTag(SettingsReplayGainPrefix + "track")
                .assertHasClickAction()
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsRemovePrefix + "one"))
            onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(
                    hasTestTag(SettingsReplayGainPrefix + "track"))
            onNodeWithTag(SettingsReplayGainPrefix + "track")
                .assertNoClickOrFocusSemantics()
            assertEquals(emptyList(), requests)
            onNodeWithTag(SettingsRemoveDismissTestTag, useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsReplayGainPrefix + "track")
                .assertHasClickAction()
        }

    @Test
    public fun englishReplayGainChoicesUseAcceptedSelectionAndRecoverableErrors():
        Unit =
        verifyReplayGainSemantics(
            Locale.ENGLISH,
            "ReplayGain normalization",
            listOf("Off", "Track", "Album"),
            "Uses existing ReplayGain tags to reduce volume only. Untagged tracks are unchanged, and positive gain is never amplified.",
            "Could not save normalization. Your previous mode is still selected. Choose a mode again to retry.")

    @Test
    public fun chineseReplayGainChoicesUseAcceptedSelectionAndRecoverableErrors():
        Unit =
        verifyReplayGainSemantics(
            Locale.SIMPLIFIED_CHINESE,
            "ReplayGain 音量均衡",
            listOf("关闭", "单曲", "专辑"),
            "仅根据已有 ReplayGain 标签降低音量。没有标签的曲目保持原音量，正增益不会被放大。",
            "无法保存音量均衡设置。仍使用上次选择的模式，请重新选择模式以重试。")

    @OptIn(ExperimentalTestApi::class)
    private fun verifyReplayGainSemantics(
        locale: Locale,
        title: String,
        optionLabels: List<String>,
        explanation: String,
        failureMessage: String
    ) {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(locale)
            runComposeUiTest {
                var accepted by mutableStateOf(ReplayGainMode.Off)
                var busy by mutableStateOf(false)
                var saveFailed by mutableStateOf(false)
                val requests = mutableListOf<ReplayGainMode>()
                setContent {
                    Box(Modifier.size(600.dp, 900.dp)) {
                        content(
                            mutations = false,
                            replayGainMode = accepted,
                            replayGainBusy = busy,
                            replayGainError = saveFailed,
                            onReplayGain = { requests += it })
                    }
                }
                onNodeWithText(title, useUnmergedTree = true).assertExists()
                val modes =
                    listOf(
                        ReplayGainMode.Off,
                        ReplayGainMode.Track,
                        ReplayGainMode.Album)
                modes.forEachIndexed { index, mode ->
                    val tag = SettingsReplayGainPrefix + mode.name.lowercase()
                    onNodeWithTag(SettingsListTestTag)
                        .performScrollToNode(hasTestTag(tag))
                    onNodeWithTag(tag)
                        .assertIsEnabled()
                        .assertHasClickAction()
                        .assert(
                            SemanticsMatcher("radio-button role") { node ->
                                node.config.getOrNull(
                                    SemanticsProperties.Role) ==
                                    Role.RadioButton
                            })
                        .assert(hasText(optionLabels[index]))
                }
                onNodeWithTag(SettingsReplayGainPrefix + "off")
                    .assertIsSelected()
                onNodeWithTag(SettingsReplayGainPrefix + "track").performClick()
                assertEquals(listOf(ReplayGainMode.Track), requests)
                onNodeWithTag(SettingsReplayGainPrefix + "off")
                    .assertIsSelected()
                onNodeWithTag(SettingsReplayGainPrefix + "track")
                    .assertIsNotSelected()
                runOnIdle { accepted = ReplayGainMode.Track }
                onNodeWithTag(SettingsReplayGainPrefix + "track")
                    .assertIsSelected()

                runOnIdle { busy = true }
                modes.forEach { mode ->
                    val tag = SettingsReplayGainPrefix + mode.name.lowercase()
                    onNodeWithTag(tag)
                        .assertIsNotEnabled()
                        .assertHasNoClickAction()
                    onNodeWithTag(tag, useUnmergedTree = true)
                        .assertHasNoClickAction()
                        .performTouchInput { click(center) }
                }
                assertEquals(listOf(ReplayGainMode.Track), requests)
                onNodeWithTag(SettingsReplayGainSavingTestTag)
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.LiveRegion,
                            LiveRegionMode.Polite))

                runOnIdle {
                    busy = false
                    saveFailed = true
                }
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(
                        hasTestTag(SettingsReplayGainErrorTestTag))
                onNodeWithText(failureMessage, useUnmergedTree = true)
                    .assertExists()
                onNodeWithTag(SettingsReplayGainErrorTestTag)
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.LiveRegion,
                            LiveRegionMode.Polite))
                onNodeWithTag(SettingsReplayGainPrefix + "track")
                    .assertIsSelected()
                onNodeWithTag(SettingsReplayGainPrefix + "album")
                    .assertIsEnabled()
                    .performClick()
                assertEquals(
                    listOf(ReplayGainMode.Track, ReplayGainMode.Album),
                    requests)
                runOnIdle {
                    accepted = ReplayGainMode.Album
                    saveFailed = false
                }
                onNodeWithTag(SettingsReplayGainPrefix + "album")
                    .assertIsSelected()
                onNodeWithTag(SettingsReplayGainErrorTestTag)
                    .assertDoesNotExist()
                onNodeWithTag(SettingsReplayGainSavingTestTag)
                    .assertDoesNotExist()
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(
                        hasTestTag(SettingsReplayGainExplanationTestTag))
                onNodeWithText(explanation, useUnmergedTree = true)
                    .assertExists()
            }
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun deviceAudioActionsRespectPermissionAndMutationGate(): Unit =
        runComposeUiTest {
            var variant by
                mutableStateOf<MediaStoreAudioRecovery?>(
                    MediaStoreAudioRecovery.Requestable)
            var enabled by mutableStateOf(true)
            val actions = mutableListOf<String>()
            setContent {
                Box(Modifier.size(600.dp, 400.dp)) {
                    content(
                        mediaStoreAudioRecovery = variant,
                        mutations = enabled,
                        onRequestAudio = { actions += "request" },
                        onOpenAudioSettings = { actions += "settings" },
                        onAddAudio = { actions += "add" },
                    )
                }
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag("settings-device-audio-action"))
            onNodeWithTag("settings-device-audio-action")
                .assertIsEnabled()
                .performClick()
            assertEquals(listOf("request"), actions)
            runOnIdle { variant = MediaStoreAudioRecovery.SettingsRequired }
            onNodeWithTag("settings-device-audio-action").performClick()
            runOnIdle { variant = MediaStoreAudioRecovery.Add }
            onNodeWithTag("settings-device-audio-action").performClick()
            assertEquals(listOf("request", "settings", "add"), actions)
            runOnIdle { enabled = false }
            onNodeWithTag("settings-device-audio-action").assertIsNotEnabled()
            runOnIdle { variant = null }
            onAllNodesWithTag("settings-device-audio-action")
                .assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun reviewOnboardingRowIsAccessibleAndDispatchesExactlyOnce(): Unit =
        runComposeUiTest {
            var dispatches = 0
            lateinit var label: String
            setContent {
                label = stringResource(SettingsRes.string.review_onboarding)
                content(onReviewOnboarding = { dispatches++ })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(
                    hasTestTag(SettingsReviewOnboardingTestTag))
            onNodeWithTag(
                    SettingsReviewOnboardingTestTag, useUnmergedTree = true)
                .assertHasClickAction()
                .assert(hasContentDescription(label))
                .assert(
                    SemanticsMatcher("button role") { node ->
                        node.config.getOrNull(SemanticsProperties.Role) ==
                            Role.Button
                    })
                .performClick()
            assertEquals(1, dispatches)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun reviewOnboardingRowIsReachableInCompactHeight(): Unit =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(400.dp, 600.dp)) {
                    content(
                        playlistSlot = {
                            BasicText("large-content", Modifier.height(1600.dp))
                        },
                        onReviewOnboarding = {})
                }
            }
            onNodeWithTag(SettingsListTestTag, useUnmergedTree = true)
                .performScrollToNode(
                    hasTestTag(SettingsReviewOnboardingTestTag))
            onNodeWithTag(
                    SettingsReviewOnboardingTestTag, useUnmergedTree = true)
                .assertExists()
                .assertHasClickAction()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun settingsRootConsumesCoveredPointerWithoutClickOrFocusSemantics():
        Unit = runComposeUiTest {
        var behind = 0
        var visible = 0
        var terminalTop by mutableStateOf(Float.NaN)
        setContent {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().clickable { behind++ })
                content(
                    playlistSlot = {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(1600.dp)
                                .testTag("settings-terminal-probe")) {
                                BasicText(
                                    "terminal-probe",
                                    Modifier.align(Alignment.BottomStart)
                                        .onGloballyPositioned {
                                            terminalTop = it.positionInRoot().y
                                        })
                            }
                    },
                    onAdd = { visible++ })
            }
        }
        onNodeWithTag(SettingsRootTestTag, useUnmergedTree = true)
            .assertNoClickOrFocusSemantics()
        onNodeWithTag(SettingsPointerShieldTestTag, useUnmergedTree = true)
            .assertNoClickOrFocusSemantics()
        onNodeWithTag(SettingsPointerShieldTestTag, useUnmergedTree = true)
            .performTouchInput { click(Offset(2f, 2f)) }
        assertEquals(0, behind)
        onNodeWithTag(SettingsListTestTag, useUnmergedTree = true)
            .performScrollToNode(hasTestTag("settings-terminal-probe"))
        waitForIdle()
        val terminalBefore = terminalTop
        onNodeWithTag(SettingsListTestTag, useUnmergedTree = true)
            .performTouchInput { swipe(center, Offset(center.x, 12f)) }
        waitForIdle()
        val terminalAfter = terminalTop
        assertTrue(
            terminalAfter < terminalBefore,
            "terminal stayed at $terminalAfter, not above $terminalBefore")
        repeat(5) {
            onNodeWithTag(SettingsListTestTag, useUnmergedTree = true)
                .performTouchInput { swipe(center, Offset(center.x, 12f)) }
        }
        waitForIdle()
        // Scroll by node so the picker is reachable regardless of how tall
        // the sections above it are.
        onNodeWithTag(SettingsListTestTag, useUnmergedTree = true)
            .performScrollToNode(hasTestTag(SettingsPickerTestTag))
        waitForIdle()
        onNodeWithTag(SettingsPickerTestTag, useUnmergedTree = true)
            .performTouchInput { click(center) }
        assertEquals(1, visible)
        assertEquals(0, behind)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun pickerIsHiddenUnavailableAndEnabledFromExplicitInputs(): Unit =
        runComposeUiTest {
            var adds = 0
            setContent {
                content(sourcePickerActionVisible = false, onAdd = { adds++ })
            }
            onNodeWithTag(SettingsPickerTestTag).assertDoesNotExist()
            setContent {
                content(sourcePickerAvailable = false, onAdd = { adds++ })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsPickerTestTag))
            onNodeWithTag(SettingsPickerTestTag)
                .assertIsNotEnabled()
                .assertHasNoClickAction()
            onNodeWithTag(SettingsPickerTestTag, useUnmergedTree = true)
                .assertHasNoClickAction()
                .assert(hasContentDescription(labels().folderPickerUnavailable))
            setContent { content(onAdd = { adds++ }) }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsPickerTestTag))
            onNodeWithTag(SettingsPickerTestTag).performClick()
            assertEquals(1, adds)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun clearIsHiddenRequestsAndRendersNullableSlot(): Unit =
        runComposeUiTest {
            var requests = 0
            setContent { content(hasTracks = false, onClear = { requests++ }) }
            onNodeWithTag(SettingsClearTestTag).assertDoesNotExist()
            setContent {
                content(
                    onClear = { requests++ },
                    clearSlot = { BasicText("clear-slot") })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsClearTestTag))
            onNodeWithTag(SettingsClearTestTag).performClick()
            onNodeWithText("clear-slot").assertExists()
            assertEquals(1, requests)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun clearLibraryActionUsesDangerPanelInBothPalettes(): Unit =
        runComposeUiTest {
            for (palette in listOf(lightHausPalette, darkHausPalette)) {
                for (mutations in listOf(true, false)) {
                    setContent {
                        CompositionLocalProvider(
                            LocalHausColors provides palette) {
                                Box(Modifier.size(600.dp, 1_200.dp)) {
                                    content(mutations = mutations)
                                }
                            }
                    }
                    onNodeWithTag(SettingsListTestTag)
                        .performScrollToNode(hasTestTag(SettingsClearTestTag))
                    val actionNode =
                        if (mutations) onNodeWithText("Clear")
                        else onNodeWithTag(SettingsClearTestTag)
                    val pixels = actionNode.captureToImage().toPixelMap()
                    val colorCounts = mutableMapOf<Int, Int>()
                    for (y in 0 until pixels.height) {
                        for (x in 0 until pixels.width) {
                            val color = pixels[x, y].toArgb()
                            colorCounts[color] = (colorCounts[color] ?: 0) + 1
                        }
                    }
                    val dominantColor = colorCounts.maxBy { it.value }.key

                    if (mutations) {
                        assertEquals(
                            palette.errorContainer.toArgb(),
                            dominantColor,
                            "Clear-library action should use the danger panel",
                        )
                        assertTrue(
                            palette.error.toArgb() in colorCounts,
                            "Clear-library label should use the danger foreground",
                        )
                    } else {
                        actionNode.assertIsNotEnabled()
                        assertEquals(
                            palette.errorContainer.toArgb(),
                            dominantColor,
                            "Disabled clear-library action should retain the " +
                                "danger-panel tint",
                        )
                        assertTrue(
                            palette.error.toArgb() in colorCounts,
                            "Disabled clear-library label should retain the " +
                                "danger foreground",
                        )
                    }
                }
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun disabledMutationsDoNotDispatch(): Unit = runComposeUiTest {
        var calls = 0
        setContent {
            content(
                mutations = false,
                onAdd = { calls++ },
                onClear = { calls++ },
                sources = listOf(item()))
        }
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsPickerTestTag))
        onNodeWithTag(SettingsPickerTestTag)
            .assertIsNotEnabled()
            .assertHasNoClickAction()
        onNodeWithTag(SettingsPickerTestTag, useUnmergedTree = true)
            .assertHasNoClickAction()
            .assert(hasContentDescription(labels().addMusicFolder))
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsClearTestTag))
        onNodeWithTag(SettingsClearTestTag)
            .assertIsNotEnabled()
            .assertHasNoClickAction()
        onNodeWithTag(SettingsClearTestTag, useUnmergedTree = true)
            .assertHasNoClickAction()
            .assert(hasContentDescription(labels().clearLibrary))
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsRescanPrefix + "one"))
        onNodeWithTag(SettingsRescanPrefix + "one", useUnmergedTree = true)
            .assertIsNotEnabled()
            .assertHasNoClickAction()
        onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
            .assertIsNotEnabled()
            .assertHasNoClickAction()
        assertEquals(0, calls)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun sourceRowsDispatchRescanAndRemoveById(): Unit =
        runComposeUiTest {
            var rescan = ""
            var removed = ""
            setContent {
                content(
                    sources = listOf(item()),
                    onRescan = { rescan = it },
                    onRemove = { removed = it })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsRescanPrefix + "one"))
            onNodeWithTag(SettingsRescanPrefix + "one", useUnmergedTree = true)
                .performClick()
            assertEquals("one", rescan)
            onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsRemoveConfirmTestTag, useUnmergedTree = true)
                .assertExists()
                .performClick()
            assertEquals("one", removed)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun lostAccessSourceRowDispatchesRecoveryAndRemoveById(): Unit =
        runComposeUiTest {
            var recovered = ""
            var removed = ""
            setContent {
                content(
                    sources =
                        listOf(
                            SettingsSourceItem(
                                "one",
                                "One",
                                accessAvailable = false,
                                hasBeenScanned = false,
                                trackCount = 0,
                            )),
                    onRecover = { recovered = it },
                    onRemove = { removed = it })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsRecoverPrefix + "one"))
            onNodeWithTag(SettingsRecoverPrefix + "one", useUnmergedTree = true)
                .performClick()
            assertEquals("one", recovered)
            onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsRemoveConfirmTestTag, useUnmergedTree = true)
                .assertExists()
                .performClick()
            assertEquals("one", removed)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun sourceRowsRenderLocalizedPresentationWithoutSourceIds(): Unit =
        runComposeUiTest {
            var availableNever = ""
            var lostScanned = ""
            var unnamedScanned = ""
            var unnamedFolder = ""
            setContent {
                val available =
                    stringResource(SettingsRes.string.source_access_available)
                val lost = stringResource(SettingsRes.string.source_access_lost)
                val neverScanned =
                    stringResource(SettingsRes.string.source_never_scanned)
                val scanned =
                    stringResource(SettingsRes.string.source_last_scanned)
                unnamedFolder =
                    stringResource(SettingsRes.string.unnamed_folder)
                availableNever =
                    stringResource(
                        SettingsRes.string.source_status_format,
                        available,
                        neverScanned)
                lostScanned =
                    stringResource(
                        SettingsRes.string.source_status_format, lost, scanned)
                unnamedScanned =
                    stringResource(
                        SettingsRes.string.source_status_format,
                        available,
                        scanned)
                content(
                    sources =
                        listOf(
                            SettingsSourceItem(
                                "opaque-available",
                                "Available folder",
                                true,
                                false,
                                0,
                            ),
                            SettingsSourceItem(
                                "opaque-lost", "Lost folder", false, true, 0),
                            SettingsSourceItem(
                                "opaque-blank", "", true, true, 0)))
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasText("Available folder"))
            onNodeWithText("Available folder", useUnmergedTree = true)
                .assertExists()
            onNodeWithText(availableNever, useUnmergedTree = true)
                .assertExists()
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasText("Lost folder"))
            onNodeWithText("Lost folder", useUnmergedTree = true).assertExists()
            onNodeWithText(lostScanned, useUnmergedTree = true).assertExists()
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasText(unnamedFolder))
            onNodeWithText(unnamedFolder, useUnmergedTree = true).assertExists()
            onNodeWithText(unnamedScanned, useUnmergedTree = true)
                .assertExists()
            onNodeWithText(
                    "opaque-available",
                    substring = true,
                    useUnmergedTree = true)
                .assertDoesNotExist()
            onNodeWithText(
                    "opaque-lost", substring = true, useUnmergedTree = true)
                .assertDoesNotExist()
            onNodeWithText(
                    "opaque-blank", substring = true, useUnmergedTree = true)
                .assertDoesNotExist()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun sourceRemovalDialogOpensDismissesAndConfirms(): Unit =
        runComposeUiTest {
            val name = "folder-" + "x".repeat(80)
            val removed = mutableListOf<String>()
            var failRemoval = false
            val removalFailure = IllegalStateException("removal sentinel")
            var mutationsEnabled by mutableStateOf(true)
            setContent {
                content(
                    sources = listOf(item(name = name)),
                    mutations = mutationsEnabled,
                    onRemove = {
                        if (failRemoval) throw removalFailure
                        removed += it
                    })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsRemovePrefix + "one"))
            onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
                .performClick()
            onNodeWithContentDescription(name, useUnmergedTree = true)
                .assertExists()
            onNodeWithTag(SettingsRemoveDismissTestTag, useUnmergedTree = true)
                .performClick()
            onNodeWithTag(SettingsRemoveConfirmTestTag, useUnmergedTree = true)
                .assertDoesNotExist()
            assertEquals(emptyList(), removed)
            onNodeWithTag(SettingsRemovePrefix + "one", useUnmergedTree = true)
                .performClick()
            mutationsEnabled = false
            waitForIdle()
            onNodeWithTag(SettingsRemoveConfirmTestTag, useUnmergedTree = true)
                .assertIsNotEnabled()
            assertEquals(emptyList(), removed)
            mutationsEnabled = true
            waitForIdle()
            failRemoval = true
            val failure =
                assertFailsWith<IllegalStateException> {
                    onNodeWithTag(
                            SettingsRemoveConfirmTestTag,
                            useUnmergedTree = true)
                        .performSemanticsAction(SemanticsActions.OnClick)
                }
            assertSame(removalFailure, failure)
            onNodeWithTag(SettingsRemoveConfirmTestTag, useUnmergedTree = true)
                .assertExists()
                .assertIsEnabled()
            failRemoval = false
            waitForIdle()
            val confirmClick =
                onNodeWithTag(
                        SettingsRemoveConfirmTestTag, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .config[SemanticsActions.OnClick]
                    .action ?: error("Remove confirmation has no click action")
            confirmClick()
            confirmClick()
            assertEquals(listOf("one"), removed)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun slotsRenderInPlaylistScanAndClearOrder(): Unit =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(600.dp, 1_200.dp)) {
                    content(
                        playlistSlot = { slot("playlist") },
                        scanSlot = { slot("scan") },
                        scanOutcomeSlot = { slot("outcome") },
                        clearSlot = { slot("clear") })
                }
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasText("playlist"))
            val renderedSlots =
                onNodeWithTag(SettingsRootTestTag, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .renderedTexts()
                    .filter {
                        it == "playlist" ||
                            it == "scan" ||
                            it == "outcome" ||
                            it == "clear"
                    }
            assertEquals(
                listOf("scan", "outcome", "playlist", "clear"), renderedSlots)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun themeModeChoicesExposeSelectionAndDispatch(): Unit =
        runComposeUiTest {
            val selections = mutableListOf<RhythHausThemeMode>()
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) {
                            content(
                                appearance = settingsAppearance(),
                                onTheme = { selections += it },
                            )
                        }
                    }
            }

            onNodeWithTag("settings-theme-mode-system", useUnmergedTree = true)
                .assertIsSelected()
            onNodeWithTag("settings-theme-mode-light", useUnmergedTree = true)
                .assertIsNotSelected()
            onNodeWithTag("settings-theme-mode-dark", useUnmergedTree = true)
                .assertHasClickAction()
                .performClick()

            assertEquals(listOf(RhythHausThemeMode.Dark), selections)
            onNodeWithTag("settings-theme-mode-system", useUnmergedTree = true)
                .assertIsSelected()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun palettePreviewsExposeSelectionAndDispatchWithoutOptimism():
        Unit = runComposeUiTest {
        val selections = mutableListOf<HausPaletteId>()
        setContent {
            CompositionLocalProvider(
                LocalHausColors provides lightHausPalette) {
                    Box(Modifier.size(600.dp, 1_200.dp)) {
                        content(
                            appearance = settingsAppearance(),
                            onPalette = { selections += it },
                        )
                    }
                }
        }

        onNodeWithTag("settings-palette-moss", useUnmergedTree = true)
            .assertIsSelected()
        onNodeWithTag("settings-palette-iris", useUnmergedTree = true)
            .assertIsNotSelected()

        val preview =
            onNodeWithTag(
                    "settings-palette-iris-primary-swatch",
                    useUnmergedTree = true,
                )
                .captureToImage()
                .toPixelMap()
        assertEquals(
            hausPalette(HausPaletteId.Iris, isDark = false)
                .primaryAction
                .toArgb(),
            preview[preview.width / 2, preview.height / 2].toArgb(),
        )

        onNodeWithTag("settings-palette-iris", useUnmergedTree = true)
            .assertHasClickAction()
            .performClick()
        assertEquals(listOf(HausPaletteId.Iris), selections)
        onNodeWithTag("settings-palette-moss", useUnmergedTree = true)
            .assertIsSelected()
        onNodeWithTag("settings-palette-iris", useUnmergedTree = true)
            .assertIsNotSelected()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun monetControlIsHiddenUntilSupportedAndReportsFallback(): Unit =
        runComposeUiTest {
            val appearance =
                mutableStateOf(
                    settingsAppearance(
                        dynamicColorEnabled = true,
                        dynamicColorAvailable = false,
                    ),
                )
            var fallbackText = ""
            var monetText = ""
            setContent {
                val paletteName =
                    stringResource(SettingsRes.string.appearance_palette_moss)
                fallbackText =
                    stringResource(
                        SettingsRes.string.appearance_source_fallback,
                        paletteName,
                    )
                monetText =
                    stringResource(SettingsRes.string.appearance_source_monet)
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) {
                            content(appearance = appearance.value)
                        }
                    }
            }

            onAllNodesWithTag("settings-monet-switch", useUnmergedTree = true)
                .assertCountEquals(0)
            onAllNodesWithText(fallbackText).assertCountEquals(0)

            appearance.value =
                appearance.value.copy(dynamicColorAvailable = true)
            waitForIdle()
            onNodeWithTag("settings-monet-switch", useUnmergedTree = true)
                .assertIsOn()
            onNodeWithTag("settings-appearance-source")
                .assert(hasText(fallbackText))

            appearance.value =
                appearance.value.copy(
                    colorSource = HausThemeColorSource.AndroidDynamic)
            waitForIdle()
            onNodeWithTag("settings-appearance-source")
                .assert(hasText(monetText))
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun monetToggleDispatchesWithoutOptimisticallyChangingRequest():
        Unit = runComposeUiTest {
        val selections = mutableListOf<Boolean>()
        setContent {
            CompositionLocalProvider(
                LocalHausColors provides lightHausPalette) {
                    Box(Modifier.size(600.dp, 1_200.dp)) {
                        content(
                            appearance =
                                settingsAppearance(
                                    dynamicColorAvailable = true),
                            onDynamicColor = { selections += it },
                        )
                    }
                }
        }

        onNodeWithTag("settings-monet-switch", useUnmergedTree = true)
            .assertIsOff()
            .performClick()
        assertEquals(listOf(true), selections)
        onNodeWithTag("settings-monet-switch", useUnmergedTree = true)
            .assertIsOff()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun appearanceSaveFailureKeepsStoredSelectionAndOffersRetry(): Unit =
        runComposeUiTest {
            var retries = 0
            var errorText = ""
            setContent {
                errorText =
                    stringResource(SettingsRes.string.appearance_save_error)
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) {
                            content(
                                appearance =
                                    settingsAppearance(saveFailed = true),
                                onRetryAppearanceSave = { retries++ },
                            )
                        }
                    }
            }

            onNodeWithTag("settings-palette-moss", useUnmergedTree = true)
                .assertIsSelected()
            onNodeWithTag("settings-palette-iris", useUnmergedTree = true)
                .assertIsNotSelected()
            onNodeWithTag("settings-appearance-save-error")
                .assert(hasText(errorText))
                .assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.LiveRegion,
                        LiveRegionMode.Assertive,
                    ),
                )
            onNodeWithTag("settings-appearance-retry", useUnmergedTree = true)
                .assertHasClickAction()
                .performClick()

            assertEquals(1, retries)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun appearanceWriteInFlightDisablesAllSelectionActions(): Unit =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) {
                            content(
                                appearance =
                                    settingsAppearance(
                                        dynamicColorAvailable = true,
                                        isSaving = true,
                                    ),
                            )
                        }
                    }
            }

            onNodeWithTag("settings-theme-mode-dark", useUnmergedTree = true)
                .assertIsNotEnabled()
            onNodeWithTag("settings-palette-iris", useUnmergedTree = true)
                .assertIsNotEnabled()
            onNodeWithTag("settings-monet-switch", useUnmergedTree = true)
                .assertIsNotEnabled()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun appearanceChangeKeepsSettingsScrollPosition(): Unit =
        runComposeUiTest {
            val appearance = mutableStateOf(settingsAppearance())
            var listState: LazyListState? = null
            setContent {
                val state = rememberLazyListState()
                listState = state
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) {
                            content(
                                appearance = appearance.value,
                                listState = state,
                            )
                        }
                    }
            }

            onNodeWithTag("settings-list", useUnmergedTree = true)
                .performScrollToNode(
                    hasTestTag(SettingsReviewOnboardingTestTag),
                )
            val firstVisibleItemIndex = listState!!.firstVisibleItemIndex
            appearance.value =
                appearance.value.copy(paletteId = HausPaletteId.Iris)
            waitForIdle()

            assertEquals(firstVisibleItemIndex, listState.firstVisibleItemIndex)
            onNodeWithTag("settings-review-onboarding").assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun paletteNamesAreLocalizedInEnglishAndChinese(): Unit {
        verifyAppearancePaletteLabels(
            Locale.ENGLISH,
            listOf("Moss", "Bay", "Clay", "Iris"),
        )
        verifyAppearancePaletteLabels(
            Locale.CHINA,
            listOf("苔", "海湾", "陶土", "鸢尾"),
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun everyConfiguredPaletteChoiceIsRendered(): Unit =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) { content() }
                    }
            }

            HausPaletteId.settingsOptions.forEach { paletteId ->
                val tag = "settings-palette-${paletteId.serialized}"
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(hasTestTag(tag))
                onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed()
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun focusedPlaybackPreferenceUsesFocusAndBoundaryRoles(): Unit =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) { content() }
                    }
            }

            val unselectedOption =
                onNodeWithTag(
                    SettingsReplayGainPrefix + "track",
                    useUnmergedTree = true,
                )
            unselectedOption.performSemanticsAction(
                SemanticsActions.RequestFocus)
            unselectedOption.assertIsFocused()
            val focusPixels = unselectedOption.captureToImage().toPixelMap()
            val focus = lightHausPalette.focus.toArgb()
            assertTrue(
                (0 until focusPixels.height).any { y ->
                    (0 until focusPixels.width).any { x ->
                        focusPixels[x, y].toArgb() == focus
                    }
                },
                "Unselected Settings option should use the focus color",
            )

            val selectedOption =
                onNodeWithTag(
                    SettingsReplayGainPrefix + "off",
                    useUnmergedTree = true,
                )
            selectedOption.performSemanticsAction(SemanticsActions.RequestFocus)
            selectedOption.assertIsFocused()
            val selectedPixels = selectedOption.captureToImage().toPixelMap()
            val boundary = lightHausPalette.essentialBoundary.toArgb()
            assertTrue(
                (0 until selectedPixels.height).any { y ->
                    (0 until selectedPixels.width).any { x ->
                        selectedPixels[x, y].toArgb() == boundary
                    }
                },
                "Selected Settings option should retain its contrasting boundary",
            )
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun paletteAndMonetControlsShowVisibleKeyboardFocus(): Unit =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) {
                            content(
                                appearance =
                                    settingsAppearance(
                                        dynamicColorAvailable = true,
                                    ),
                            )
                        }
                    }
            }

            val focus = lightHausPalette.focus.toArgb()
            val palette =
                onNodeWithTag(
                    "settings-palette-moss",
                    useUnmergedTree = true,
                )
            val unfocusedPaletteFocusPixels =
                palette.captureToImage().toPixelMap().countPixels(focus)
            palette.performSemanticsAction(SemanticsActions.RequestFocus)
            palette.assertIsFocused()
            val focusedPaletteFocusPixels =
                palette.captureToImage().toPixelMap().countPixels(focus)
            assertTrue(
                focusedPaletteFocusPixels > unfocusedPaletteFocusPixels,
                "Focused palette choice should add keyboard focus pixels:" +
                    " unfocused=$unfocusedPaletteFocusPixels," +
                    " focused=$focusedPaletteFocusPixels",
            )

            val monet =
                onNodeWithTag(
                    "settings-monet-switch",
                    useUnmergedTree = true,
                )
            monet.performSemanticsAction(SemanticsActions.RequestFocus)
            monet.assertIsFocused()
            val monetPixels = monet.captureToImage().toPixelMap()
            assertTrue(
                (0 until monetPixels.height).any { y ->
                    (0 until monetPixels.width).any { x ->
                        monetPixels[x, y].toArgb() == focus
                    }
                },
                "Monet switch should show the keyboard focus color",
            )
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun aboutNavigationAndBackDispatchCallbacks(): Unit =
        runComposeUiTest {
            var about = 0
            var dismissed = 0
            var aboutTitle = ""
            var expectedAboutTitle = ""
            setContent {
                expectedAboutTitle = stringResource(SettingsRes.string.about)
                content(
                    onAbout = { title ->
                        about++
                        aboutTitle = title
                    })
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasTestTag(SettingsAboutTestTag))
            onNodeWithTag(SettingsAboutTestTag).performClick()
            assertEquals(1, about)
            assertEquals(expectedAboutTitle, aboutTitle)
            var backLabel = ""
            setContent {
                backLabel = stringResource(CoreUiRes.string.back)
                SettingsAboutScreen({}, { dismissed++ })
            }
            val backControls =
                onAllNodes(
                    hasClickAction() and
                        hasAnyDescendant(hasContentDescription(backLabel)),
                    useUnmergedTree = true)
            backControls.assertCountEquals(1)
            backControls[0].performClick()
            assertEquals(1, dismissed)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun absentNotificationRecoveryRendersNoCardActionOrAccessibilityNode():
        Unit = runComposeUiTest {
        var title = ""
        var body = ""
        var requestLabel = ""
        var settingsLabel = ""
        var requests = 0
        var settings = 0
        setContent {
            title =
                stringResource(SettingsRes.string.notification_permission_title)
            body =
                stringResource(SettingsRes.string.notification_permission_body)
            requestLabel =
                stringResource(
                    SettingsRes.string.notification_permission_request)
            settingsLabel =
                stringResource(
                    SettingsRes.string.notification_permission_settings)
            content(
                notificationRecovery = null,
                onRequestNotificationPermission = { requests++ },
                onOpenNotificationSettings = { settings++ })
        }
        onNodeWithTag(SettingsNotificationRecoveryTestTag).assertDoesNotExist()
        onNodeWithTag(
                SettingsNotificationRecoveryTestTag, useUnmergedTree = true)
            .assertDoesNotExist()
        onAllNodesWithText(title, useUnmergedTree = true).assertCountEquals(0)
        onAllNodesWithText(body, useUnmergedTree = true).assertCountEquals(0)
        onAllNodesWithText(requestLabel, useUnmergedTree = true)
            .assertCountEquals(0)
        onAllNodesWithText(settingsLabel, useUnmergedTree = true)
            .assertCountEquals(0)
        assertEquals(0, requests)
        assertEquals(0, settings)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun requestableNotificationRecoveryRendersOneCardDispatchingRequestOnly():
        Unit = runComposeUiTest {
        var title = ""
        var body = ""
        var requestLabel = ""
        var settingsLabel = ""
        var requests = 0
        var settings = 0
        setContent {
            title =
                stringResource(SettingsRes.string.notification_permission_title)
            body =
                stringResource(SettingsRes.string.notification_permission_body)
            requestLabel =
                stringResource(
                    SettingsRes.string.notification_permission_request)
            settingsLabel =
                stringResource(
                    SettingsRes.string.notification_permission_settings)
            content(
                notificationRecovery = MediaNotificationRecovery.Requestable,
                onRequestNotificationPermission = { requests++ },
                onOpenNotificationSettings = { settings++ })
        }
        onAllNodesWithTag(
                SettingsNotificationRecoveryTestTag, useUnmergedTree = true)
            .assertCountEquals(1)
        onNodeWithText(title, useUnmergedTree = true).assertExists()
        onNodeWithText(body, useUnmergedTree = true).assertExists()
        onNodeWithText(requestLabel, useUnmergedTree = true).assertExists()
        onAllNodesWithText(settingsLabel, useUnmergedTree = true)
            .assertCountEquals(0)
        onNodeWithTag(
                SettingsNotificationRecoveryTestTag, useUnmergedTree = true)
            .assertHasClickAction()
            .performClick()
        assertEquals(1, requests)
        assertEquals(0, settings)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun settingsRequiredNotificationRecoveryRendersOneCardDispatchingSettingsOnly():
        Unit = runComposeUiTest {
        var requestLabel = ""
        var settingsLabel = ""
        var requests = 0
        var settings = 0
        setContent {
            requestLabel =
                stringResource(
                    SettingsRes.string.notification_permission_request)
            settingsLabel =
                stringResource(
                    SettingsRes.string.notification_permission_settings)
            content(
                notificationRecovery =
                    MediaNotificationRecovery.SettingsRequired,
                onRequestNotificationPermission = { requests++ },
                onOpenNotificationSettings = { settings++ })
        }
        onAllNodesWithTag(
                SettingsNotificationRecoveryTestTag, useUnmergedTree = true)
            .assertCountEquals(1)
        onNodeWithText(settingsLabel, useUnmergedTree = true).assertExists()
        onAllNodesWithText(requestLabel, useUnmergedTree = true)
            .assertCountEquals(0)
        onNodeWithTag(
                SettingsNotificationRecoveryTestTag, useUnmergedTree = true)
            .assertHasClickAction()
            .performClick()
        assertEquals(0, requests)
        assertEquals(1, settings)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun notificationRecoveryActionRemainsEnabledWhileMutationsDisabled():
        Unit = runComposeUiTest {
        var requests = 0
        var settings = 0
        setContent {
            content(
                mutations = false,
                sources = listOf(item()),
                notificationRecovery = MediaNotificationRecovery.Requestable,
                onRequestNotificationPermission = { requests++ },
                onOpenNotificationSettings = { settings++ })
        }
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(hasTestTag(SettingsPickerTestTag))
        onNodeWithTag(SettingsPickerTestTag).assertIsNotEnabled()
        onNodeWithTag(SettingsListTestTag)
            .performScrollToNode(
                hasTestTag(SettingsNotificationRecoveryTestTag))
        onNodeWithTag(
                SettingsNotificationRecoveryTestTag, useUnmergedTree = true)
            .assertIsEnabled()
            .assertHasClickAction()
            .performClick()
        assertEquals(1, requests)
        assertEquals(0, settings)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun publicProjectionRendersWithoutSharedTypes(): Unit =
        runComposeUiTest {
            setContent {
                content(
                    sources =
                        listOf(
                            SettingsSourceItem("one", "One", true, false, 0)))
            }
            onNodeWithTag(SettingsListTestTag)
                .performScrollToNode(hasText("One"))
            onNodeWithText("One", useUnmergedTree = true).assertExists()
        }
}

@Composable
private fun slot(name: String): Unit =
    BasicText(name, Modifier.semantics { contentDescription = name })

@Composable
private fun content(
    sourcePickerActionVisible: Boolean = true,
    sourcePickerAvailable: Boolean = true,
    replayGainMode: ReplayGainMode = ReplayGainMode.Off,
    replayGainBusy: Boolean = false,
    replayGainError: Boolean = false,
    crossfadeDuration: CrossfadeDuration = CrossfadeDuration.Off,
    crossfadeBusy: Boolean = false,
    crossfadeError: Boolean = false,
    gaplessMode: GaplessPlaybackMode = GaplessPlaybackMode.Off,
    gaplessBusy: Boolean = false,
    gaplessError: Boolean = false,
    automaticResumePolicy: AutomaticResumePolicy =
        AutomaticResumePolicy.FollowSystemRecommendation,
    outputStatus: String? = null,
    mutations: Boolean = true,
    hasTracks: Boolean = true,
    sources: List<SettingsSourceItem> = emptyList(),
    appearance: SettingsAppearanceState = settingsAppearance(),
    listState: LazyListState? = null,
    playlistSlot: @Composable () -> Unit = {},
    scanSlot: (@Composable () -> Unit)? = null,
    scanOutcomeSlot: (@Composable () -> Unit)? = null,
    clearSlot: (@Composable () -> Unit)? = null,
    notificationRecovery: MediaNotificationRecovery? = null,
    mediaStoreAudioRecovery: MediaStoreAudioRecovery? = null,
    onRequestAudio: () -> Unit = {},
    onOpenAudioSettings: () -> Unit = {},
    onAddAudio: () -> Unit = {},
    onTheme: (RhythHausThemeMode) -> Unit = {},
    onPalette: (HausPaletteId) -> Unit = {},
    onDynamicColor: (Boolean) -> Unit = {},
    onRetryAppearanceSave: () -> Unit = {},
    onReplayGain: (ReplayGainMode) -> Unit = {},
    onCrossfade: (CrossfadeDuration) -> Unit = {},
    onGapless: (GaplessPlaybackMode) -> Unit = {},
    onAutomaticResume: (AutomaticResumePolicy) -> Unit = {},
    onAdd: () -> Unit = {},
    onClear: () -> Unit = {},
    onRescan: (String) -> Unit = {},
    onRecover: (String) -> Unit = {},
    onRemove: (String) -> Unit = {},
    onAbout: (String) -> Unit = {},
    onReviewOnboarding: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onDismiss: () -> Unit = {},
    showRouteHeader: Boolean = true,
    topContentPadding: Dp = 0.dp,
): Unit =
    SettingsScreen(
        labels = labels(),
        appearance = appearance,
        replayGainMode = replayGainMode,
        replayGainBusy = replayGainBusy,
        replayGainError = replayGainError,
        crossfadeDuration = crossfadeDuration,
        crossfadeBusy = crossfadeBusy,
        crossfadeError = crossfadeError,
        gaplessMode = gaplessMode,
        gaplessBusy = gaplessBusy,
        gaplessError = gaplessError,
        automaticResumePolicy = automaticResumePolicy,
        outputStatus = outputStatus,
        sources = sources,
        sourcePickerActionVisible = sourcePickerActionVisible,
        sourcePickerAvailable = sourcePickerAvailable,
        importMessage = null,
        mutationsEnabled = mutations,
        hasImportedTracks = hasTracks,
        playlistBackupContent = playlistSlot,
        activeScanContent = scanSlot,
        scanOutcomeContent = scanOutcomeSlot,
        clearLibraryDialog = clearSlot,
        notificationRecovery = notificationRecovery,
        mediaStoreAudioRecovery = mediaStoreAudioRecovery,
        onRequestMediaStoreAudio = onRequestAudio,
        onOpenMediaStoreSettings = onOpenAudioSettings,
        onAddMediaStoreAudio = onAddAudio,
        onThemeModeSelected = onTheme,
        onPaletteSelected = onPalette,
        onDynamicColorSelected = onDynamicColor,
        onRetryAppearanceSave = onRetryAppearanceSave,
        onReplayGainModeSelected = onReplayGain,
        onCrossfadeDurationSelected = onCrossfade,
        onGaplessModeSelected = onGapless,
        onAutomaticResumePolicySelected = onAutomaticResume,
        onAddMusicFolder = onAdd,
        onRescanSource = onRescan,
        onRecoverSource = onRecover,
        onRemoveSource = onRemove,
        onRequestClearLibrary = onClear,
        onAboutClick = onAbout,
        onReviewOnboarding = onReviewOnboarding,
        onRequestNotificationPermission = onRequestNotificationPermission,
        onOpenNotificationSettings = onOpenNotificationSettings,
        onDismiss = onDismiss,
        showRouteHeader = showRouteHeader,
        topContentPadding = topContentPadding,
        listState = listState)

private fun settingsAppearance(
    themeMode: RhythHausThemeMode = RhythHausThemeMode.System,
    paletteId: HausPaletteId = HausPaletteId.Moss,
    isDark: Boolean = false,
    dynamicColorAvailable: Boolean = false,
    dynamicColorEnabled: Boolean = false,
    colorSource: HausThemeColorSource = HausThemeColorSource.Curated,
    isSaving: Boolean = false,
    saveFailed: Boolean = false,
): SettingsAppearanceState =
    SettingsAppearanceState(
        themeMode = themeMode,
        paletteId = paletteId,
        isDark = isDark,
        dynamicColorAvailable = dynamicColorAvailable,
        dynamicColorEnabled = dynamicColorEnabled,
        colorSource = colorSource,
        isSaving = isSaving,
        saveFailed = saveFailed,
    )

@OptIn(ExperimentalTestApi::class)
private fun verifyAppearancePaletteLabels(
    locale: Locale,
    labels: List<String>,
) {
    val previousLocale = Locale.getDefault()
    try {
        Locale.setDefault(locale)
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(
                    LocalHausColors provides lightHausPalette) {
                        Box(Modifier.size(600.dp, 1_200.dp)) { content() }
                    }
            }
            labels.forEach { label ->
                onNodeWithText(label).assert(hasText(label))
            }
        }
    } finally {
        Locale.setDefault(previousLocale)
    }
}

@OptIn(ExperimentalTestApi::class)
private fun verifySettingsGroupLabels(
    locale: Locale,
    labels: List<String>,
) {
    val previousLocale = Locale.getDefault()
    try {
        Locale.setDefault(locale)
        runComposeUiTest {
            val sectionTags =
                listOf(
                    "settings-section-appearance",
                    "settings-section-playback",
                    "settings-section-sources",
                    "settings-section-maintenance",
                    "settings-section-information",
                )
            setContent {
                Box(Modifier.size(600.dp, 1_200.dp)) { content() }
            }
            onAllNodesWithText(labels.first()).assertCountEquals(1)
            sectionTags.zip(labels).forEach { (tag, label) ->
                onNodeWithTag(SettingsListTestTag)
                    .performScrollToNode(hasTestTag(tag))
                onNodeWithTag(tag).assert(hasText(label))
            }
        }
    } finally {
        Locale.setDefault(previousLocale)
    }
}

private fun labels(): SettingsSharedLabels =
    SettingsSharedLabels(
        "Settings", "Add", "Unavailable", "Clear", "Cancel", "Remove")

private fun item(name: String = "One"): SettingsSourceItem =
    SettingsSourceItem("one", name, true, false, 0)

private fun SemanticsNodeInteraction.assertNoClickOrFocusSemantics(): Unit {
    assertHasNoClickAction()
    assertEquals(
        null,
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
    assertEquals(
        null,
        fetchSemanticsNode().config.getOrNull(SemanticsActions.RequestFocus))
}

private fun SemanticsNode.renderedTexts(): List<String> =
    (config.getOrNull(SemanticsProperties.Text)?.map { it.text }
        ?: emptyList()) + children.flatMap(SemanticsNode::renderedTexts)

private fun PixelMap.countPixels(argb: Int): Int {
    var count = 0
    for (y in 0 until height) {
        for (x in 0 until width) {
            if (this[x, y].toArgb() == argb) {
                count++
            }
        }
    }
    return count
}
