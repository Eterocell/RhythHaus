package com.eterocell.rhythhaus.library.ui

import com.eterocell.rhythhaus.Track
import com.eterocell.rhythhaus.albumIdentity
import com.eterocell.rhythhaus.nowplaying.NowPlayingPanel as NowPlayingPanelKind
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.FeatureDismissalDispatch
import kotlin.math.roundToInt

sealed interface LibraryRoute {
    data object Home : LibraryRoute

    data class AlbumDetail(
        val album: String,
        val albumArtist: String = "",
    ) : LibraryRoute

    data class ArtistDetail(val artist: String) : LibraryRoute

    data object NowPlaying : LibraryRoute

    data object Search : LibraryRoute

    data object PlaylistHub : LibraryRoute

    data class PlaylistDetail(val playlistId: String) : LibraryRoute

    data class SmartPlaylistDetail(val smartPlaylistId: String) : LibraryRoute

    data object Settings : LibraryRoute

    data class SettingsAbout(val title: String) : LibraryRoute

    data class OpenSourceLibraries(val title: String) : LibraryRoute

    data object ClearLibraryDialog : LibraryRoute

    data class Onboarding(
        val launchMode: OnboardingLaunchMode,
        val pageIndex: Int,
    ) : LibraryRoute
}

internal enum class LibraryPrimaryDestination {
    Library,
    Search,
    Playlists,
}

internal fun primaryDestinationFor(
    route: LibraryRoute,
): LibraryPrimaryDestination? =
    when (route) {
        LibraryRoute.Home,
        is LibraryRoute.AlbumDetail,
        is LibraryRoute.ArtistDetail,
        -> LibraryPrimaryDestination.Library

        LibraryRoute.Search -> LibraryPrimaryDestination.Search

        LibraryRoute.PlaylistHub,
        is LibraryRoute.PlaylistDetail,
        is LibraryRoute.SmartPlaylistDetail,
        -> LibraryPrimaryDestination.Playlists

        LibraryRoute.NowPlaying,
        LibraryRoute.Settings,
        is LibraryRoute.SettingsAbout,
        is LibraryRoute.OpenSourceLibraries,
        LibraryRoute.ClearLibraryDialog,
        is LibraryRoute.Onboarding,
        -> null
    }

internal fun LibraryRoute.isToolRoute(): Boolean =
    this == LibraryRoute.Settings ||
        this is LibraryRoute.SettingsAbout ||
        this is LibraryRoute.OpenSourceLibraries ||
        this is LibraryRoute.Onboarding

enum class OnboardingLaunchMode {
    FirstRun,
    Review
}

internal const val OnboardingPageCount = 4

internal fun isValidOnboardingPageIndex(pageIndex: Int): Boolean =
    pageIndex in 0 until OnboardingPageCount

internal enum class LibraryNavigationTransition {
    None,
    Push,
    Pop,
    Replace,
    Root,
}

internal fun classifyNavigationTransition(
    from: LibraryNavigationStack,
    to: LibraryNavigationStack,
): LibraryNavigationTransition =
    when {
        from.entries == to.entries -> LibraryNavigationTransition.None
        to.current == LibraryRoute.Home && from.current != LibraryRoute.Home ->
            LibraryNavigationTransition.Root
        to.routes.size > from.routes.size -> LibraryNavigationTransition.Push
        to.routes.size < from.routes.size -> LibraryNavigationTransition.Pop
        from.current != to.current -> LibraryNavigationTransition.Replace
        else -> LibraryNavigationTransition.None
    }

fun routeRequiresInWindowContentAnimation(route: LibraryRoute): Boolean = false

fun routePermitsNowPlayingBar(route: LibraryRoute): Boolean =
    when (route) {
        LibraryRoute.Settings,
        is LibraryRoute.SettingsAbout,
        is LibraryRoute.OpenSourceLibraries,
        is LibraryRoute.Onboarding,
        -> false

        LibraryRoute.Home,
        is LibraryRoute.AlbumDetail,
        is LibraryRoute.ArtistDetail,
        LibraryRoute.NowPlaying,
        LibraryRoute.Search,
        LibraryRoute.PlaylistHub,
        is LibraryRoute.PlaylistDetail,
        is LibraryRoute.SmartPlaylistDetail,
        LibraryRoute.ClearLibraryDialog,
        -> true
    }

fun shouldShowNowPlayingBar(
    route: LibraryRoute,
    existingVisibility: Boolean,
): Boolean = existingVisibility && routePermitsNowPlayingBar(route)

sealed interface LibraryBottomBarContent {
    val kind: LibraryBottomBarKind

    data object Hidden : LibraryBottomBarContent {
        override val kind = LibraryBottomBarKind.Hidden
    }

    data object NowPlaying : LibraryBottomBarContent {
        override val kind = LibraryBottomBarKind.NowPlaying
    }

    data class Selection(val selectedCount: Int) : LibraryBottomBarContent {
        override val kind = LibraryBottomBarKind.Selection
    }
}

/**
 * Stable bottom-bar surface identity. The selected-count payload must not
 * participate in equality used for remounting or clearance invalidation, or
 * every selection toggle would tear down and rebuild the bar.
 */
enum class LibraryBottomBarKind {
    Hidden,
    NowPlaying,
    Selection,
}

fun libraryBottomBarContent(
    route: LibraryRoute,
    selectionState: TrackSelectionState,
    isNowPlayingVisible: Boolean,
    hasSelectedTrack: Boolean,
    browseMode: BrowseMode = BrowseMode.Songs,
): LibraryBottomBarContent {
    val selectionMatchesVisibleSurface =
        selectionSurfaceMatches(selectionState.pageKey, route, browseMode)
    return when {
        selectionMatchesVisibleSurface &&
            selectionState.selectedTrackIds.isNotEmpty() &&
            routePermitsNowPlayingBar(route) ->
            LibraryBottomBarContent.Selection(
                selectionState.selectedTrackIds.size)

        hasSelectedTrack &&
            shouldShowNowPlayingBar(route, isNowPlayingVisible) ->
            LibraryBottomBarContent.NowPlaying

        else -> LibraryBottomBarContent.Hidden
    }
}

internal data class LibraryBottomBarMeasurement(
    val content: LibraryBottomBarContent,
    val heightPx: Int,
    val layout: AppNavigationLayout,
    val widthPx: Int,
)

internal fun activeBottomBarClearancePx(
    content: LibraryBottomBarContent,
    measurement: LibraryBottomBarMeasurement?,
    expectedLayout: AppNavigationLayout,
    expectedWidthPx: Int,
): Int =
    if (content.kind == LibraryBottomBarKind.Hidden ||
        measurement?.content?.kind != content.kind ||
        measurement.layout != expectedLayout ||
        measurement.widthPx != expectedWidthPx) {
        0
    } else {
        measurement.heightPx.coerceAtLeast(0)
    }

internal fun activeBottomBarAlpha(
    content: LibraryBottomBarContent,
    measurement: LibraryBottomBarMeasurement?,
    expectedLayout: AppNavigationLayout,
    expectedWidthPx: Int,
    hiddenFraction: Float,
): Float =
    if (activeBottomBarClearancePx(
        content,
        measurement,
        expectedLayout,
        expectedWidthPx,
    ) == 0) {
        0f
    } else {
        1f - hiddenFraction.coerceIn(0f, 1f)
    }

internal data class LibraryBottomBarPresentation(
    val clearancePx: Int,
    val alpha: Float,
    val isInteractive: Boolean,
)

internal fun libraryBottomBarPresentation(
    content: LibraryBottomBarContent,
    measurement: LibraryBottomBarMeasurement?,
    expectedLayout: AppNavigationLayout,
    expectedWidthPx: Int,
    hiddenFraction: Float,
    allowInteraction: Boolean,
): LibraryBottomBarPresentation {
    val clearancePx =
        activeBottomBarClearancePx(
            content,
            measurement,
            expectedLayout,
            expectedWidthPx,
        )
    val alpha =
        activeBottomBarAlpha(
            content,
            measurement,
            expectedLayout,
            expectedWidthPx,
            hiddenFraction,
        )
    return LibraryBottomBarPresentation(
        clearancePx = clearancePx,
        alpha = alpha,
        isInteractive =
            clearancePx > 0 && hiddenFraction < 1f && allowInteraction,
    )
}

fun trackSelectionPageKeyFor(
    route: LibraryRoute,
    browseMode: BrowseMode
): TrackSelectionPageKey? =
    when (route) {
        LibraryRoute.Home ->
            TrackSelectionPageKey.HomeSongs.takeIf {
                browseMode.isFlatHomeBrowseMode()
            }
        is LibraryRoute.AlbumDetail ->
            TrackSelectionPageKey.Album(route.album, route.albumArtist)
        is LibraryRoute.ArtistDetail ->
            TrackSelectionPageKey.Artist(route.artist)
        LibraryRoute.Search -> TrackSelectionPageKey.Search
        else -> null
    }

internal fun selectionSurfaceMatches(
    pageKey: TrackSelectionPageKey?,
    route: LibraryRoute,
    browseMode: BrowseMode,
): Boolean =
    pageKey != null && pageKey == trackSelectionPageKeyFor(route, browseMode)

internal fun BrowseMode.isFlatHomeBrowseMode(): Boolean =
    this == BrowseMode.Songs ||
        this == BrowseMode.Favorites ||
        this == BrowseMode.RecentlyPlayed ||
        this == BrowseMode.RecentlyAdded

/**
 * The presented route plus its shell-created instance token. Route equality
 * alone is not sufficient because an equal route can replace an outgoing
 * destination.
 */
internal data class LibraryDestinationId(
    val route: LibraryRoute,
    val instanceToken: String,
)

/** A concrete Back-capable target within one presented destination instance. */
internal data class LibraryBackTargetId(
    val destinationId: LibraryDestinationId,
    val instanceToken: String,
)

internal data class LibraryRoutePreview(
    val outgoingEntry: LibraryNavigationEntry,
    val incomingEntry: LibraryNavigationEntry,
    val nextNavigation: LibraryNavigationStack,
    val transition: LibraryNavigationTransition,
)

internal sealed interface LibraryBackTarget {
    val id: LibraryBackTargetId

    data class FeatureModal(
        override val id: LibraryBackTargetId,
    ) : LibraryBackTarget

    data class FeatureEdit(
        override val id: LibraryBackTargetId,
    ) : LibraryBackTarget

    data class PageSelection(
        override val id: LibraryBackTargetId,
        val pageKey: TrackSelectionPageKey,
    ) : LibraryBackTarget

    data class NowPlaying(
        override val id: LibraryBackTargetId,
    ) : LibraryBackTarget

    data class NowPlayingPanel(
        override val id: LibraryBackTargetId,
        val panel: NowPlayingPanelKind,
        val trackId: String,
    ) : LibraryBackTarget

    data class Route(
        override val id: LibraryBackTargetId,
        val routePreview: LibraryRoutePreview,
    ) : LibraryBackTarget
}

/**
 * A feature publishes only its own already-chosen foremost action. Shared
 * orders those independent surfaces against its Now Playing panel.
 */
internal data class LibraryBackSurfacePort(
    val destinationId: LibraryDestinationId,
    val foremostFeatureTarget: LibraryBackTarget?,
    val dispatch: (LibraryBackTarget) -> LibraryBackFeatureRequestResult = {
        LibraryBackFeatureRequestResult.Rejected
    },
)

/**
 * The feature, rather than a Back adapter, authoritatively accepts or rejects
 * its request.
 */
internal enum class LibraryBackFeatureRequestResult {
    Started,
    Rejected
}

internal fun featureDismissalPublisher(
    destinationId: LibraryDestinationId,
    registerBackSurface: (LibraryBackSurfacePort) -> () -> Unit,
): PlaylistFeatureDismissalPublisher =
    object : PlaylistFeatureDismissalPublisher {
        override fun publish(
            dismissal: PlaylistFeatureDismissal?,
            dispatch:
                (PlaylistFeatureDismissal) -> PlaylistFeatureDismissalDispatch,
        ): () -> Unit {
            val target = dismissal?.let {
                val id = LibraryBackTargetId(destinationId, it.appearance.value)
                when (it) {
                    is FeatureDismissal.Modal ->
                        LibraryBackTarget.FeatureModal(id)
                    is FeatureDismissal.Edit ->
                        LibraryBackTarget.FeatureEdit(id)
                }
            }
            return registerBackSurface(
                LibraryBackSurfacePort(destinationId, target) { requested ->
                    val current = dismissal
                    if (current != null &&
                        requested.id == target?.id &&
                        dispatch(current) == FeatureDismissalDispatch.Started) {
                        LibraryBackFeatureRequestResult.Started
                    } else {
                        LibraryBackFeatureRequestResult.Rejected
                    }
                },
            )
        }
    }

/**
 * Shell-owned selection state is published as a capability; the state module
 * never owns it.
 */
internal data class LibraryBackSelectionPort(
    val destinationId: LibraryDestinationId,
    val target: LibraryBackTarget.PageSelection,
    val cancel: () -> Unit,
)

internal data class LibraryBackResolutionInput(
    val activeDestinationId: LibraryDestinationId,
    val backSurfacePorts: List<LibraryBackSurfacePort>,
    val browseMode: BrowseMode,
    val isNowPlayingExpanded: Boolean,
    val navigation: LibraryNavigationStack,
    val isBackSessionPending: Boolean = false,
    val nowPlayingTargetId: LibraryBackTargetId =
        LibraryBackTargetId(activeDestinationId, "now-playing"),
    val routeTargetId: LibraryBackTargetId =
        LibraryBackTargetId(activeDestinationId, "route"),
    val selectionPort: LibraryBackSelectionPort? = null,
)

internal sealed interface LibraryBackResolution {
    data object Unhandled : LibraryBackResolution

    data object Suppressed : LibraryBackResolution

    data class Started(
        val target: LibraryBackTarget,
    ) : LibraryBackResolution
}

/**
 * Resolves only the active destination from authoritative inputs; it performs
 * no mutation.
 */
internal fun resolveLibraryBack(
    input: LibraryBackResolutionInput
): LibraryBackResolution {
    if (input.isBackSessionPending) return LibraryBackResolution.Suppressed

    val activeDestination = input.activeDestinationId
    var featureTarget: LibraryBackTarget? = null
    var playerPanelTarget: LibraryBackTarget.NowPlayingPanel? = null
    for (port in input.backSurfacePorts) {
        if (port.destinationId != activeDestination) continue
        val target = port.foremostFeatureTarget ?: continue
        if (target.id.destinationId != activeDestination) continue
        when (target) {
            is LibraryBackTarget.FeatureModal,
            is LibraryBackTarget.FeatureEdit,
            -> featureTarget = target

            is LibraryBackTarget.NowPlayingPanel -> playerPanelTarget = target
            else -> Unit
        }
    }
    featureTarget?.let {
        return LibraryBackResolution.Started(it)
    }
    playerPanelTarget?.let {
        return LibraryBackResolution.Started(it)
    }

    val selectionTarget = input.selectionPort?.target
    if (selectionTarget != null &&
        input.selectionPort.destinationId == activeDestination &&
        selectionTarget.id.destinationId == activeDestination &&
        selectionSurfaceMatches(
            selectionTarget.pageKey,
            activeDestination.route,
            input.browseMode,
        )) {
        return LibraryBackResolution.Started(
            selectionTarget,
        )
    }

    if (input.isNowPlayingExpanded &&
        input.nowPlayingTargetId.destinationId == activeDestination) {
        return LibraryBackResolution.Started(
            LibraryBackTarget.NowPlaying(input.nowPlayingTargetId))
    }

    val onboarding = activeDestination.route as? LibraryRoute.Onboarding
    if (onboarding != null) {
        if (!isValidOnboardingPageIndex(onboarding.pageIndex))
            return LibraryBackResolution.Unhandled
        if (onboarding.pageIndex == 0 &&
            onboarding.launchMode == OnboardingLaunchMode.FirstRun) {
            return LibraryBackResolution.Suppressed
        }
        val preview =
            if (onboarding.pageIndex > 0) {
                val previous =
                    onboarding.copy(pageIndex = onboarding.pageIndex - 1)
                LibraryRoutePreview(
                    input.navigation.currentEntry,
                    LibraryNavigationEntry(previous),
                    input.navigation.replaceTop(previous),
                    transitionForNavigationAction(
                        input.navigation,
                        LibraryNavigationAction.ReplaceTop(previous)),
                )
            } else if (input.navigation.canPop) {
                LibraryRoutePreview(
                    input.navigation.currentEntry,
                    input.navigation.entries[
                            input.navigation.entries.lastIndex - 1],
                    input.navigation.pop(),
                    LibraryNavigationTransition.Pop,
                )
            } else return LibraryBackResolution.Unhandled
        return LibraryBackResolution.Started(
            LibraryBackTarget.Route(
                LibraryBackTargetId(activeDestination, "onboarding-back"),
                preview))
    }

    if (input.navigation.canPop &&
        input.routeTargetId.destinationId == activeDestination) {
        val routePreview =
            LibraryRoutePreview(
                outgoingEntry = input.navigation.currentEntry,
                incomingEntry =
                    input.navigation.entries[
                            input.navigation.entries.lastIndex - 1],
                nextNavigation = input.navigation.pop(),
                transition =
                    transitionForNavigationAction(
                        input.navigation, LibraryNavigationAction.Pop),
            )
        return LibraryBackResolution.Started(
            LibraryBackTarget.Route(
                LibraryBackTargetId(
                    activeDestination,
                    "route-${routePreview.outgoingEntry.destinationId.instanceToken}-${routePreview.incomingEntry.destinationId.instanceToken}",
                ),
                routePreview,
            ))
    }

    return LibraryBackResolution.Unhandled
}

fun nowPlayingBarOffsetPx(hiddenFraction: Float, measuredHeightPx: Int): Int =
    (hiddenFraction.coerceIn(0f, 1f) * measuredHeightPx).roundToInt()

enum class LibraryAdaptiveLayoutMode {
    Compact,
    ListDetail,
}

internal data class LibraryDetailPaneWidths(
    val browsingWidthDp: Float,
    val gapWidthDp: Float,
    val detailWidthDp: Float,
)

internal const val AppShellContentMaxWidthDp = 1_440f
private const val LibraryDetailPaneMinBrowsingWidthDp = 320f
private const val LibraryDetailPaneMinDetailWidthDp = 400f
private const val LibraryDetailPaneGapWidthDp = 24f

internal fun libraryMainContentWidthDp(windowWidthDp: Float): Float {
    val layout = appNavigationLayoutFor(windowWidthDp)
    return (windowWidthDp - layout.navigationWidthDp - layout.pageMarginDp * 2f)
        .coerceAtLeast(0f)
        .coerceAtMost(AppShellContentMaxWidthDp)
}

internal fun libraryDetailPaneWidthsFor(
    contentWidthDp: Float,
): LibraryDetailPaneWidths {
    val panesWidthDp =
        (contentWidthDp - LibraryDetailPaneGapWidthDp).coerceAtLeast(0f)
    val extraWidthDp =
        (panesWidthDp -
                LibraryDetailPaneMinBrowsingWidthDp -
                LibraryDetailPaneMinDetailWidthDp)
            .coerceAtLeast(0f)
    // The browsing minimum must never exceed the available panes: below the
    // combined minimums (window resize, transition frame) the browsing pane
    // takes what exists and the detail pane collapses to zero instead of
    // receiving a negative width constraint.
    val browsingWidthDp =
        (LibraryDetailPaneMinBrowsingWidthDp + extraWidthDp / 2f).coerceAtMost(
            panesWidthDp)
    return LibraryDetailPaneWidths(
        browsingWidthDp = browsingWidthDp,
        gapWidthDp = LibraryDetailPaneGapWidthDp,
        detailWidthDp = panesWidthDp - browsingWidthDp,
    )
}

fun libraryAdaptiveLayoutModeFor(
    widthDp: Float,
    heightDp: Float,
    hasDetail: Boolean,
): LibraryAdaptiveLayoutMode {
    if (widthDp >= 1_000f &&
        heightDp > 0f &&
        hasDetail &&
        libraryMainContentWidthDp(widthDp) >= 744f) {
        return LibraryAdaptiveLayoutMode.ListDetail
    }
    return LibraryAdaptiveLayoutMode.Compact
}

data class LibraryScrollPosition(
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
)

fun decideNowPlayingBarVisibilityForLibraryScroll(
    previous: LibraryScrollPosition,
    current: LibraryScrollPosition,
    currentlyVisible: Boolean,
    jitterThresholdPx: Int = 2,
): Boolean {
    val indexDelta =
        current.firstVisibleItemIndex - previous.firstVisibleItemIndex
    if (indexDelta > 0) return false
    if (indexDelta < 0) return true

    val offsetDelta =
        current.firstVisibleItemScrollOffset -
            previous.firstVisibleItemScrollOffset
    if (offsetDelta > jitterThresholdPx) return false
    if (offsetDelta < -jitterThresholdPx) return true
    return currentlyVisible
}

internal data class LibraryNavigationEntry(
    val route: LibraryRoute,
    val destinationId: LibraryDestinationId =
        LibraryDestinationId(route, "navigation-${nextNavigationEntryToken()}"),
)

private var navigationEntryToken = 0L

private fun nextNavigationEntryToken(): Long = ++navigationEntryToken

internal data class LibraryNavigationStack(
    val entries: List<LibraryNavigationEntry> =
        listOf(LibraryNavigationEntry(LibraryRoute.Home)),
) {
    val routes: List<LibraryRoute>
        get() = entries.map(LibraryNavigationEntry::route)

    val currentEntry: LibraryNavigationEntry =
        entries.lastOrNull() ?: LibraryNavigationEntry(LibraryRoute.Home)
    val current: LibraryRoute
        get() = currentEntry.route

    val canPop: Boolean
        get() = entries.size > 1

    fun push(route: LibraryRoute): LibraryNavigationStack =
        when {
            route == LibraryRoute.Home -> popToRoot()
            route == current -> this
            else ->
                copy(
                    entries =
                        normalizedEntries(
                            entries + LibraryNavigationEntry(route)))
        }

    fun replaceTop(route: LibraryRoute): LibraryNavigationStack =
        when {
            route == LibraryRoute.Home -> popToRoot()
            entries.size <= 1 -> push(route)
            else ->
                copy(
                    entries =
                        normalizedEntries(
                            entries.dropLast(1) +
                                LibraryNavigationEntry(route)))
        }

    fun pop(): LibraryNavigationStack =
        if (canPop) {
            copy(entries = entries.dropLast(1))
        } else {
            this
        }

    fun popToRoot(): LibraryNavigationStack =
        copy(
            entries =
                listOf(
                    entries.firstOrNull()?.takeIf {
                        it.route == LibraryRoute.Home
                    } ?: LibraryNavigationEntry(LibraryRoute.Home)))

    private fun normalizedEntries(
        candidate: List<LibraryNavigationEntry>
    ): List<LibraryNavigationEntry> =
        when {
            candidate.isEmpty() ->
                listOf(LibraryNavigationEntry(LibraryRoute.Home))
            candidate.first().route != LibraryRoute.Home ->
                listOf(LibraryNavigationEntry(LibraryRoute.Home)) +
                    candidate.filterNot { it.route == LibraryRoute.Home }
            else -> candidate
        }
}

internal sealed interface LibraryNavigationAction {
    data class Push(val route: LibraryRoute) : LibraryNavigationAction

    data class ReplaceTop(val route: LibraryRoute) : LibraryNavigationAction

    data object Pop : LibraryNavigationAction

    data object PopToRoot : LibraryNavigationAction
}

fun shouldReplaceWideDetailRoute(
    mode: LibraryAdaptiveLayoutMode,
    current: LibraryRoute,
    next: LibraryRoute,
): Boolean =
    mode == LibraryAdaptiveLayoutMode.ListDetail &&
        current.isDetailRoute() &&
        next.isDetailRoute()

private fun LibraryRoute.isDetailRoute(): Boolean =
    this is LibraryRoute.AlbumDetail ||
        this is LibraryRoute.ArtistDetail ||
        this is LibraryRoute.PlaylistDetail ||
        this is LibraryRoute.SmartPlaylistDetail

internal fun applyNavigationAction(
    stack: LibraryNavigationStack,
    action: LibraryNavigationAction,
): LibraryNavigationStack =
    when (action) {
        is LibraryNavigationAction.Push -> stack.push(action.route)
        is LibraryNavigationAction.ReplaceTop -> stack.replaceTop(action.route)
        LibraryNavigationAction.Pop -> stack.pop()
        LibraryNavigationAction.PopToRoot -> stack.popToRoot()
    }

internal fun transitionForNavigationAction(
    from: LibraryNavigationStack,
    action: LibraryNavigationAction,
): LibraryNavigationTransition {
    val to = applyNavigationAction(from, action)
    if (from.entries == to.entries) return LibraryNavigationTransition.None
    return when (action) {
        is LibraryNavigationAction.Push,
        is LibraryNavigationAction.ReplaceTop,
        -> classifyNavigationTransition(from = from, to = to)

        LibraryNavigationAction.Pop -> LibraryNavigationTransition.Pop

        LibraryNavigationAction.PopToRoot -> LibraryNavigationTransition.Root
    }
}

fun selectedTrackIdForPlaybackChange(
    currentSelectedTrackId: String?,
    playbackTrackId: String?,
): String? = playbackTrackId ?: currentSelectedTrackId

data class LibraryBottomBarVisibilityState(
    val visible: Boolean = true,
    val previousScrollPosition: LibraryScrollPosition? = null,
)

fun updateBottomBarVisibilityForScroll(
    state: LibraryBottomBarVisibilityState,
    current: LibraryScrollPosition,
): LibraryBottomBarVisibilityState {
    val previous =
        state.previousScrollPosition
            ?: return state.copy(previousScrollPosition = current)
    return LibraryBottomBarVisibilityState(
        visible =
            decideNowPlayingBarVisibilityForLibraryScroll(
                previous = previous,
                current = current,
                currentlyVisible = state.visible,
            ),
        previousScrollPosition = current,
    )
}

/**
 * Route-level album membership. Routes carry values derived from
 * [com.eterocell.rhythhaus.AlbumIdentity], so only identity comparison is
 * stable when raw tags keep padding the identity trims. The album title is
 * compared trimmed so a padding tag still resolves its route before
 * [com.eterocell.rhythhaus.AlbumIdentity] trims it.
 */
internal fun Track.matchesAlbumRoute(
    album: String,
    albumArtist: String,
): Boolean =
    this.album.trim() == album.trim() &&
        albumIdentity.albumArtist == albumArtist.trim()
