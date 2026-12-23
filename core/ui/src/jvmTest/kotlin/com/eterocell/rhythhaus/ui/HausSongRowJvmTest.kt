package com.eterocell.rhythhaus.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.LocalHausColors
import com.eterocell.rhythhaus.theme.hausPalette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val lightHausPalette = hausPalette(HausPaletteId.Moss, isDark = false)

class HausSongRowJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun selectionRowExposesOneCheckboxAndTogglesOnce() = runComposeUiTest {
        var activations = 0
        setContent {
            HausSongRow(
                title = "Track",
                subtitle = "Artist",
                selectionMode = true,
                selected = false,
                playing = false,
                interactive = true,
                onActivate = { activations += 1 },
                onSelect = {},
                selectLabel = "Select Track",
                playingLabel = null,
                artwork = {},
                indicator = {},
                trailing = {},
            )
        }

        val checkbox =
            SemanticsMatcher.expectValue(
                SemanticsProperties.Role,
                Role.Checkbox,
            )
        onAllNodes(checkbox).assertCountEquals(1)
        onNode(checkbox).performClick()
        waitForIdle()

        assertEquals(1, activations)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun playableRowNamesItsTrackAndKeepsSelectAsSeparateAction() =
        runComposeUiTest {
            setContent {
                HausSongRow(
                    title = "Track",
                    subtitle = "Artist",
                    selectionMode = false,
                    selected = false,
                    playing = false,
                    interactive = true,
                    onActivate = {},
                    onSelect = {},
                    selectLabel = "Select Track",
                    playingLabel = null,
                    artwork = { androidx.compose.foundation.text.BasicText("Decorative cover") },
                    indicator = {},
                    trailing = {},
                )
            }

            onNodeWithText("Decorative cover").assertDoesNotExist()
            onNode(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ContentDescription,
                        listOf("Track"),
                    ),
                )
                .assert(
                    SemanticsMatcher(
                        "Select remains the separately named long-click action",
                    ) { node ->
                        node.config
                            .getOrNull(SemanticsActions.OnLongClick)
                            ?.label == "Select Track"
                    },
                )
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun explicitRowDescriptionNamesTheRowAndLeavesSelectSeparate() =
        runComposeUiTest {
            setContent {
                HausSongRow(
                    title = "Track",
                    subtitle = "Artist",
                    selectionMode = false,
                    selected = false,
                    playing = false,
                    interactive = true,
                    onActivate = {},
                    onSelect = {},
                    selectLabel = "Select Track",
                    rowContentDescription = "Track, Artist, Album, 0:01",
                    playingLabel = null,
                    artwork = {},
                    indicator = {},
                    trailing = {},
                )
            }

            onNode(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ContentDescription,
                        listOf("Track, Artist, Album, 0:01"),
                    ),
                )
                .assert(
                    SemanticsMatcher(
                        "Select keeps its own long-click label",
                    ) { node ->
                        node.config
                            .getOrNull(SemanticsActions.OnLongClick)
                            ?.label == "Select Track"
                    },
                )
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun focusedSelectionCheckboxShowsThemeOutline() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(
                LocalHausColors provides lightHausPalette) {
                    HausSongRow(
                        title = "Track",
                        subtitle = "Artist",
                        selectionMode = true,
                        selected = false,
                        playing = false,
                        interactive = true,
                        onActivate = {},
                        onSelect = {},
                        selectLabel = "Select Track",
                        playingLabel = null,
                        artwork = {},
                        indicator = {},
                        trailing = {},
                        modifier = Modifier.testTag("selection-row"),
                    )
                }
        }

        val checkbox =
            onNode(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.Role,
                    Role.Checkbox,
                ),
            )
        checkbox.performSemanticsAction(SemanticsActions.RequestFocus)
        checkbox.assertIsFocused()
        val pixels =
            onNodeWithTag("selection-row").captureToImage().toPixelMap()
        val outline = lightHausPalette.focus.toArgb()
        assertTrue(
            (0 until pixels.height).any { y ->
                (0 until pixels.width).any { x ->
                    pixels[x, y].toArgb() == outline
                }
            },
            "Focused selection checkbox should show the theme outline",
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun longTitleWrapsAndEllipsizesAt200PercentTextScale() = runComposeUiTest {
        val title =
            "A long title that needs multiple lines to remain readable. " +
                "这首歌曲的标题特别长，必须为同行操作留出空间。"
        val subtitle = "A long artist and album name · 非常长的专辑名称"
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, 2f),
            ) {
                Box(Modifier.width(240.dp)) {
                    HausSongRow(
                        title = title,
                        subtitle = subtitle,
                        selectionMode = false,
                        selected = false,
                        playing = false,
                        interactive = false,
                        onActivate = {},
                        onSelect = null,
                        selectLabel = null,
                        playingLabel = null,
                        artwork = {},
                        indicator = {},
                        trailing = {},
                        modifier = Modifier.testTag("haus-song-row"),
                    )
                }
            }
        }

        val titleNode = onNodeWithText(title, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        titleNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            it(layouts)
        }
        val layout = layouts.single()
        val titleBounds = titleNode.fetchSemanticsNode().boundsInRoot
        val rowBounds =
            onNodeWithTag("haus-song-row").fetchSemanticsNode().boundsInRoot

        assertEquals(2, layout.lineCount, "Scaled title can wrap once")
        assertTrue(layout.isLineEllipsized(1))
        layouts.clear()
        onNodeWithText(subtitle, useUnmergedTree = true).performSemanticsAction(
            SemanticsActions.GetTextLayoutResult) {
                it(layouts)
            }
        assertTrue(layouts.single().isLineEllipsized(0))
        assertTrue(
            layout.getLineBottom(layout.lineCount - 1) <=
                titleBounds.height + 1f &&
                titleBounds.top >= rowBounds.top &&
                titleBounds.bottom <= rowBounds.bottom,
            "The visible title lines must fit inside the row",
        )
    }

    @Test
    fun songArtistAlbumSubtitleOmitsBlankMetadata() {
        assertEquals(
            "Artist · Album", songArtistAlbumSubtitle("Artist", "Album"))
        assertEquals("Artist", songArtistAlbumSubtitle("Artist", ""))
        assertEquals("Album", songArtistAlbumSubtitle("", "Album"))
        assertEquals("Album", songArtistAlbumSubtitle(null, "Album"))
        assertEquals("Artist", songArtistAlbumSubtitle("Artist", "\t"))
        assertEquals("", songArtistAlbumSubtitle(" ", null))
    }
}
