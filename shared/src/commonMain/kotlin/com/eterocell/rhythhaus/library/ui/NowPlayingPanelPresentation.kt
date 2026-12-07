package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.eterocell.rhythhaus.nowplaying.NowPlayingPanel

internal data class NowPlayingPanelPresentation(
    val panel: NowPlayingPanel,
    val onPanelChange: (NowPlayingPanel) -> Unit,
)

@Composable
internal fun rememberNowPlayingPanelPresentation(
    appState: LibraryAppState,
): NowPlayingPanelPresentation {
    val destination = appState.activeDestinationId
    val target = appState.nowPlayingPanelBackTarget()
    DisposableEffect(appState, destination, target) {
        val unregister =
            target?.let { panelTarget ->
                appState.registerBackSurface(
                    LibraryBackSurfacePort(
                        destinationId = destination,
                        foremostFeatureTarget = panelTarget,
                    ) { requested ->
                        if (requested == panelTarget &&
                            appState.dismissNowPlayingPanel(panelTarget)) {
                            LibraryBackFeatureRequestResult.Started
                        } else {
                            LibraryBackFeatureRequestResult.Rejected
                        }
                    },
                )
            } ?: {}
        onDispose(unregister)
    }
    val onPanelChange =
        remember(appState) {
            { panel: NowPlayingPanel -> appState.setNowPlayingPanel(panel) }
        }
    return NowPlayingPanelPresentation(appState.nowPlayingPanel, onPanelChange)
}
