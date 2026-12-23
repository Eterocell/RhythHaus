package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

public class SwipeBackGestureJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun onlyALongLeftEdgeDragGoesBackAtDoubleDensity(): Unit =
        runComposeUiTest {
            var backCount = 0
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    Box(
                        Modifier.size(240.dp, 80.dp)
                            .leftEdgeSwipeBack { backCount++ }
                            .testTag("swipe-back"),
                    )
                }
            }
            val surface = onNodeWithTag("swipe-back")
            surface.performTouchInput {
                swipe(Offset(12f, center.y), Offset(156f, center.y))
            }
            runOnIdle { assertEquals(0, backCount, "short edge drag") }

            surface.performTouchInput {
                swipe(Offset(144f, center.y), Offset(430f, center.y))
            }
            runOnIdle { assertEquals(0, backCount, "long non-edge drag") }

            surface.performTouchInput {
                swipe(Offset(72f, center.y), Offset(346f, center.y))
            }
            runOnIdle { assertEquals(1, backCount, "long edge drag") }
            surface.performTouchInput {
                down(Offset(8f, center.y))
                moveTo(Offset(330f, center.y))
                cancel()
            }
            runOnIdle { assertEquals(1, backCount, "cancelled touch") }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    public fun mouseDragDoesNotNavigate(): Unit = runComposeUiTest {
            var backCount = 0
            setContent {
                Box(Modifier.size(420.dp, 80.dp).leftEdgeSwipeBack { backCount++ }.testTag("detail"))
            }
            onNodeWithTag("detail").performMouseInput {
                moveTo(Offset(10f, center.y))
                press()
                moveTo(Offset(340f, center.y))
                release()
            }
            runOnIdle { assertEquals(0, backCount, "mouse drag must not dismiss a detail") }
        }
}
