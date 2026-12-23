package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.LocalHausColors
import com.eterocell.rhythhaus.theme.hausPalette
import kotlin.test.Test
import kotlin.test.assertTrue

private val lightHausPalette = hausPalette(HausPaletteId.Moss, isDark = false)
private val darkHausPalette = hausPalette(HausPaletteId.Moss, isDark = true)

class HausClickableJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun reducedMotionPressIsVisibleUntilCancelled() = runComposeUiTest(
        effectContext = object : androidx.compose.ui.MotionDurationScale { override val scaleFactor = 0f },
    ) {
        setContent {
            Box(Modifier.testTag("press").size(48.dp).background(Color.White).hausClickable { error("Cancelled") })
        }
        val action = onNodeWithTag("press")
        fun centerPixel() = action.captureToImage().toPixelMap()[24, 24]
        val initial = centerPixel()
        action.performTouchInput { down(center) }
        waitForIdle()
        kotlin.test.assertNotEquals(initial, centerPixel())
        action.performTouchInput {
            moveTo(androidx.compose.ui.geometry.Offset(-100f, -100f))
            up()
        }
        waitForIdle()
        kotlin.test.assertEquals(initial, centerPixel())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun focusedClickableDrawsTheActivePaletteOutline() = runComposeUiTest {
        val focusRequester = FocusRequester()
        var palette by mutableStateOf(lightHausPalette)
        setContent {
            CompositionLocalProvider(LocalHausColors provides palette) {
                Box(
                    Modifier.testTag("focusable-action")
                        .size(48.dp)
                        .background(palette.surface)
                        .focusRequester(focusRequester)
                        .hausClickable {},
                )
            }
        }

        runOnIdle { focusRequester.requestFocus() }
        val focusedAction = onNodeWithTag("focusable-action")
        focusedAction.assertIsFocused()
        assertContainsFocusColor(focusedAction, lightHausPalette.focus)

        runOnIdle { palette = darkHausPalette }
        waitForIdle()
        assertContainsFocusColor(focusedAction, darkHausPalette.focus)
    }

    private fun assertContainsFocusColor(
        node: SemanticsNodeInteraction,
        expected: Color,
    ) {
        val pixels = node.captureToImage().toPixelMap()
        val expectedArgb = expected.toArgb()
        assertTrue(
            (0 until pixels.height).any { y ->
                (0 until pixels.width).any { x ->
                    pixels[x, y].toArgb() == expectedArgb
                }
            },
            "Focused clickable should draw the palette outline",
        )
    }
}
