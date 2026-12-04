package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.eterocell.rhythhaus.ui.LocalHausWindowOverlayVisible
import kotlin.test.Test
import kotlin.test.assertEquals

class AppShellWindowInsetsJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun fullScreenPlayerConsumesEveryPhysicalEdgeAndOnlyItsOwnIme() =
        runComposeUiTest {
            val overlayVisible = mutableStateOf(false)
            val ime = mutableStateOf(0.dp)
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(1f),
                    LocalLayoutDirection provides LayoutDirection.Ltr,
                ) {
                    Box(Modifier.size(390.dp, 768.dp)) {
                        CompositionLocalProvider(
                            LocalHausWindowOverlayVisible provides
                                overlayVisible.value) {
                                val bounds =
                                    rememberAppShellWindowBounds(
                                        390f,
                                        768f,
                                        physicalInsets =
                                            WindowInsets(
                                                left = 12.dp,
                                                top = 62.dp,
                                                right = 18.dp,
                                                bottom = 34.dp),
                                        keyboardInsets =
                                            WindowInsets(bottom = ime.value),
                                    )
                                NowPlayingSafeFrame(bounds) {}
                            }
                    }
                }
            }
            val frame = onNodeWithTag("NowPlayingSafeFrame")
            val before = frame.fetchSemanticsNode().boundsInRoot
            assertEquals(12f, before.left)
            assertEquals(62f, before.top)
            assertEquals(372f, before.right)
            assertEquals(734f, before.bottom)
            runOnIdle { ime.value = 240.dp }
            waitForIdle()
            assertEquals(528f, frame.fetchSemanticsNode().boundsInRoot.bottom)
            runOnIdle { overlayVisible.value = true }
            waitForIdle()
            assertEquals(before, frame.fetchSemanticsNode().boundsInRoot)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun windowSnapshotKeepsCoveredRouteOutsideSystemBarsButIgnoresOverlayIme() =
        runComposeUiTest {
            val ime = mutableStateOf(0.dp)
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(1f),
                    LocalLayoutDirection provides LayoutDirection.Ltr,
                ) {
                    Box(Modifier.size(390.dp, 768.dp)) {
                        CompositionLocalProvider(
                            LocalHausWindowOverlayVisible provides true) {
                                val bounds =
                                    rememberAppShellWindowBounds(
                                        widthDp = 390f,
                                        heightDp = 768f,
                                        physicalInsets =
                                            WindowInsets(
                                                left = 12.dp,
                                                top = 24.dp,
                                                right = 18.dp,
                                                bottom = 34.dp),
                                        keyboardInsets =
                                            WindowInsets(bottom = ime.value),
                                    )
                                AppShellLayout(
                                    safeBounds = bounds,
                                    navigationVisible = false,
                                    selectedDestination = null,
                                    activeBrowseMode = null,
                                    onNavigate = {},
                                    onBrowseModeChange = {},
                                    onSettings = {},
                                    showSettingsAction = false,
                                    bottomBarContent =
                                        LibraryBottomBarContent.Hidden,
                                    content = {},
                                    bottomBar = { _, _ -> },
                                )
                            }
                    }
                }
            }
            val content = onNodeWithTag(AppShellContentRegionTestTag)
            val before = content.fetchSemanticsNode().boundsInRoot
            assertEquals(12f, before.left)
            assertEquals(372f, before.right)
            assertEquals(734f, before.bottom)
            runOnIdle { ime.value = 240.dp }
            waitForIdle()
            assertEquals(before, content.fetchSemanticsNode().boundsInRoot)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun playerSafeFrameMirrorsShellEdgesUnderRtlAndConsumesPhysicalBarsOnce() =
        runComposeUiTest {
            val overlayVisible = mutableStateOf(false)
            val ime = mutableStateOf(0.dp)
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(1f),
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Box(Modifier.size(400.dp, 700.dp)) {
                        CompositionLocalProvider(
                            LocalHausWindowOverlayVisible provides
                                overlayVisible.value) {
                                val bounds =
                                    rememberAppShellWindowBounds(
                                        widthDp = 400f,
                                        heightDp = 700f,
                                        physicalInsets =
                                            WindowInsets(
                                                left = 30.dp,
                                                top = 40.dp,
                                                right = 10.dp,
                                                bottom = 20.dp),
                                        keyboardInsets =
                                            WindowInsets(bottom = ime.value),
                                    )
                                AppShellLayout(
                                    safeBounds = bounds,
                                    navigationVisible = false,
                                    selectedDestination = null,
                                    activeBrowseMode = null,
                                    onNavigate = {},
                                    onBrowseModeChange = {},
                                    onSettings = {},
                                    showSettingsAction = false,
                                    bottomBarContent =
                                        LibraryBottomBarContent.Hidden,
                                    content = {},
                                    bottomBar = { _, _ -> },
                                )
                                NowPlayingSafeFrame(bounds) {}
                            }
                    }
                }
            }
            val frame = onNodeWithTag("NowPlayingSafeFrame")
            val shell = onNodeWithTag(AppShellSafeFrameTestTag)
            val playerBefore = frame.fetchSemanticsNode().boundsInRoot
            val shellBounds = shell.fetchSemanticsNode().boundsInRoot
            // Physical edges, not start/end: RTL must not move the left bar to
            // the right or double-apply either side.
            assertEquals(30f, playerBefore.left)
            assertEquals(390f, playerBefore.right)
            assertEquals(40f, playerBefore.top)
            assertEquals(680f, playerBefore.bottom)
            // The player is a window-level sibling of the shell, so its
            // horizontal edges must equal the shell's, with no second inset.
            assertEquals(shellBounds.left, playerBefore.left)
            assertEquals(shellBounds.right, playerBefore.right)
            runOnIdle { ime.value = 100.dp }
            waitForIdle()
            // IME is foreground-owned: the player shrinks, the covered route
            // keeps its full-height safe frame.
            assertEquals(600f, frame.fetchSemanticsNode().boundsInRoot.bottom)
            assertEquals(
                shellBounds,
                shell.fetchSemanticsNode().boundsInRoot,
            )
            runOnIdle { overlayVisible.value = true }
            waitForIdle()
            assertEquals(playerBefore, frame.fetchSemanticsNode().boundsInRoot)
        }
}
