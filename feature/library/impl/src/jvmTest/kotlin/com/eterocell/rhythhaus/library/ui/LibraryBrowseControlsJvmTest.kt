package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.TrackAccent
import com.eterocell.rhythhaus.library.PlatformFolderPickerLauncher
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LibraryBrowseControlsJvmTest {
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
    fun compactModesReflowAtDoubleTextScale() = runComposeUiTest {
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, 2f),
            ) {
                Box(Modifier.size(288.dp, 180.dp)) {
                    BrowseModePicker(BrowseMode.Albums, compact = true, onModeChange = {})
                }
            }
        }
        val album = onNode(hasContentDescription("Albums")).fetchSemanticsNode().boundsInRoot
        val artist = onNode(hasContentDescription("Artists")).fetchSemanticsNode().boundsInRoot
        kotlin.test.assertTrue(artist.top >= album.bottom && album.width >= 130f)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun controlsExposeEverySortChoiceAndDirection() = runComposeUiTest {
        val sortChanges = mutableListOf<LibrarySort>()
        val directionChanges = mutableListOf<LibrarySortDirection>()
        setContent {
            Box(Modifier.size(1_200.dp, 1_200.dp)) {
                LibraryBrowseControls(
                    query = LibraryBrowseQuery(),
                    browseMode = BrowseMode.Songs,
                    sourceOptions =
                        listOf(
                            LibraryBrowseSourceOption(
                                id = "source-a",
                                displayName = "Library A",
                            ),
                        ),
                    onSortChange = sortChanges::add,
                    onSortDirectionChange = directionChanges::add,
                    onFavoriteOnlyChange = {},
                    onArtworkOnlyChange = {},
                    onSourceIdChange = {},
                )
            }
        }
        waitForIdle()
        onNodeWithTag("browse-controls-sort").assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-controls-direction").assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-controls-filters").assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-controls-source").assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-controls-sort").performClick()
        waitForIdle()

        listOf(
                "Title",
                "Artist",
                "Album",
                "Added",
                "Modified",
                "Play count",
                "Favorite",
            )
            .forEach { label ->
                onNode(hasText(label, substring = false)).assertIsDisplayed()
            }
        onNode(hasText("Artist", substring = false)).performClick()
        waitForIdle()
        onNodeWithTag("browse-controls-direction").performClick()
        waitForIdle()
        onNode(
                hasText("Ascending", substring = false) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.Selected,
                        true,
                    ),
            )
            .assertIsDisplayed()
        onNode(
                hasText("Descending", substring = false) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.Selected,
                        false,
                    ),
            )
            .assertIsDisplayed()
        onNode(hasText("Descending", substring = false)).performClick()
        waitForIdle()
        assertEquals(listOf(LibrarySort.Artist), sortChanges)
        assertEquals(
            listOf(LibrarySortDirection.Descending),
            directionChanges,
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun recentDefaultDoesNotAnnounceTitleAscendingAsActive() =
        runComposeUiTest {
            var query by mutableStateOf(LibraryBrowseQuery())
            setContent {
                Box(Modifier.size(1_200.dp, 1_200.dp)) {
                    LibraryBrowseControls(
                        query = query,
                        browseMode = BrowseMode.RecentlyPlayed,
                        sourceOptions = emptyList(),
                        onSortChange = {
                            query = query.copy(sort = it, sortExplicit = true)
                        },
                        onSortDirectionChange = {
                            query =
                                query.copy(direction = it, sortExplicit = true)
                        },
                        onFavoriteOnlyChange = {},
                        onArtworkOnlyChange = {},
                        onSourceIdChange = {},
                    )
                }
            }
            waitForIdle()
            val title = hasText("Title", substring = false)
            val ascending = hasText("Ascending", substring = false)
            onNodeWithTag("browse-controls-sort").performClick()
            waitForIdle()
            onNode(
                    title and
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.Selected, false))
                .assertIsDisplayed()
            onNodeWithTag("browse-controls-sort").performClick()
            waitForIdle()
            onNodeWithTag("browse-controls-direction").performClick()
            waitForIdle()
            onNode(
                    ascending and
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.Selected, false))
                .assertIsDisplayed()
            onNodeWithTag("browse-controls-direction").performClick()
            waitForIdle()
            onNodeWithTag("browse-controls-sort").performClick()
            waitForIdle()
            onNode(title).performClick()
            waitForIdle()
            onNodeWithTag("browse-controls-sort").performClick()
            waitForIdle()
            onNode(
                    title and
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.Selected, true))
                .assertIsDisplayed()
            onNodeWithTag("browse-controls-sort").performClick()
            waitForIdle()
            onNodeWithTag("browse-controls-direction").performClick()
            waitForIdle()
            onNode(
                    ascending and
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.Selected, true))
                .assertIsDisplayed()
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun filterTogglesExposeCheckedStateAndCanBeCleared() = runComposeUiTest {
        val favoriteChanges = mutableListOf<Boolean>()
        val artworkChanges = mutableListOf<Boolean>()
        var query by mutableStateOf(LibraryBrowseQuery())
        setContent {
            Box(Modifier.size(1_200.dp, 1_200.dp)) {
                LibraryBrowseControls(
                    query = query,
                    browseMode = BrowseMode.Songs,
                    sourceOptions =
                        listOf(
                            LibraryBrowseSourceOption(
                                id = "source-a",
                                displayName = "Library A",
                            ),
                        ),
                    onSortChange = {},
                    onSortDirectionChange = {},
                    onFavoriteOnlyChange = { enabled ->
                        favoriteChanges += enabled
                        query = query.copy(favoriteOnly = enabled)
                    },
                    onArtworkOnlyChange = { enabled ->
                        artworkChanges += enabled
                        query = query.copy(artworkOnly = enabled)
                    },
                    onSourceIdChange = {},
                )
            }
        }
        waitForIdle()
        onNodeWithTag("browse-controls-filters").performClick()
        waitForIdle()
        onNodeWithTag("browse-filter-favorite").assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-filter-artwork").assertHeightIsAtLeast(48.dp)

        val favoriteOff =
            hasText("Favorites only", substring = false) and
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ToggleableState,
                    ToggleableState.Off,
                ) and
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Not selected",
                )
        val artworkOff =
            hasText("Artwork only", substring = false) and
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ToggleableState,
                    ToggleableState.Off,
                ) and
                SemanticsMatcher.expectValue(
                    SemanticsProperties.StateDescription,
                    "Not selected",
                )
        onNode(favoriteOff).performClick()
        onNode(artworkOff).performClick()
        waitForIdle()

        onNode(
                hasText("Favorites only", substring = false) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ToggleableState,
                        ToggleableState.On,
                    ),
            )
            .assertIsDisplayed()

        onNodeWithTag("browse-filter-remove-favorite")
            .assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-filter-remove-artwork")
            .assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-filter-clear-all").assertHeightIsAtLeast(48.dp)
        onNode(
                hasText("Artwork only", substring = false) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ToggleableState,
                        ToggleableState.On,
                    ),
            )
            .assertIsDisplayed()

        onNode(hasText("Favorites only", substring = false)).performClick()
        onNode(hasText("Artwork only", substring = false)).performClick()
        waitForIdle()
        assertEquals(listOf(true, false), favoriteChanges)
        assertEquals(listOf(true, false), artworkChanges)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun activeFilterRemovalAndClearAllMeetTouchTargets() = runComposeUiTest {
        var query by
            mutableStateOf(
                LibraryBrowseQuery(
                    favoriteOnly = true,
                    artworkOnly = true,
                    sourceId = "source-a",
                ),
            )
        setContent {
            Box(Modifier.size(1_200.dp, 800.dp)) {
                LibraryBrowseControls(
                    query = query,
                    browseMode = BrowseMode.Songs,
                    sourceOptions =
                        listOf(
                            LibraryBrowseSourceOption(
                                id = "source-a",
                                displayName = "Library A",
                            ),
                        ),
                    onSortChange = {},
                    onSortDirectionChange = {},
                    onFavoriteOnlyChange = {
                        query = query.copy(favoriteOnly = it)
                    },
                    onArtworkOnlyChange = {
                        query = query.copy(artworkOnly = it)
                    },
                    onSourceIdChange = {
                        query = query.copy(sourceId = it)
                    },
                )
            }
        }
        waitForIdle()

        onNodeWithTag("browse-filter-remove-favorite")
            .assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-filter-remove-artwork")
            .assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-filter-remove-source")
            .assertHeightIsAtLeast(48.dp)
        onNodeWithTag("browse-filter-clear-all")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        waitForIdle()
        assertEquals(LibraryBrowseQuery(), query)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun sourceChoicesUseDisplayNames() = runComposeUiTest {
        val sourceChanges = mutableListOf<String?>()
        var query by mutableStateOf(LibraryBrowseQuery(sourceId = "source-a"))
        setContent {
            Box(Modifier.size(1_200.dp, 1_200.dp)) {
                LibraryBrowseControls(
                    query = query,
                    browseMode = BrowseMode.Songs,
                    sourceOptions =
                        listOf(
                            LibraryBrowseSourceOption(
                                id = "source-a",
                                displayName = "Listening room",
                            ),
                            LibraryBrowseSourceOption(
                                id = "source-b",
                                displayName = "Archive",
                            ),
                        ),
                    onSortChange = {},
                    onSortDirectionChange = {},
                    onFavoriteOnlyChange = {},
                    onArtworkOnlyChange = {},
                    onSourceIdChange = { sourceId ->
                        sourceChanges += sourceId
                        query = query.copy(sourceId = sourceId)
                    },
                )
            }
        }
        waitForIdle()
        onNodeWithTag("browse-controls-source").performClick()
        waitForIdle()

        onNode(
                hasText("Listening room", substring = false) and
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.Selected,
                        true,
                    ),
            )
            .assertIsDisplayed()
        onAllNodes(hasText("source-a", substring = false)).assertCountEquals(0)
        onNode(hasText("Archive", substring = false)).performClick()
        waitForIdle()
        onNodeWithTag("browse-controls-source").performClick()
        waitForIdle()
        onNode(hasText("All sources", substring = false)).performClick()
        waitForIdle()
        assertEquals(listOf("source-b", null), sourceChanges)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun staleSourceSelectionFallsBackToUnavailableSource() = runComposeUiTest {
        val staleSourceChanges = mutableListOf<String?>()
        var staleQuery by
            mutableStateOf(LibraryBrowseQuery(sourceId = "removed"))
        setContent {
            Box(Modifier.size(1_200.dp, 260.dp)) {
                LibraryBrowseControls(
                    query = staleQuery,
                    browseMode = BrowseMode.Songs,
                    sourceOptions = emptyList(),
                    onSortChange = {},
                    onSortDirectionChange = {},
                    onFavoriteOnlyChange = {},
                    onArtworkOnlyChange = {},
                    onSourceIdChange = { sourceId ->
                        staleSourceChanges += sourceId
                        staleQuery = staleQuery.copy(sourceId = sourceId)
                    },
                )
            }
        }
        waitForIdle()
        onNode(
                hasContentDescription(
                    "Source: Unavailable source",
                    substring = false,
                ),
            )
            .assertIsDisplayed()
        onNode(hasText("Unavailable source", substring = true))
            .assertIsDisplayed()
        onAllNodes(
                hasContentDescription("Source: All sources", substring = false))
            .assertCountEquals(0)
        onAllNodes(hasText("All sources", substring = false))
            .assertCountEquals(0)
        onNodeWithTag("browse-controls-source").performClick()
        waitForIdle()
        onNode(hasText("All sources", substring = false)).performClick()
        waitForIdle()
        assertEquals(listOf<String?>(null), staleSourceChanges)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun controlsProvideFortyEightDpMinimumTouchTargets() = runComposeUiTest {
        setContent {
            Box(Modifier.size(420.dp, 900.dp)) {
                LibraryBrowseControls(
                    query = LibraryBrowseQuery(),
                    browseMode = BrowseMode.Songs,
                    sourceOptions =
                        listOf(
                            LibraryBrowseSourceOption(
                                id = "source-a",
                                displayName = "Long-form listening archive",
                            ),
                        ),
                    onSortChange = {},
                    onSortDirectionChange = {},
                    onFavoriteOnlyChange = {},
                    onArtworkOnlyChange = {},
                    onSourceIdChange = {},
                )
            }
        }
        waitForIdle()
        onNodeWithTag("browse-controls-direction").assertDoesNotExist()
        onNodeWithTag("browse-controls-source").assertDoesNotExist()
        listOf("browse-controls-sort", "browse-controls-filters")
            .forEach { tag ->
                val control = onNodeWithTag(tag).fetchSemanticsNode()
                val minimumHeight =
                    48.dp.value * control.layoutInfo.density.density
                assertTrue(
                    control.boundsInRoot.height >= minimumHeight,
                    "$tag target must be at least 48dp tall",
                )
            }
        onNodeWithTag("browse-controls-filters").performClick()
        waitForIdle()

        val favoriteControl =
            onNode(hasContentDescription("Favorites only")).fetchSemanticsNode()
        val minimumHeight =
            48.dp.value * favoriteControl.layoutInfo.density.density
        assertTrue(
            favoriteControl.boundsInRoot.height >= minimumHeight,
            "favorites-only target must be at least 48dp tall",
        )
        onNode(hasText("Long-form listening archive", substring = false))
            .assertIsDisplayed()
            .performClick()
        onNodeWithTag("browse-controls-sort").performClick()
        onNodeWithTag("browse-direction-descending").performClick()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun compactSecondaryChooserAnnouncesItsActiveMode() = runComposeUiTest {
        var browseMode by mutableStateOf(BrowseMode.Favorites)
        setContent {
            Box(Modifier.size(420.dp, 80.dp)) {
                BrowseModePicker(
                    browseMode = browseMode,
                    compact = true,
                    onModeChange = {},
                )
            }
        }
        listOf(
                BrowseMode.Favorites to "Favorites",
                BrowseMode.RecentlyPlayed to "Recently played",
                BrowseMode.RecentlyAdded to "Recently added",
            )
            .forEach { (mode, activeModeLabel) ->
                browseMode = mode
                waitForIdle()
                onNodeWithTag("library-secondary-browse-menu")
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.ContentDescription,
                            listOf("More library views"),
                        ),
                    )
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.Selected,
                            true,
                        ),
                    )
                    .assert(
                        SemanticsMatcher.expectValue(
                            SemanticsProperties.StateDescription,
                            activeModeLabel,
                        ),
                    )
            }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun groupedModesHideFlatBrowseControls() {
        listOf(BrowseMode.Albums, BrowseMode.Artists).forEach { browseMode ->
            runComposeUiTest {
                setContent {
                    Box(Modifier.size(420.dp, 900.dp)) {
                        LibraryHomeContent(
                            onSelectRange = {},
                            tracks = listOf(testTrack()),
                            browseMode = browseMode,
                            playHistory = emptyMap(),
                            createdAtByTrackId = emptyMap(),
                            folderPickerLauncher = AvailablePicker,
                            sourcePickerActionVisible = false,
                            importMessage = null,
                            scanProgress = null,
                            mutationsEnabled = true,
                            currentTrackId = null,
                            selectionModeActive = false,
                            selectedTrackIds = emptySet(),
                            labels = testLabels(),
                            homeBackdrop = null,
                            artworkLoader = { null },
                            onBrowseModeChange = {},
                            onClearLibrary = {},
                            onCancelScan = {},
                            onOpenAlbum = {},
                            onOpenArtist = {},
                            onPlayTrack = { _, _ -> },
                            onToggleSelection = {},
                            onStartSelection = {},
                            onVisibleTrackIdsChanged = {},
                            onScrollPositionChanged = { _, _ -> },
                            bottomContentPadding = 0.dp,
                            favoriteTrackIds = emptySet(),
                            artworkTrackIds = emptySet(),
                            onSetTrackFavorite = { _, _ -> },
                            browseQuery =
                                LibraryBrowseQuery(
                                    favoriteOnly = true,
                                    sourceId = "source-a",
                                ),
                            sourceIdByTrackId = mapOf("track" to "source-a"),
                            sourceOptions =
                                listOf(
                                    LibraryBrowseSourceOption(
                                        id = "source-a",
                                        displayName = "Listening room",
                                    ),
                                ),
                            modifiedAtByTrackId = emptyMap(),
                            onBrowseSortChange = {},
                            onBrowseSortDirectionChange = {},
                            onBrowseFavoriteOnlyChange = {},
                            onBrowseArtworkOnlyChange = {},
                            onBrowseSourceIdChange = {},
                        )
                    }
                }
                waitForIdle()

                listOf(
                        "browse-controls-sort",
                        "browse-controls-direction",
                        "browse-controls-filters",
                        "browse-controls-source",
                    )
                    .forEach { onNodeWithTag(it).assertDoesNotExist() }
            }
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun filteredEmptyHomeIsPassiveEvenWhenImportWouldOtherwiseBeShown() =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(420.dp, 900.dp)) {
                    LibraryHomeContent(
                        onSelectRange = {},
                        tracks = listOf(testTrack()),
                        browseMode = BrowseMode.Songs,
                        playHistory = emptyMap(),
                        createdAtByTrackId = emptyMap(),
                        folderPickerLauncher = AvailablePicker,
                        sourcePickerActionVisible = true,
                        importMessage = null,
                        scanProgress = null,
                        mutationsEnabled = true,
                        currentTrackId = null,
                        selectionModeActive = false,
                        selectedTrackIds = emptySet(),
                        labels = testLabels(),
                        homeBackdrop = null,
                        artworkLoader = { null },
                        onBrowseModeChange = {},
                        onClearLibrary = {},
                        onCancelScan = {},
                        onOpenAlbum = {},
                        onOpenArtist = {},
                        onPlayTrack = { _, _ -> },
                        onToggleSelection = {},
                        onStartSelection = {},
                        onVisibleTrackIdsChanged = {},
                        onScrollPositionChanged = { _, _ -> },
                        bottomContentPadding = 0.dp,
                        favoriteTrackIds = emptySet(),
                        artworkTrackIds = emptySet(),
                        onSetTrackFavorite = { _, _ -> },
                        browseQuery = LibraryBrowseQuery(favoriteOnly = true),
                        sourceIdByTrackId = mapOf("track" to "source-a"),
                        sourceOptions =
                            listOf(
                                LibraryBrowseSourceOption(
                                    id = "source-a",
                                    displayName = "Listening room",
                                ),
                            ),
                        modifiedAtByTrackId = emptyMap(),
                        onBrowseSortChange = {},
                        onBrowseSortDirectionChange = {},
                        onBrowseFavoriteOnlyChange = {},
                        onBrowseArtworkOnlyChange = {},
                        onBrowseSourceIdChange = {},
                    )
                }
            }
            waitForIdle()

            onNode(
                    hasText(
                        "No tracks match the current filters.",
                        substring = false))
                .assertExists()
            onNodeWithTag("browse-filter-clear-all").assertIsDisplayed()
            onAllNodes(hasText("Add music folder", substring = false))
                .assertCountEquals(0)
            onAllNodes(hasText("Clear library", substring = false))
                .assertCountEquals(0)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun activeFiltersCanBeRemovedIndividuallyOrClearedWithoutChangingSort() =
        runComposeUiTest {
            val original =
                LibraryBrowseQuery(
                    favoriteOnly = true,
                    artworkOnly = true,
                    sourceId = "source-a",
                )
            var query by mutableStateOf(original)
            setContent {
                Box(Modifier.size(600.dp, 900.dp)) {
                    LibraryBrowseControls(
                        query = query,
                        browseMode = BrowseMode.Songs,
                        sourceOptions =
                            listOf(
                                LibraryBrowseSourceOption(
                                    "source-a", "Listening room")),
                        onSortChange = { query = query.copy(sort = it) },
                        onSortDirectionChange = {
                            query = query.copy(direction = it)
                        },
                        onFavoriteOnlyChange = {
                            query = query.copy(favoriteOnly = it)
                        },
                        onArtworkOnlyChange = {
                            query = query.copy(artworkOnly = it)
                        },
                        onSourceIdChange = {
                            query = query.copy(sourceId = it)
                        },
                    )
                }
            }
            waitForIdle()

            onNodeWithTag("browse-filter-remove-favorite").performClick()
            waitForIdle()
            assertEquals(false, query.favoriteOnly)
            assertEquals(true, query.artworkOnly)
            assertEquals("source-a", query.sourceId)

            onNodeWithTag("browse-filter-remove-artwork").performClick()
            waitForIdle()
            assertEquals(false, query.artworkOnly)
            assertEquals("source-a", query.sourceId)

            onNodeWithTag("browse-filter-remove-source").performClick()
            waitForIdle()
            assertEquals(null, query.sourceId)

            query = original
            waitForIdle()
            onNodeWithTag("browse-filter-clear-all").performClick()
            waitForIdle()
            assertEquals(
                original.copy(
                    favoriteOnly = false, artworkOnly = false, sourceId = null),
                query)
        }

    @Test
    fun controlResourcesHaveEnglishAndSimplifiedChineseCopy() {
        val root = repositoryRoot()
        val english = resourceCatalog(root, "values/strings.xml")
        val chinese = resourceCatalog(root, "values-zh/strings.xml")
        val keys =
            listOf(
                "browse_controls_heading",
                "browse_sort_title",
                "browse_sort_artist",
                "browse_sort_album",
                "browse_sort_added",
                "browse_sort_modified",
                "browse_sort_play_count",
                "browse_sort_favorite",
                "browse_sort_ascending",
                "browse_sort_descending",
                "browse_filter_favorite",
                "browse_filter_artwork",
                "browse_filter_all_sources",
                "filtered_empty",
                "scan_summary_format",
            )
        keys.forEach { key ->
            val en = english[key]
            val zh = chinese[key]
            assertTrue(en != null && en.isNotBlank(), "missing EN $key")
            assertTrue(zh != null && zh.isNotBlank(), "missing ZH $key")
        }
        assertEquals(
            "Sort and filter", english.getValue("browse_controls_heading"))
        assertEquals("排序和筛选", chinese.getValue("browse_controls_heading"))
        assertEquals(
            "No tracks match the current filters.",
            english.getValue("filtered_empty"),
        )
        assertEquals("没有符合当前筛选条件的曲目。", chinese.getValue("filtered_empty"))
        assertTrue(
            chinese.getValue("scan_summary_format").contains("跳过 %5\$d 个文件"))
    }

    private fun repositoryRoot(): File {
        var directory = File(System.getProperty("user.dir")).absoluteFile
        while (!File(directory, "settings.gradle.kts").isFile) {
            directory =
                directory.parentFile
                    ?: error("Could not find repository settings.gradle.kts")
        }
        return directory
    }

    private fun resourceCatalog(
        root: File,
        localeDirectory: String
    ): Map<String, String> {
        val file =
            File(
                root,
                "feature/library/impl/src/commonMain/composeResources/$localeDirectory",
            )
        val strings =
            DocumentBuilderFactory.newInstance()
                .apply {
                    setFeature(
                        "http://apache.org/xml/features/disallow-doctype-decl",
                        true)
                }
                .newDocumentBuilder()
                .parse(file)
                .getElementsByTagName("string")
        return buildMap {
            for (index in 0 until strings.length) {
                val element = strings.item(index)
                put(
                    element.attributes.getNamedItem("name").nodeValue,
                    element.textContent)
            }
        }
    }

    private fun testTrack(): Track =
        Track(
            id = "track",
            title = "Track",
            artist = "Artist",
            album = "Album",
            durationSeconds = 100,
            accent = TrackAccent(0xFF111111, 0xFF222222),
            source = AudioSource.FilePath("track.mp3"),
        )

    @Composable
    private fun testLabels(): LibrarySharedLabels =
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

    private object AvailablePicker : PlatformFolderPickerLauncher {
        override val isAvailable: Boolean = true
        override val supportsAdditionalSources: Boolean = true

        override fun launch() = Unit
    }
}
