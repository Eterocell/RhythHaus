package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.FakePlaybackEngine
import com.eterocell.rhythhaus.LibrarySnapshot
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.PlaybackStatus
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.library.LibraryDatabase
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibrarySourceAccessStatus
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlatformFolderPickerLauncher
import com.eterocell.rhythhaus.library.PlaylistEntry
import com.eterocell.rhythhaus.library.PlaylistImportMutation
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.libraryImplementationModule
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupUiState
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.collections.AbstractList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.koin.core.KoinApplication
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.koinApplication
import org.koin.dsl.module

private const val SearchArtworkSlotTag = "search-artwork-slot"
private const val SearchNeutralArtworkTag = "search-neutral-artwork"

class SearchRouteAdapterJvmTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun orderedQueueAndSelectedTrackUseRealPlaybackSelection() {
        val controller = PlaybackController(FakePlaybackEngine())
        val results = listOf(track("first"), track("second"), track("first"))

        playSearchTrack(controller, results, results[1]) {}

        assertEquals(
            listOf("first", "second", "first"),
            controller.state.value.queue.map { it.track.id })
        assertEquals("second", controller.state.value.currentTrack?.id)
    }

    @Test
    fun currentTrackRestartsBeforeDismissal() {
        val controller = PlaybackController(FakePlaybackEngine())
        val selected = track("current")
        playSearchTrack(controller, listOf(selected), selected) {}
        controller.seekTo(42)
        var positionAtDismiss = -1L

        playSearchTrack(controller, listOf(selected), selected) {
            positionAtDismiss = controller.state.value.positionMillis
        }

        assertEquals(0L, positionAtDismiss)
    }

    @Test
    fun dismissesOnlyAfterSuccessfulSelection() {
        val controller = PlaybackController(FakePlaybackEngine())
        var dismisses = 0

        playSearchTrack(controller, listOf(track("one")), track("one")) {
            dismisses++
        }

        assertEquals(1, dismisses)
        assertEquals("one", controller.state.value.currentTrack?.id)
    }

    @Test
    fun sentinelFailurePropagatesAndDoesNotDismiss() {
        val sentinel = IllegalStateException("search mapping sentinel")
        val failingOrderedResults =
            object : AbstractList<LibraryTrack>() {
                override val size: Int = 1

                override fun get(index: Int): LibraryTrack {
                    check(index == 0)
                    throw sentinel
                }
            }
        var dismisses = 0
        val thrown = runCatching {
            playSearchTrack(
                PlaybackController(FakePlaybackEngine()),
                failingOrderedResults,
                track("selected")) {
                    dismisses++
                }
        }
            .exceptionOrNull()

        assertSame(sentinel, thrown)
        assertEquals(0, dismisses)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun sharedLabelsUseStructuredFormatting() = runComposeUiTest {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
        try {
            setContent { searchOverlay(TrackSelectionState(), mutableListOf()) }
            onNode(hasSetTextAction()).performTextInput("selected")
            waitForIdle()

            onNode(searchRow("song selected"), useUnmergedTree = true)
                .assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ContentDescription,
                        listOf("song selected"),
                    ),
                )
                .assert(
                    SemanticsMatcher(
                        "Search retains a separately localized Select action") {
                            it.config
                                .getOrNull(SemanticsActions.OnLongClick)
                                ?.label == "选择曲目 song selected"
                        },
                )
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun namedSearchMenuStartsSelectionWithoutPlayback() = runComposeUiTest {
        val selectionActions = mutableListOf<TrackSelectionAction>()
        val controller = PlaybackController(FakePlaybackEngine())
        setContent {
            searchOverlay(
                TrackSelectionState(),
                selectionActions,
                tracks = listOf(track("selected")),
                playbackController = controller,
            )
        }
        onNode(hasSetTextAction()).performTextInput("song selected")
        waitForIdle()

        onNodeWithTag("search-result-more-actions").performClick()
        onNodeWithTag("search-result-select").performClick()
        waitForIdle()

        assertEquals(
            TrackSelectionAction.Start(
                TrackSelectionPageKey.Search, "selected"),
            selectionActions.last(),
        )
        assertEquals(null, controller.state.value.currentTrack)
        onNode(hasSetTextAction()).assertTextContains("song selected")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun searchFavoriteUsesTheAuthoritativeStateAndOnlyFormatsKnownDuration() =
        runComposeUiTest {
            val favoriteIds = mutableStateOf(emptySet<String>())
            val requests = mutableListOf<Pair<String, Boolean>>()
            setContent {
                searchOverlay(
                    TrackSelectionState(),
                    mutableListOf(),
                    tracks =
                        listOf(
                            track("selected")
                                .copy(
                                    title = "song selected",
                                    durationMillis = 74_000L),
                            track("unknown")
                                .copy(
                                    title = "song unknown",
                                    durationMillis = null)),
                    favoriteTrackIds = favoriteIds.value,
                    onSetFavorite = { id, desired ->
                        requests += id to desired
                    },
                )
            }
            onNode(hasSetTextAction()).performTextInput("song")
            waitForIdle()
            onNodeWithText("1:14", useUnmergedTree = true).assertExists()
            onNodeWithText("0:00", useUnmergedTree = true).assertDoesNotExist()
            val add =
                onNodeWithTag(
                    "search-favorite-selected", useUnmergedTree = true)
            add.performClick()
            assertEquals(listOf("selected" to true), requests)
            add.assertExists()
            favoriteIds.value = setOf("selected")
            add.assertIsOn().performClick()
            assertEquals(
                listOf("selected" to true, "selected" to false), requests)
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun compactIndicatorAppearsOnlyForPlayingResult() = runComposeUiTest {
        val playbackState = mutableStateOf(playingState("selected"))
        setContent {
            searchOverlay(
                TrackSelectionState(),
                mutableListOf(),
                playbackState = playbackState.value)
        }
        onNode(hasSetTextAction()).performTextInput("selected")
        waitForIdle()
        onNodeWithTag("shared-search-equalizer", useUnmergedTree = true)
            .assertWidthIsEqualTo(24.dp)
            .assertHeightIsEqualTo(24.dp)

        playbackState.value =
            playbackState.value.copy(status = PlaybackStatus.Paused)
        waitForIdle()
        onNodeWithTag("shared-search-equalizer", useUnmergedTree = true)
            .assertDoesNotExist()

        playbackState.value = playingState("not-a-search-result")
        waitForIdle()
        onNodeWithTag("shared-search-equalizer", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun blankSearchOffersOnlyAccessibleHistoryOrExplicitImport() = runComposeUiTest {
        val source = LibrarySource("source", LibraryPlatformKind.JvmFolder, "Local", "folder", 1)
        val rows = mutableStateOf(listOf(track("old"), track("new"), track("other")))
        val sources = mutableStateOf(listOf(source))
        val routes = mutableListOf<LibraryRoute>()
        val history = listOf("old", "new", "deleted").mapIndexed { index, id ->
            TrackPlayHistory(id, 1, index.toLong())
        }.associateBy { it.trackId }
        setContent {
            searchOverlay(TrackSelectionState(), mutableListOf(), tracks = rows.value,
                navigate = { routes += it }, history = history, sources = sources.value)
        }
        val newest = onNode(searchRow("song new"), useUnmergedTree = true).fetchSemanticsNode()
        val oldest = onNode(searchRow("song old"), useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(newest.boundsInRoot.top < oldest.boundsInRoot.top)
        onNode(searchRow("song other"), useUnmergedTree = true).assertDoesNotExist()
        sources.value = listOf(source.copy(accessStatus = LibrarySourceAccessStatus.LostAccess))
        onNode(searchRow("song new"), useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag("search-import").assertDoesNotExist()
        rows.value = emptyList()
        onNodeWithTag("search-import").performClick()
        assertEquals(listOf<LibraryRoute>(LibraryRoute.Settings), routes)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun matchingAlbumsRetainDistinctArtistsAndNavigateWithoutPlaying() = runComposeUiTest {
        val routes = mutableListOf<LibraryRoute>()
        val controller = PlaybackController(FakePlaybackEngine())
        val rows = listOf(track("a"), track("b").copy(albumArtist = "Band"), track("c"))
        setContent {
            searchOverlay(TrackSelectionState(), mutableListOf(), tracks = rows,
                playbackController = controller, navigate = { routes += it })
        }
        val field = onNode(hasSetTextAction())
        field.performTextInput("Album")
        onNodeWithTag("search-album:Album:Band").performClick()
        onNodeWithTag("search-album:Album:Artist").performClick()
        field.performTextReplacement("Artist")
        onNodeWithTag("search-artist:Artist").performClick()
        assertEquals(listOf(LibraryRoute.AlbumDetail("Album", "Band"),
            LibraryRoute.AlbumDetail("Album", "Artist"), LibraryRoute.ArtistDetail("Artist")), routes)
        assertTrue(controller.state.value.queue.isEmpty())
        controller.release()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun restoredSearchKeepsItsAnchorUntilAnEffectiveEdit() = runComposeUiTest {
        val present = mutableStateOf(true)
        val tracks = mutableStateOf(searchTracks())
        val scrolls = mutableListOf<LibraryScrollPosition>()
        val controller = PlaybackController(FakePlaybackEngine())
        setContent {
            val holder = rememberSaveableStateHolder()
            if (present.value) holder.SaveableStateProvider("search") {
                searchOverlay(TrackSelectionState(), mutableListOf(), scrolls,
                    tracks = tracks.value, playbackController = controller)
            }
        }
        val field = onNode(hasSetTextAction())
        field.performTextInput("song")
        onNode(hasScrollToIndexAction()).performScrollToIndex(18)
        runOnIdle { present.value = false }
        runOnIdle { scrolls.clear(); present.value = true }
        waitForIdle()
        assertEquals(LibraryScrollPosition(18, 0), scrolls.last())
        runOnIdle { tracks.value = tracks.value + track("added") }
        waitForIdle()
        assertEquals(LibraryScrollPosition(18, 0), scrolls.last())
        field.performTextReplacement("duplicate")
        waitForIdle()
        assertEquals(LibraryScrollPosition(0, 0), scrolls.last())
        controller.release()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun adaptsSelectionAndScrollFromProductionSearchContent() =
        runComposeUiTest {
            val selectionActions = mutableListOf<TrackSelectionAction>()
            val scrolls = mutableListOf<LibraryScrollPosition>()
            val state = mutableStateOf(TrackSelectionState())
            val unrelatedRecomposition = mutableStateOf(0)
            setContent {
                unrelatedRecomposition.value
                searchOverlay(
                    state.value,
                    selectionActions,
                    scrolls,
                    tracks = searchTracks())
            }
            waitForIdle()
            selectionActions.clear()
            onNode(hasSetTextAction()).performTextInput("song")
            waitForIdle()

            val visibleIds = searchTracks().map(LibraryTrack::id)
            assertEquals(
                listOf<TrackSelectionAction>(
                    TrackSelectionAction.ReconcileVisible(
                        TrackSelectionPageKey.Search, visibleIds),
                ),
                selectionActions,
            )
            unrelatedRecomposition.value++
            waitForIdle()
            assertEquals(
                listOf<TrackSelectionAction>(
                    TrackSelectionAction.ReconcileVisible(
                        TrackSelectionPageKey.Search, visibleIds),
                ),
                selectionActions,
            )

            onNode(searchRow("song selected"), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.OnLongClick)
            waitForIdle()
            assertEquals(
                listOf(
                    TrackSelectionAction.ReconcileVisible(
                        TrackSelectionPageKey.Search, visibleIds),
                    TrackSelectionAction.Start(
                        TrackSelectionPageKey.Search, "selected"),
                ),
                selectionActions,
            )

            state.value =
                TrackSelectionState(
                    TrackSelectionPageKey.Search, setOf("selected"))
            waitForIdle()
            onNode(searchRow("song other"), useUnmergedTree = true)
                .assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ToggleableState,
                        ToggleableState.Off,
                    ),
                )
            onNode(searchRow("song selected"), useUnmergedTree = true)
                .assertIsOn()
                .performClick()
            waitForIdle()
            assertEquals(
                TrackSelectionAction.Toggle(
                    TrackSelectionPageKey.Search, "selected"),
                selectionActions.last())

            onNode(hasScrollToIndexAction()).performScrollToIndex(20)
            waitForIdle()
            assertTrue(scrolls.contains(LibraryScrollPosition(20, 0)))
            onNode(hasScrollToIndexAction()).performTouchInput {
                swipe(center, center - Offset(0f, 20f))
            }
            waitForIdle()
            val partialScroll = scrolls.last { it.firstVisibleItemIndex == 20 }
            assertTrue(partialScroll.firstVisibleItemScrollOffset > 0)

            val actionCountBeforeInactiveInteraction = selectionActions.size
            onNode(hasScrollToIndexAction()).performScrollToIndex(0)
            state.value =
                TrackSelectionState(
                    TrackSelectionPageKey.HomeSongs, setOf("selected"))
            waitForIdle()
            onNode(searchRow("song selected"), useUnmergedTree = true)
                .assert(
                    SemanticsMatcher(
                        "Search row is not selectable outside Search state") {
                            node ->
                            node.config.getOrNull(
                                SemanticsProperties.ToggleableState) == null
                        },
                )
                .performClick()
            waitForIdle()
            assertEquals(
                actionCountBeforeInactiveInteraction, selectionActions.size)
        }

    @Test
    fun artworkHarnessDoesNotReplaceAnExistingGlobalKoinApplication() {
        val global = startKoin {}
        try {
            openArtworkRouteHarness().use { harness ->
                harness.seedTrack("independent", "Independent", null)
                assertEquals(
                    "independent", harness.repository.tracks().single().id)
            }
            assertSame(global.koin, GlobalContext.get())
        } finally {
            stopKoin()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun searchRouteLoadsPersistedArtworkByTrackIdWithDecorativeFallbacks() {
        val previousLocale = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            openArtworkRouteHarness().use { harness ->
                val knownArtworkColor = Color(0xFFFF3355)
                harness.seedTrack(
                    "alpha",
                    "Song Alpha",
                    solidArtwork(knownArtworkColor),
                )
                harness.seedTrack("bravo", "Song Bravo", null)
                harness.seedTrack(
                    "charlie", "Song Charlie", byteArrayOf(1, 2, 3, 4))

                val tracks = harness.repository.tracks()
                // The list projection stays BLOB-free; bytes arrive only by ID.
                assertTrue(tracks.all { it.artworkBytes == null })
                assertEquals(
                    setOf("alpha", "charlie"),
                    harness.repository.artworkTrackIds(),
                )

                val controller = PlaybackController(FakePlaybackEngine())
                runComposeUiTest {
                    setContent {
                        CompositionLocalProvider(
                            LocalTrackArtworkLoader provides
                                { id ->
                                    harness.repository.artworkForTrack(id)
                                },
                        ) {
                            searchOverlay(
                                TrackSelectionState(),
                                mutableListOf(),
                                tracks = tracks,
                                playbackController = controller,
                            )
                        }
                    }
                    onNode(hasSetTextAction()).performTextInput("Song")
                    waitForIdle()

                    fun artworkSlotArgb(): Int =
                        onNode(
                                hasTestTag(SearchArtworkSlotTag) and
                                    hasAnyAncestor(searchRow("Song Alpha")),
                                useUnmergedTree = true,
                            )
                            .captureToImage()
                            .toPixelMap()
                            .let { pixels ->
                                pixels[pixels.width / 2, pixels.height / 2]
                                    .toArgb()
                            }

                    waitUntil(timeoutMillis = 10_000) {
                        val slots =
                            onAllNodes(
                                    hasTestTag(SearchArtworkSlotTag),
                                    useUnmergedTree = true,
                                )
                                .fetchSemanticsNodes()
                        val neutralFallbacks =
                            onAllNodes(
                                    hasTestTag(SearchNeutralArtworkTag),
                                    useUnmergedTree = true,
                                )
                                .fetchSemanticsNodes()
                        slots.size == 3 &&
                            neutralFallbacks.size == 2 &&
                            artworkSlotArgb() == knownArtworkColor.toArgb()
                    }

                    onAllNodes(
                            hasTestTag(SearchArtworkSlotTag) and
                                hasClickAction(),
                            useUnmergedTree = true,
                        )
                        .assertCountEquals(0)

                    // Playback stays owned by the row, not the decorative
                    // artwork.
                    onNode(searchRow("Song Alpha"), useUnmergedTree = true)
                        .performClick()
                    waitForIdle()
                    assertEquals(
                        "alpha", controller.state.value.currentTrack?.id)
                }
            }
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @androidx.compose.runtime.Composable
    private fun searchOverlay(
        trackSelectionState: TrackSelectionState,
        actions: MutableList<TrackSelectionAction>,
        scrolls: MutableList<LibraryScrollPosition> = mutableListOf(),
        tracks: List<LibraryTrack> =
            listOf(track("selected"), track("duplicate"), track("duplicate")),
        playbackState: PlaybackState = PlaybackState(),
        favoriteTrackIds: Set<String> = emptySet(),
        onSetFavorite: ((String, Boolean) -> Unit)? = null,
        navigate: (LibraryRoute) -> Unit = {},
        history: Map<String, TrackPlayHistory> = emptyMap(),
        sources: List<LibrarySource> = emptyList(),
        playbackController: PlaybackController =
            PlaybackController(FakePlaybackEngine()),
    ) {
        LibraryRouteScreen(
            route = LibraryRoute.Search,
            searchFavoriteTrackIds = favoriteTrackIds,
            onSetSearchTrackFavorite = onSetFavorite,
            snapshot = LibrarySnapshot("Library", "", emptyList(), null),
            libraryTracks = tracks,
            playbackController = playbackController,
            playbackState = playbackState,
            playlistRepository = EmptyPlaylistRepository,
            playlistState = PlaylistState(),
            playlistBackupState = PlaylistBackupUiState(),
            backupDocumentAvailable = false,
            destinationId = LibraryDestinationId(LibraryRoute.Search, "search"),
            playlistAppearanceSource =
                rememberPlaylistFeatureAppearanceSource(
                    PlaylistFeatureDestination("search")),
            registerBackSurface = { {} },
            onPlaylistStateAction = {},
            onRefreshPlaylists = {},
            onPlaylistMutation = { _, _ -> },
            onExportPlaylists = {},
            onOpenPlaylistBackup = {},
            onConfirmPlaylistBackup = {},
            onPlaylistBackupAction = {},
            sources = sources,
            searchHistory = history,
            folderPickerLauncher = UnavailablePicker,
            sourcePickerActionVisible = false,
            importMessage = null,
            scanProgress = null,
            latestCompletedScanSession = null,
            scanJob = null,
            settingsAppearance =
                com.eterocell.rhythhaus.settings.SettingsAppearanceState(
                    themeMode = RhythHausThemeMode.System,
                    paletteId =
                        com.eterocell.rhythhaus.theme.HausPaletteId.Moss,
                    isDark = false,
                    dynamicColorAvailable = false,
                    dynamicColorEnabled = false,
                    colorSource =
                        com.eterocell.rhythhaus.theme.HausThemeColorSource
                            .Curated,
                    isSaving = false,
                    saveFailed = false,
                ),
            replayGainState =
                com.eterocell.rhythhaus.preferences.ReplayGainPreferenceState(
                    isBusy = false),
            onReplayGainModeSelected = {},
            crossfadeState =
                com.eterocell.rhythhaus.preferences.CrossfadePreferenceState(
                    isBusy = false),
            onCrossfadeDurationSelected = {},
            onThemeModeSelected = {},
            onPaletteSelected = {},
            onDynamicColorSelected = {},
            onRetryAppearanceSave = {},
            onClearLibrary = {},
            onRescanSource = {},
            onRemoveSource = {},
            onCancelScan = {},
            pushRoute = navigate,
            onShowSettingsAbout = { _ -> },
            onShowOpenSourceLibraries = { _ -> },
            onDismiss = {},
            onScrollPositionChanged = { scrolls += it },
            trackSelectionState = trackSelectionState,
            onTrackSelectionAction = { actions += it },
        )
    }

    private fun searchTracks() =
        listOf(track("selected"), track("other")) +
            List(30) { track("duplicate-$it").copy(title = "song duplicate") } +
            listOf(
                track("duplicate").copy(title = "song duplicate"),
                track("duplicate").copy(title = "song duplicate"))

    private fun playingState(trackId: String) =
        PlaybackState(
            currentOccurrenceId = "current",
            queue =
                listOf(
                    QueueOccurrence(
                        "current",
                        PlayableTrack(
                            id = trackId,
                            title = "song $trackId",
                            artist = "Artist",
                            album = "Album",
                            durationMillis = 1,
                            source = AudioSource.FilePath(trackId),
                        ))),
            status = PlaybackStatus.Playing,
        )

    private fun searchRow(title: String) =
        SemanticsMatcher.expectValue(
            SemanticsProperties.ContentDescription,
            listOf(title),
        )

    private fun track(id: String) =
        LibraryTrack(
            id,
            "source",
            id,
            AudioSource.FilePath(id),
            id,
            "song $id",
            "Artist",
            "Album",
            1,
            null,
            null,
            "scan",
            1,
            1)

    private object UnavailablePicker : PlatformFolderPickerLauncher {
        override val isAvailable = false
        override val supportsAdditionalSources = false

        override fun launch() = Unit
    }

    private object EmptyPlaylistRepository : PlaylistRepository {
        override fun smartPlaylists() =
            emptyList<com.eterocell.rhythhaus.library.SmartPlaylistSummary>()

        override fun createSmartPlaylist(
            name: String,
            rule: com.eterocell.rhythhaus.library.SmartPlaylistRule,
        ): com.eterocell.rhythhaus.library.SmartPlaylistSummary =
            error("Not used by this test")

        override fun updateSmartPlaylist(
            id: String,
            name: String,
            rule: com.eterocell.rhythhaus.library.SmartPlaylistRule,
        ) = error("Not used by this test")

        override fun deleteSmartPlaylist(id: String) =
            error("Not used by this test")

        override fun playlists() = emptyList<PlaylistSummary>()

        override fun playlist(id: String) = null

        override fun entries(playlistId: String) = emptyList<PlaylistEntry>()

        override fun create(name: String) = error("unused")

        override fun createWithEntries(name: String, trackIds: List<String>) =
            error("unused")

        override fun importPlaylists(playlists: List<PlaylistImportMutation>) =
            error("unused")

        override fun rename(id: String, name: String) = error("unused")

        override fun delete(id: String) = error("unused")

        override fun append(playlistId: String, trackIds: List<String>) =
            error("unused")

        override fun removeEntry(entryId: String) = error("unused")

        override fun reorder(playlistId: String, entryIds: List<String>) =
            error("unused")
    }
}

private const val ArtworkRouteSourceId = "artwork-source"

private class ArtworkRouteHarness(
    private val database: LibraryDatabase,
    private val application: KoinApplication,
    val repository: LibraryRepository,
) : AutoCloseable {
    fun seedTrack(id: String, title: String, artworkBytes: ByteArray?) {
        repository.upsertTrack(
            LibraryTrack(
                id = id,
                sourceId = ArtworkRouteSourceId,
                sourceLocalKey = "$id.mp3",
                audioSource = AudioSource.FilePath("/$id.mp3"),
                displayName = "$id.mp3",
                title = title,
                artist = "Artist",
                album = "Album",
                durationMillis = 1_000L,
                sizeBytes = null,
                modifiedAtEpochMillis = null,
                lastSeenScanId = null,
                createdAtEpochMillis = 1L,
                updatedAtEpochMillis = 1L,
                artworkBytes = artworkBytes,
                artworkMimeType = artworkBytes?.let { "image/png" },
            ),
        )
    }

    override fun close() {
        try {
            application.close()
        } finally {
            database.driver.close()
        }
    }
}

private fun openArtworkRouteHarness(): ArtworkRouteHarness {
    val databaseFile =
        Files.createTempFile("rhythhaus-search-artwork-route", ".db")
            .toFile()
            .apply {
                delete()
                deleteOnExit()
            }
    val database = LibraryDatabase(databaseFile)
    val application = koinApplication()
    return try {
        application.modules(
            libraryImplementationModule(),
            module { single<LibraryDatabase> { database } },
        )
        val repository = application.koin.get<LibraryRepository>()
        repository.upsertSource(
            LibrarySource(
                id = ArtworkRouteSourceId,
                platformKind = LibraryPlatformKind.JvmFolder,
                displayName = "Artwork source",
                handle = "/artwork",
                createdAtEpochMillis = 1L,
            ),
        )
        ArtworkRouteHarness(database, application, repository)
    } catch (failure: Throwable) {
        try {
            application.close()
        } finally {
            database.driver.close()
        }
        throw failure
    }
}

/** A solid-color PNG so the rendered pixel assertion is deterministic. */
private fun solidArtwork(color: Color): ByteArray {
    val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB)
    val argb = color.toArgb()
    for (x in 0 until image.width) {
        for (y in 0 until image.height) {
            image.setRGB(x, y, argb)
        }
    }
    return ByteArrayOutputStream().use { output ->
        ImageIO.write(image, "png", output)
        output.toByteArray()
    }
}
