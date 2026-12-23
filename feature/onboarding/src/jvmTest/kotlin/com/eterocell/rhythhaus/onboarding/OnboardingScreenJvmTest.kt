package com.eterocell.rhythhaus.onboarding

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OnboardingScreenJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun scanGuidanceNamesUnsupportedAndUnreadableItems() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            runComposeUiTest {
                setContent {
                    OnboardingScreen(
                        2,
                        OnboardingPlatformGuidance.Android,
                        false,
                        null,
                        true,
                        {},
                        {},
                        {},
                        {},
                        {},
                        Modifier,
                    )
                }
                onNodeWithText(
                        "We scan metadata and artwork for WAV, AIFF, AU, MP3, M4A/AAC, FLAC, and OGG files. Unsupported or unreadable items may be skipped and are reported.",
                    )
                    .assertIsDisplayed()
            }
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun iosGuidanceNamesFilesSelectionCopyAndManagedScan() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            runComposeUiTest {
                setContent {
                    OnboardingScreen(
                        1,
                        OnboardingPlatformGuidance.IOS,
                        false,
                        null,
                        false,
                        {},
                        {},
                        {},
                        {},
                        {},
                        Modifier,
                    )
                }
                onNodeWithText(
                        "On iOS, select audio files or folders in Files. RhythHaus copies external selections into Documents/RhythHaus and scans files already there in place.",
                    )
                    .assertIsDisplayed()
            }
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun activePageHeadingIsAnnouncedAsHeading() = runComposeUiTest {
        setContent {
            OnboardingScreen(
                1,
                OnboardingPlatformGuidance.Android,
                false,
                null,
                false,
                {},
                {},
                {},
                {},
                {},
                Modifier,
            )
        }

        onNodeWithTag(OnboardingHeadingTestTag)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.Heading,
                    Unit,
                ),
            )
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun firstRunFirstPageOmitsInactiveBackActions() {
        // The assertions below use the English content description, so pin the
        // default locale as the guidance tests do.
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            runFirstRunFirstPageOmitsInactiveBackActions()
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun runFirstRunFirstPageOmitsInactiveBackActions() =
        runComposeUiTest {
            setContent {
                OnboardingScreen(
                    0,
                    OnboardingPlatformGuidance.Android,
                    false,
                    null,
                    false,
                    {},
                    {},
                    {},
                    {},
                    {},
                    Modifier,
                )
            }

            onAllNodesWithTag(OnboardingBackTestTag).assertCountEquals(0)
            onAllNodes(hasContentDescription("Back"), useUnmergedTree = true)
                .assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun inactivePagesExposeNoSemantics() {
        // The negative assertion uses an English heading literal.
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            runInactivePagesExposeNoSemantics()
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun runInactivePagesExposeNoSemantics() = runComposeUiTest {
        setContent {
            OnboardingScreen(
                0,
                OnboardingPlatformGuidance.Android,
                false,
                null,
                false,
                {},
                {},
                {},
                {},
                {},
                Modifier)
        }
        onNodeWithTag(OnboardingPageTestTag).assertIsDisplayed()
        onAllNodesWithText("Scan and organize").assertCountEquals(0)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun firstRunEndsAfterPlatformGuidance() = runComposeUiTest {
        var finished = 0
        setContent {
            OnboardingScreen(1, OnboardingPlatformGuidance.Android, false, null, false,
                {}, {}, {}, { finished++ }, {})
        }
        onAllNodesWithTag(OnboardingNextTestTag).assertCountEquals(0)
        onNodeWithTag(OnboardingBackTestTag).assertIsDisplayed()
        onNodeWithTag(OnboardingFinishTestTag).performClick()
        assertEquals(1, finished)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun firstRunActionsDispatchExactlyOnce() = runComposeUiTest {
        var next = 0
        var skip = 0
        setContent {
            OnboardingScreen(
                0,
                OnboardingPlatformGuidance.Android,
                false,
                null,
                false,
                {},
                { next++ },
                { skip++ },
                {},
                {},
                Modifier)
        }
        onNodeWithTag(OnboardingNextTestTag).performClick()
        onNodeWithTag(OnboardingSkipTestTag).performClick()
        assertEquals(1, next)
        assertEquals(1, skip)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun reviewShowsCloseWithoutSkipOrFinish() = runComposeUiTest {
        setContent {
            OnboardingScreen(
                0,
                OnboardingPlatformGuidance.Android,
                false,
                null,
                true,
                {},
                {},
                {},
                {},
                {},
                Modifier)
        }
        onNodeWithTag(OnboardingCloseTestTag).assertIsDisplayed()
        onAllNodesWithTag(OnboardingSkipTestTag).assertCountEquals(0)
        onAllNodesWithTag(OnboardingFinishTestTag).assertCountEquals(0)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun savingDisablesCompletionActions() = runComposeUiTest {
        setContent {
            OnboardingScreen(
                3,
                OnboardingPlatformGuidance.Android,
                true,
                null,
                false,
                {},
                {},
                {},
                {},
                {},
                Modifier)
        }
        onNodeWithTag(OnboardingFinishTestTag).assertIsNotEnabled()
        onNodeWithTag(OnboardingSkipTestTag).assertIsNotEnabled()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun completionErrorUsesLocalizedFeatureCopy() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            runCompletionErrorUsesLocalizedFeatureCopy()
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun runCompletionErrorUsesLocalizedFeatureCopy() =
        runComposeUiTest {
            setContent {
                OnboardingScreen(
                    3,
                    OnboardingPlatformGuidance.Android,
                    false,
                    "detail",
                    false,
                    {},
                    {},
                    {},
                    {},
                    {},
                    Modifier)
            }
            onNodeWithTag(OnboardingErrorTestTag).assertIsDisplayed()
            onNodeWithTag(OnboardingRetryTestTag).assertIsDisplayed()
            // The test name promises localized copy, so assert it rather than
            // only
            // the container: a hard-coded title would otherwise pass.
            onNodeWithText(
                    "We could not save your choices. Try again.",
                    useUnmergedTree = true)
                .assertExists()
            onNodeWithText("detail", useUnmergedTree = true).assertExists()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun androidIosAndMacGuidanceAreDistinct() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            runComposeUiTest {
                var currentPlatform by
                    mutableStateOf(OnboardingPlatformGuidance.Android)
                setContent {
                    OnboardingScreen(
                        1,
                        currentPlatform,
                        false,
                        null,
                        false,
                        {},
                        {},
                        {},
                        {},
                        {},
                        Modifier)
                }
                for (platform in OnboardingPlatformGuidance.entries) {
                    currentPlatform = platform
                    waitForIdle()
                    val text =
                        when (platform) {
                            OnboardingPlatformGuidance.Android ->
                                "Android folder access is granted and retained through the system folder picker."
                            OnboardingPlatformGuidance.IOS ->
                                "On iOS, select audio files or folders in Files. RhythHaus copies external selections into Documents/RhythHaus and scans files already there in place."
                            OnboardingPlatformGuidance.MacOS ->
                                "macOS keeps a reference to the folder you choose; files remain where they are."
                        }
                    onNodeWithTag(
                            OnboardingGuidanceTestTag, useUnmergedTree = true)
                        .assertExists()
                        .assertTextEquals(text)
                    OnboardingPlatformGuidance.entries
                        .filter { it != platform }
                        .forEach { other ->
                            val otherText =
                                when (other) {
                                    OnboardingPlatformGuidance.Android ->
                                        "Android folder access is granted and retained through the system folder picker."
                                    OnboardingPlatformGuidance.IOS ->
                                        "On iOS, select audio files or folders in Files. RhythHaus copies external selections into Documents/RhythHaus and scans files already there in place."
                                    OnboardingPlatformGuidance.MacOS ->
                                        "macOS keeps a reference to the folder you choose; files remain where they are."
                                }
                            onAllNodesWithText(otherText, substring = true)
                                .assertCountEquals(0)
                        }
                }
            }
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun chineseLocaleRendersChineseHeadingAndActions() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
            runComposeUiTest {
                setContent {
                    OnboardingScreen(
                        0,
                        OnboardingPlatformGuidance.Android,
                        false,
                        null,
                        false,
                        {},
                        {},
                        {},
                        {},
                        {},
                        Modifier)
                }
                onAllNodesWithText("音乐始终保存在本地").assertCountEquals(1)
                onAllNodesWithText("下一步").assertCountEquals(1)
            }
        } finally {
            Locale.setDefault(previous)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun actionsRemainReachableAt600By400Dp() = runComposeUiTest {
        setContent {
            OnboardingScreen(
                3,
                OnboardingPlatformGuidance.Android,
                false,
                null,
                false,
                {},
                {},
                {},
                {},
                {},
                Modifier.size(600.dp, 400.dp))
        }
        onNodeWithTag(OnboardingFinishTestTag).assertIsDisplayed()
        onNodeWithTag(OnboardingSkipTestTag).assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun completionActionsStayWithinCompactViewportAt200PercentText() =
        runComposeUiTest {
            var finishes = 0
            var skips = 0
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(1f, 2f),
                ) {
                    OnboardingScreen(
                        3,
                        OnboardingPlatformGuidance.Android,
                        false,
                        null,
                        false,
                        {},
                        {},
                        { skips++ },
                        { finishes++ },
                        {},
                        Modifier.size(360.dp, 640.dp),
                    )
                }
            }

            val rootBounds =
                onNodeWithTag(OnboardingRootTestTag)
                    .fetchSemanticsNode()
                    .boundsInRoot
            listOf(OnboardingFinishTestTag, OnboardingSkipTestTag).forEach { tag
                ->
                val action = onNodeWithTag(tag)
                action.assertIsDisplayed()
                val actionBounds = action.fetchSemanticsNode().boundsInRoot
                assertTrue(
                    actionBounds.left >= rootBounds.left &&
                        actionBounds.right <= rootBounds.right &&
                        actionBounds.top >= rootBounds.top &&
                        actionBounds.bottom <= rootBounds.bottom,
                    "$tag must remain within the compact onboarding viewport",
                )
            }

            onNodeWithTag(OnboardingFinishTestTag).performClick()
            onNodeWithTag(OnboardingSkipTestTag).performClick()
            assertEquals(1, finishes)
            assertEquals(1, skips)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun onboardingUsesFullSafeContentAndExposesOnlyExistingActions() =
        runComposeUiTest {
            var skips = 0
            var finishes = 0
            setContent {
                OnboardingScreen(
                    3,
                    OnboardingPlatformGuidance.MacOS,
                    false,
                    null,
                    false,
                    {},
                    {},
                    { skips++ },
                    { finishes++ },
                    {},
                    Modifier.size(390.dp, 640.dp),
                )
            }
            val root =
                onNodeWithTag(OnboardingRootTestTag)
                    .fetchSemanticsNode()
                    .boundsInRoot
            // Compare with a tolerance: dp-to-px conversion can round.
            assertEquals(390f, root.width, 0.5f)
            assertEquals(640f, root.height, 0.5f)
            onNodeWithTag(OnboardingSkipTestTag).assertIsDisplayed()
            onNodeWithTag(OnboardingFinishTestTag).assertIsDisplayed()
            onNodeWithTag(OnboardingSkipTestTag).performClick()
            onNodeWithTag(OnboardingFinishTestTag).performClick()
            assertEquals(1, skips)
            assertEquals(1, finishes)
        }
}
