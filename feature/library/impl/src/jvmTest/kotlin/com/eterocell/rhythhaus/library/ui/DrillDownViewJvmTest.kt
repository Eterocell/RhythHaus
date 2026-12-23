package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.TrackAccent
import com.eterocell.rhythhaus.ui.HausVerticalScrollbar
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DrillDownViewJvmTest {
    private var previousLocale: Locale? = null

    @BeforeTest
    fun setEnglishLocale() {
        previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun restoreLocale() {
        previousLocale?.let(Locale::setDefault)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun trackMenuDoesNotLeakAcrossDetailDestinations() = runComposeUiTest {
        var page: LibrarySelectionPage by
            mutableStateOf(LibrarySelectionPage.Album("Album B"))
        setContent {
            Box(Modifier.size(420.dp, 1000.dp)) {
                DrillDownView(
                    title = "Detail",
                    summary = LibraryDetailSummary.Album(1, "Artist"),
                    tracks = tracks().take(1),
                    representativeArtworkTrack = null,
                    currentTrackId = null,
                    selectionPage = page,
                    selectionModeActive = false,
                    selectedTrackIds = emptySet(),
                    labels = labels(),
                    artworkLoader = { null },
                    onBack = {},
                    onPlayTrack = { _, _ -> },
                    onToggleSelection = {},
                    onStartSelection = {},
                    onVisibleTrackIdsChanged = {},
                    onScrollPositionChanged = { _, _ -> },
                    bottomContentPadding = 0.dp,
                    favoriteTrackIds = emptySet(),
                    onSetTrackFavorite = { _, _ -> },
                )
            }
        }
        onNodeWithTag("track-row-more-actions").performClick()
        onNodeWithTag("track-row-select").assertIsDisplayed()
        page = LibrarySelectionPage.Artist("Artist")
        waitForIdle()
        onNodeWithTag("track-row-select").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rendersSummaryProjectionAndCurrentTrackHighlight() = runComposeUiTest {
        val scrolls = mutableListOf<Pair<Int, Int>>()
        val visibleReports = mutableListOf<List<String>>()
        setContent {
            Box(Modifier.size(420.dp, 520.dp)) {
                DrillDownView(
                    title = "Album B",
                    summary =
                        LibraryDetailSummary.Album(
                            trackCount = 3, artist = "Artist"),
                    tracks = tracks(),
                    representativeArtworkTrack = null,
                    currentTrackId = "t-2",
                    selectionPage = LibrarySelectionPage.Album("Album B"),
                    selectionModeActive = false,
                    selectedTrackIds = emptySet(),
                    labels = labels(),
                    artworkLoader = { null },
                    onBack = {},
                    onPlayTrack = { _, _ -> },
                    onToggleSelection = {},
                    onStartSelection = {},
                    onVisibleTrackIdsChanged = { visibleReports += it },
                    onScrollPositionChanged = { index, offset ->
                        scrolls += index to offset
                    },
                    bottomContentPadding = 0.dp,
                    favoriteTrackIds = emptySet(),
                    onSetTrackFavorite = { _, _ -> },
                )
            }
        }
        waitForIdle()

        onAllNodes(hasText("3 tracks · Artist")).assertCountEquals(1)
        onNodeWithText("AL").assertIsDisplayed()
        val summary = onNodeWithText("3 tracks · Artist").fetchSemanticsNode().boundsInRoot
        kotlin.test.assertTrue(summary.bottom < 320f, "Keep room for tracks below the cover: $summary")
        onAllNodes(hasText("Now playing")).assertCountEquals(1)
        assertEquals(tracks().map(Track::id), visibleReports.last())
        assertEquals(listOf(0, 0), scrolls.first().toList())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rowDensityUsesRootProjectionWhenDetailContentIsNarrow() =
        runComposeUiTest {
            var desktopDensity by mutableStateOf(true)
            setContent {
                CompositionLocalProvider(
                    LocalHausDesktopDensity provides desktopDensity,
                ) {
                    Box(Modifier.size(672.dp, 520.dp)) {
                        DrillDownView(
                            title = "Album B",
                            summary =
                                LibraryDetailSummary.Album(
                                    trackCount = 1,
                                    artist = "Artist",
                                ),
                            tracks = tracks().take(1),
                            representativeArtworkTrack = null,
                            currentTrackId = null,
                            selectionPage =
                                LibrarySelectionPage.Album("Album B"),
                            selectionModeActive = false,
                            selectedTrackIds = emptySet(),
                            labels = labels(),
                            artworkLoader = { null },
                            onBack = {},
                            onPlayTrack = { _, _ -> },
                            onToggleSelection = {},
                            onStartSelection = {},
                            onVisibleTrackIdsChanged = {},
                            onScrollPositionChanged = { _, _ -> },
                            bottomContentPadding = 0.dp,
                            favoriteTrackIds = emptySet(),
                            onSetTrackFavorite = { _, _ -> },
                        )
                    }
                }
            }
            waitForIdle()

            val desktopRowHeight =
                onNode(hasContentDescription("Two"))
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .height
            desktopDensity = false
            waitForIdle()
            val compactRowHeight =
                onNode(hasContentDescription("Two"))
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .height

            assertTrue(
                desktopRowHeight < compactRowHeight,
                "desktop root density must control rows in a 672dp detail pane; " +
                    "heights were $desktopRowHeight and $compactRowHeight px",
            )
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rowFavoriteControlIsAbsentWhileSelectingInAlbumAndArtistDetails() =
        runComposeUiTest {
            var summary by
                mutableStateOf<LibraryDetailSummary>(
                    LibraryDetailSummary.Album(
                        trackCount = 3,
                        artist = "Artist",
                    ),
                )
            var selectionModeActive by mutableStateOf(false)
            setContent {
                Box(Modifier.size(420.dp, 520.dp)) {
                    DrillDownView(
                        title = "Album B",
                        summary = summary,
                        tracks = tracks(),
                        representativeArtworkTrack = null,
                        currentTrackId = null,
                        selectionPage = LibrarySelectionPage.Album("Album B"),
                        selectionModeActive = selectionModeActive,
                        selectedTrackIds = emptySet(),
                        labels = labels(),
                        artworkLoader = { null },
                        onBack = {},
                        onPlayTrack = { _, _ -> },
                        onToggleSelection = {},
                        onStartSelection = {},
                        onVisibleTrackIdsChanged = {},
                        onScrollPositionChanged = { _, _ -> },
                        bottomContentPadding = 0.dp,
                        favoriteTrackIds = emptySet(),
                        onSetTrackFavorite = { _, _ -> },
                    )
                }
            }
            waitForIdle()

            val uncheckedFavorite =
                hasContentDescription("Add Two to favorites") and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ToggleableState,
                        ToggleableState.Off,
                    )
            onNode(uncheckedFavorite).assertIsDisplayed()

            summary =
                LibraryDetailSummary.Artist(albumCount = 2, trackCount = 3)
            waitForIdle()
            onNode(uncheckedFavorite).assertIsDisplayed()

            selectionModeActive = true
            waitForIdle()
            onAllNodes(hasContentDescription("Add Two to favorites"))
                .assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun unknownAlbumArtistResolvesToLocalizedUnknownArtist() =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(420.dp, 520.dp)) {
                    DrillDownView(
                        title = "Album B",
                        summary =
                            LibraryDetailSummary.Album(
                                trackCount = 2, artist = null),
                        tracks = tracks().take(2),
                        representativeArtworkTrack = null,
                        currentTrackId = null,
                        selectionPage = LibrarySelectionPage.Album("Album B"),
                        selectionModeActive = false,
                        selectedTrackIds = emptySet(),
                        labels = labels(),
                        artworkLoader = { null },
                        onBack = {},
                        onPlayTrack = { _, _ -> },
                        onToggleSelection = {},
                        onStartSelection = {},
                        onVisibleTrackIdsChanged = {},
                        onScrollPositionChanged = { _, _ -> },
                        bottomContentPadding = 0.dp,
                        favoriteTrackIds = emptySet(),
                        onSetTrackFavorite = { _, _ -> },
                    )
                }
            }
            waitForIdle()

            onAllNodes(hasText("2 tracks · Unknown artist"))
                .assertCountEquals(1)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rowDispatchesOrderedPlaybackAndLongPressStartsSelection() =
        runComposeUiTest {
            val plays = mutableListOf<Pair<List<Track>, Track>>()
            val selectionStarts = mutableListOf<String>()
            setContent {
                Box(Modifier.size(420.dp, 520.dp)) {
                    DrillDownView(
                        title = "Album B",
                        summary =
                            LibraryDetailSummary.Album(
                                trackCount = 3, artist = "Artist"),
                        tracks = tracks(),
                        representativeArtworkTrack = null,
                        currentTrackId = null,
                        selectionPage = LibrarySelectionPage.Album("Album B"),
                        selectionModeActive = false,
                        selectedTrackIds = emptySet(),
                        labels = labels(),
                        artworkLoader = { null },
                        onBack = {},
                        onPlayTrack = { ordered, selected ->
                            plays += ordered to selected
                        },
                        onToggleSelection = {},
                        onStartSelection = { selectionStarts += it },
                        onVisibleTrackIdsChanged = {},
                        onScrollPositionChanged = { _, _ -> },
                        bottomContentPadding = 0.dp,
                        favoriteTrackIds = emptySet(),
                        onSetTrackFavorite = { _, _ -> },
                    )
                }
            }
            waitForIdle()

            onAllNodes(hasContentDescription("Two"))[0].performClick()
            waitForIdle()
            assertEquals(tracks(), plays.last().first)
            assertEquals("t-1", plays.last().second.id)

            onAllNodes(hasContentDescription("Two"))[0].performTouchInput {
                longClick()
            }
            waitForIdle()
            assertEquals(listOf("t-1"), selectionStarts)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun selectionModeRoutesClicksToToggleSelectionCallbacks() =
        runComposeUiTest {
            var selectionModeActive by mutableStateOf(false)
            val toggles = mutableListOf<String>()
            setContent {
                Box(Modifier.size(420.dp, 520.dp)) {
                    DrillDownView(
                        title = "Album B",
                        summary =
                            LibraryDetailSummary.Album(
                                trackCount = 3, artist = "Artist"),
                        tracks = tracks(),
                        representativeArtworkTrack = null,
                        currentTrackId = null,
                        selectionPage = LibrarySelectionPage.Album("Album B"),
                        selectionModeActive = selectionModeActive,
                        selectedTrackIds = setOf("t-2"),
                        labels = labels(),
                        artworkLoader = { null },
                        onBack = {},
                        onPlayTrack = { _, _ -> },
                        onToggleSelection = { toggles += it },
                        onStartSelection = {},
                        onVisibleTrackIdsChanged = {},
                        onScrollPositionChanged = { _, _ -> },
                        bottomContentPadding = 0.dp,
                        favoriteTrackIds = emptySet(),
                        onSetTrackFavorite = { _, _ -> },
                    )
                }
            }
            waitForIdle()
            selectionModeActive = true
            waitForIdle()

            onAllNodes(hasContentDescription("Two"))[0].performClick()
            waitForIdle()
            assertEquals(listOf("t-1"), toggles)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun detailPaneTitleAndEdgeBackRemainAvailable() = runComposeUiTest {
        var backCount = 0
        val scrolls = mutableListOf<Pair<Int, Int>>()
        setContent {
            Box(Modifier.size(420.dp, 280.dp)) {
                DrillDownView(
                    title = "Album B",
                    summary =
                        LibraryDetailSummary.Album(
                            trackCount = 12, artist = "Artist"),
                    tracks = twelveTracks(),
                    representativeArtworkTrack = null,
                    currentTrackId = null,
                    selectionPage = LibrarySelectionPage.Album("Album B"),
                    selectionModeActive = false,
                    selectedTrackIds = emptySet(),
                    labels = labels(),
                    artworkLoader = { null },
                    onBack = { backCount += 1 },
                    onPlayTrack = { _, _ -> },
                    onToggleSelection = {},
                    onStartSelection = {},
                    onVisibleTrackIdsChanged = {},
                    onScrollPositionChanged = { index, offset ->
                        scrolls += index to offset
                    },
                    bottomContentPadding = 0.dp,
                    favoriteTrackIds = emptySet(),
                    onSetTrackFavorite = { _, _ -> },
                )
            }
        }
        waitForIdle()

        onNode(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.PaneTitle,
                    "Album B",
                ),
            )
            .assertIsDisplayed()
        onNode(hasScrollToIndexAction()).performTouchInput {
            swipe(
                start = Offset(1f, center.y),
                end = Offset(130f, center.y),
            )
        }
        waitForIdle()
        assertEquals(1, backCount)

        onNode(hasScrollToIndexAction() and hasScrollAction())
            .performScrollToIndex(8)
        waitForIdle()
        assertTrue(scrolls.any { it.first >= 8 })
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun rightEdgeTapReachesContentWhenListFits() = runComposeUiTest {
        var clicks = 0
        setContent {
            val listState = rememberLazyListState()
            Box(Modifier.size(240.dp, 200.dp)) {
                LazyColumn(Modifier.fillMaxSize(), state = listState) {
                    item {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(100.dp)
                                .clickable { clicks++ }
                                .testTag("row"))
                    }
                }
                HausVerticalScrollbar(
                    listState, Modifier.align(Alignment.CenterEnd))
            }
        }

        onNodeWithTag("row").performTouchInput {
            click(Offset(width * 0.97f, center.y))
        }
        runOnIdle { assertEquals(1, clicks) }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun scrollbarReachesBothEndsWithinOneTallItem() = runComposeUiTest {
        lateinit var listState: LazyListState
        setContent {
            listState = rememberLazyListState()
            Box(Modifier.size(240.dp, 200.dp)) {
                LazyColumn(Modifier.fillMaxSize(), state = listState) {
                    item { Box(Modifier.height(500.dp)) }
                }
                HausVerticalScrollbar(
                    listState,
                    Modifier.align(Alignment.CenterEnd).testTag("scrollbar"))
            }
        }

        onNodeWithTag("scrollbar").performTouchInput {
            click(Offset(center.x, height * 0.97f))
        }
        runOnIdle {
            assertTrue(listState.canScrollBackward)
            assertEquals(false, listState.canScrollForward)
        }

        onNodeWithTag("scrollbar").performTouchInput {
            click(Offset(center.x, height * 0.03f))
        }
        runOnIdle {
            assertEquals(0, listState.firstVisibleItemIndex)
            assertEquals(0, listState.firstVisibleItemScrollOffset)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun scrollbarThumbTapKeepsPositionAndShortDragMovesForward() =
        runComposeUiTest {
            lateinit var listState: LazyListState
            setContent {
                listState =
                    rememberLazyListState(
                        initialFirstVisibleItemIndex = 4,
                        initialFirstVisibleItemScrollOffset =
                            with(LocalDensity.current) {
                                30.dp.roundToPx()
                            },
                    )
                Box(Modifier.size(240.dp, 400.dp)) {
                    LazyColumn(Modifier.fillMaxSize(), state = listState) {
                        items(10) { Box(Modifier.height(100.dp)) }
                    }
                    HausVerticalScrollbar(
                        listState,
                        Modifier.align(Alignment.CenterEnd)
                            .testTag("scrollbar"))
                }
            }
            val initialOffset = runOnIdle {
                listState.firstVisibleItemScrollOffset
            }

            onNodeWithTag("scrollbar").performTouchInput {
                click(Offset(center.x, height * 0.65f))
            }
            runOnIdle {
                assertEquals(4, listState.firstVisibleItemIndex)
                assertEquals(
                    initialOffset, listState.firstVisibleItemScrollOffset)
            }

            onNodeWithTag("scrollbar").performTouchInput {
                swipe(
                    Offset(center.x, height * 0.65f),
                    Offset(center.x, height * 0.73f))
            }
            runOnIdle {
                assertEquals(4, listState.firstVisibleItemIndex)
                assertTrue(
                    listState.firstVisibleItemScrollOffset > initialOffset)
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun albumReconcilePayloadKeepsEveryPageTrackAfterScrolling() =
        runComposeUiTest {
            val visibleReports = mutableListOf<List<String>>()
            setContent {
                Box(Modifier.size(420.dp, 520.dp)) {
                    DrillDownView(
                        title = "Album B",
                        summary =
                            LibraryDetailSummary.Album(
                                trackCount = 40, artist = "Artist"),
                        tracks = fortyTracks(),
                        representativeArtworkTrack = null,
                        currentTrackId = null,
                        selectionPage = LibrarySelectionPage.Album("Album B"),
                        selectionModeActive = false,
                        selectedTrackIds = emptySet(),
                        labels = labels(),
                        artworkLoader = { null },
                        onBack = {},
                        onPlayTrack = { _, _ -> },
                        onToggleSelection = {},
                        onStartSelection = {},
                        onVisibleTrackIdsChanged = { visibleReports += it },
                        onScrollPositionChanged = { _, _ -> },
                        bottomContentPadding = 0.dp,
                        favoriteTrackIds = emptySet(),
                        onSetTrackFavorite = { _, _ -> },
                    )
                }
            }
            waitForIdle()

            onNode(hasScrollToIndexAction()).performScrollToIndex(35)
            waitForIdle()
            assertEquals(fortyTracks().map(Track::id), visibleReports.last())
        }

    private fun fortyTracks(): List<Track> =
        List(40) { index ->
            track(
                "t-${index + 1}",
                "Track ${index + 1}",
                "Album B",
                "Artist",
                number = index + 1)
        }

    private fun twelveTracks(): List<Track> =
        List(12) { index ->
            track(
                "t-${index + 1}",
                "Track ${index + 1}",
                "Album B",
                "Artist",
                number = index + 1)
        }

    private fun tracks(): List<Track> =
        listOf(
            track("t-1", "Two", "Album B", "Artist", number = 2),
            track("t-2", "One", "Album B", "Artist", number = 1),
            track("t-3", "Solo", "Album B", "Soloist", number = 3),
        )

    private fun track(
        id: String,
        title: String,
        album: String,
        artist: String,
        number: Int,
    ): Track =
        Track(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationSeconds = 100,
            accent = TrackAccent(0xFF111111, 0xFF222222),
            source = AudioSource.FilePath("$id.mp3"),
            trackNumber = number,
            discNumber = 1,
        )

    @Composable
    private fun labels(): LibrarySharedLabels =
        LibrarySharedLabels(
            addMusicFolder = "Add music folder",
            folderPickerUnavailable = "Folder picker unavailable",
            clearLibrary = "Clear library",
            cancel = "Cancel",
            albumArt = "Album art",
            albumArtwork = "Album artwork",
            nowPlayingBadge = "Now playing",
            selectTrack = { title -> "Select $title" },
            trackArtistAlbum = { artist, album -> "$artist · $album" },
        )
}
