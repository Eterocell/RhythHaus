package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.LibrarySnapshot
import com.eterocell.rhythhaus.MarkAppStartupDrawn
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.formatDuration
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibrarySourceAccessStatus
import com.eterocell.rhythhaus.library.TrackPlayHistory
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlatformFolderPickerLauncher
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.ScanError
import com.eterocell.rhythhaus.library.ScanProgress
import com.eterocell.rhythhaus.library.ScanSession
import com.eterocell.rhythhaus.library.ScanStatus
import com.eterocell.rhythhaus.mediastore.MediaStoreAudioPermissionState
import com.eterocell.rhythhaus.notificationpermission.MediaNotificationPermissionState
import com.eterocell.rhythhaus.onboarding.OnboardingScreen
import com.eterocell.rhythhaus.onboarding.currentOnboardingPlatform
import com.eterocell.rhythhaus.onboarding.toGuidance
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupSettingsHost
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupSettingsLabels
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupSettingsSection
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupUiAction
import com.eterocell.rhythhaus.playlistbackup.PlaylistBackupUiState
import com.eterocell.rhythhaus.playlistbackup.PlaylistDocumentFormat
import com.eterocell.rhythhaus.preferences.AutomaticResumePolicy
import com.eterocell.rhythhaus.search.SearchContent
import com.eterocell.rhythhaus.search.SearchSharedLabels
import com.eterocell.rhythhaus.settings.MediaNotificationRecovery
import com.eterocell.rhythhaus.settings.MediaStoreAudioRecovery
import com.eterocell.rhythhaus.settings.OpenSourceLibrariesScreen
import com.eterocell.rhythhaus.settings.SettingsAboutScreen
import com.eterocell.rhythhaus.settings.SettingsActions
import com.eterocell.rhythhaus.settings.SettingsAppearanceState
import com.eterocell.rhythhaus.settings.SettingsPlaybackState
import com.eterocell.rhythhaus.settings.SettingsScreen
import com.eterocell.rhythhaus.settings.SettingsSharedLabels
import com.eterocell.rhythhaus.settings.SettingsSourceItem
import com.eterocell.rhythhaus.settings.SettingsUiState
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import kotlinx.coroutines.Job
import org.jetbrains.compose.resources.stringResource
import rhythhaus.shared.generated.resources.Res
import rhythhaus.shared.generated.resources.add_music_folder
import rhythhaus.shared.generated.resources.cancel
import rhythhaus.shared.generated.resources.clear
import rhythhaus.shared.generated.resources.clear_library
import rhythhaus.shared.generated.resources.close
import rhythhaus.shared.generated.resources.folder_picker_unavailable
import rhythhaus.shared.generated.resources.now_playing_badge
import rhythhaus.shared.generated.resources.output_status_title
import rhythhaus.shared.generated.resources.output_status_unavailable
import rhythhaus.shared.generated.resources.playlists
import rhythhaus.shared.generated.resources.remove
import rhythhaus.shared.generated.resources.select_track_format
import rhythhaus.shared.generated.resources.settings
import rhythhaus.shared.generated.resources.settings_output_session

private data class RemoveMissingTracksConfirmation(
    val source: LibrarySource,
    val session: ScanSession,
)

/**
 * Projects the shared media-notification permission state onto the Settings
 * recovery surface. Only the two actionable denied states render a card;
 * unavailable and granted permission stay absent so no card, action, or
 * accessibility node is composed on non-Android or already-granted hosts.
 */
internal fun MediaNotificationPermissionState.toSettingsNotificationRecovery():
    MediaNotificationRecovery? =
    when (this) {
        MediaNotificationPermissionState.Unavailable -> null
        MediaNotificationPermissionState.Granted -> null
        MediaNotificationPermissionState.Requestable ->
            MediaNotificationRecovery.Requestable
        MediaNotificationPermissionState.SettingsRequired ->
            MediaNotificationRecovery.SettingsRequired
    }

@Composable
internal fun LibraryRouteScreen(
    route: LibraryRoute,
    snapshot: LibrarySnapshot,
    libraryTracks: List<LibraryTrack>,
    playbackController: PlaybackController,
    playbackState: PlaybackState,
    playlistRepository: PlaylistRepository,
    playlistState: PlaylistState,
    playlistBackupState: PlaylistBackupUiState,
    backupDocumentAvailable: Boolean,
    backupHostActive: Boolean = true,
    interactive: Boolean = true,
    destinationId: LibraryDestinationId,
    playlistAppearanceSource: PlaylistFeatureAppearanceSource,
    registerBackSurface: (LibraryBackSurfacePort) -> () -> Unit,
    onPlaylistStateAction: (PlaylistStateAction) -> Unit,
    onRefreshPlaylists: () -> Unit,
    onPlaylistMutation:
        (PlaylistRepository.() -> Unit, (PlaylistStateAction) -> Unit) -> Unit,
    onExportPlaylists: () -> Unit,
    onOpenPlaylistBackup: () -> Unit,
    onExportPlaylistFormat: ((String, PlaylistDocumentFormat) -> Unit)? = null,
    onOpenPlaylistFormat: ((PlaylistDocumentFormat) -> Unit)? = null,
    onConfirmPlaylistBackup: () -> Unit,
    onPlaylistBackupAction: (PlaylistBackupUiAction) -> Unit,
    sources: List<LibrarySource>,
    folderPickerLauncher: PlatformFolderPickerLauncher,
    sourcePickerActionVisible: Boolean,
    importMessage: String?,
    scanProgress: ScanProgress?,
    latestCompletedScanSession: ScanSession?,
    scanErrors: List<ScanError> = emptyList(),
    scanJob: Job?,
    mutationsEnabled: Boolean = true,
    settingsAppearance: SettingsAppearanceState,
    onThemeModeSelected: (RhythHausThemeMode) -> Unit,
    onPaletteSelected: (HausPaletteId) -> Unit,
    onDynamicColorSelected: (Boolean) -> Unit,
    onRetryAppearanceSave: () -> Unit,
    replayGainState:
        com.eterocell.rhythhaus.preferences.ReplayGainPreferenceState,
    onReplayGainModeSelected: (com.eterocell.rhythhaus.ReplayGainMode) -> Unit,
    crossfadeState:
        com.eterocell.rhythhaus.preferences.CrossfadePreferenceState,
    onCrossfadeDurationSelected: (CrossfadeDuration) -> Unit,
    gaplessState: com.eterocell.rhythhaus.preferences.GaplessPreferenceState =
        com.eterocell.rhythhaus.preferences.GaplessPreferenceState(
            isBusy = false),
    onGaplessModeSelected:
        (com.eterocell.rhythhaus.GaplessPlaybackMode) -> Unit =
        {},
    automaticResumeState:
        com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceState =
        com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceState(
            isBusy = false),
    onAutomaticResumePolicySelected:
        (com.eterocell.rhythhaus.preferences.AutomaticResumePolicy) -> Unit =
        {},
    outputStatus: com.eterocell.rhythhaus.PlaybackOutputStatus =
        com.eterocell.rhythhaus.PlaybackOutputStatus.Unavailable,
    onClearLibrary: () -> Unit,
    onRescanSource: (LibrarySource) -> Unit,
    onRecoverSource: (LibrarySource) -> Unit = {
        folderPickerLauncher.launchForRecovery(it.id)
    },
    onRemoveMissingTracks: (LibrarySource, ScanSession) -> Unit = { _, _ -> },
    onRemoveSource: (LibrarySource) -> Unit,
    onCancelScan: () -> Unit,
    mediaNotificationPermission: MediaNotificationPermissionState =
        MediaNotificationPermissionState.Unavailable,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    mediaStorePermission: MediaStoreAudioPermissionState =
        MediaStoreAudioPermissionState.Unavailable,
    onRequestMediaStoreAudio: () -> Unit = {},
    onOpenMediaStoreSettings: () -> Unit = {},
    onAddMediaStoreAudio: () -> Unit = {},
    settingsListState: LazyListState? = null,
    settingsReportVisible: Boolean? = null,
    onSettingsReportVisibleChanged: (Boolean) -> Unit = {},
    onSettingsExclusiveModalChanged: (Boolean) -> Unit = {},
    onboardingSaving: Boolean = false,
    onboardingCompletionError: String? = null,
    onCompleteOnboarding: () -> Unit = {},
    onReplaceTop: (LibraryRoute) -> Unit = {},
    onRejectInvalidOnboarding: () -> Unit = {},
    onCloseOnboarding: (() -> Unit)? = null,
    pushRoute: (LibraryRoute) -> Unit,
    onShowSettingsAbout: (String) -> Unit,
    onShowOpenSourceLibraries: (String) -> Unit,
    onDismiss: () -> Unit,
    onScrollPositionChanged: (LibraryScrollPosition) -> Unit,
    trackSelectionState: TrackSelectionState = TrackSelectionState(),
    onTrackSelectionAction: (TrackSelectionAction) -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
    searchFirstVisibleItemIndex: Int = 0,
    searchFirstVisibleItemScrollOffset: Int = 0,
    onEditTrackMetadata: ((String) -> Unit)? = null,
    searchFavoriteTrackIds: Set<String> = emptySet(),
    searchHistory: Map<String, TrackPlayHistory> = emptyMap(),
    onSetSearchTrackFavorite: ((String, Boolean) -> Unit)? = null,
    safeContentPadding: PaddingValues = PaddingValues(),
) {
    val searchArtworkLoader = LocalTrackArtworkLoader.current
    Box(Modifier.fillMaxSize().padding(safeContentPadding)) {
        when (route) {
            LibraryRoute.Settings -> {
                var clearLibraryConfirmation by
                    remember(destinationId, playlistAppearanceSource) {
                        mutableStateOf<Any?>(null)
                    }
                var clearLibraryConfirmationInFlight by
                    remember(destinationId, playlistAppearanceSource) {
                        mutableStateOf(false)
                    }
                var removeMissingConfirmation by
                    remember(destinationId, playlistAppearanceSource) {
                        mutableStateOf<RemoveMissingTracksConfirmation?>(null)
                    }
                var removeMissingConfirmationInFlight by
                    remember(destinationId, playlistAppearanceSource) {
                        mutableStateOf(false)
                    }
                val currentMutationsEnabled by
                    rememberUpdatedState(mutationsEnabled)
                val currentTrackCount by
                    rememberUpdatedState(snapshot.tracks.size)
                val currentSourceCount by rememberUpdatedState(sources.size)
                val currentClearLibrary by rememberUpdatedState(onClearLibrary)
                val currentRemoveMissingTracks by
                    rememberUpdatedState(onRemoveMissingTracks)
                val currentSources by rememberUpdatedState(sources)
                val currentLatestCompletedScanSession by
                    rememberUpdatedState(latestCompletedScanSession)
                fun eligibleRemoveMissingSource(
                    sourceId: String,
                    session: ScanSession,
                ): LibrarySource? {
                    if (session.status != ScanStatus.Completed ||
                        session.sourceId != sourceId ||
                        currentLatestCompletedScanSession?.id != session.id) {
                        return null
                    }
                    return currentSources.firstOrNull { it.id == sourceId }
                }
                val sourceTrackCounts =
                    remember(libraryTracks) {
                        libraryTracks
                            .groupingBy(LibraryTrack::sourceId)
                            .eachCount()
                    }
                val clearConfirmation = clearLibraryConfirmation
                val pendingRemoveMissingConfirmation = removeMissingConfirmation
                var localReportVisible by
                    remember(scanProgress?.session?.id) {
                        mutableStateOf(false)
                    }
                val reportVisible = settingsReportVisible ?: localReportVisible
                val terminalSession =
                    scanProgress?.session?.takeIf { session ->
                        session.status in
                            setOf(
                                ScanStatus.Completed,
                                ScanStatus.Failed,
                                ScanStatus.Cancelled,
                            )
                    }
                val scanOutcomeContent: (@Composable () -> Unit)? =
                    if (terminalSession != null) {
                        {
                            ScanOutcomePanel(
                                session = terminalSession,
                                completedSummarySession =
                                    latestCompletedScanSession?.takeIf {
                                        it.id != terminalSession.id
                                    },
                                completedSummarySource =
                                    latestCompletedScanSession
                                        ?.takeIf { it.id != terminalSession.id }
                                        ?.let { summary ->
                                            sources.firstOrNull {
                                                it.id == summary.sourceId
                                            }
                                        },
                                source =
                                    sources.firstOrNull {
                                        it.id == terminalSession.sourceId
                                    },
                                errors = scanErrors,
                                reportVisible = reportVisible,
                                mutationsEnabled = mutationsEnabled,
                                onToggleReport = {
                                    val next = !reportVisible
                                    if (settingsReportVisible == null) {
                                        localReportVisible = next
                                    } else {
                                        onSettingsReportVisibleChanged(next)
                                    }
                                },
                                onRescanSource = onRescanSource,
                                onRemoveMissingTracks = { source, session ->
                                    val eligibleSource =
                                        eligibleRemoveMissingSource(
                                            source.id,
                                            session,
                                        )
                                    if (eligibleSource != null &&
                                        currentMutationsEnabled &&
                                        clearLibraryConfirmation == null &&
                                        removeMissingConfirmation == null) {
                                        removeMissingConfirmationInFlight =
                                            false
                                        removeMissingConfirmation =
                                            RemoveMissingTracksConfirmation(
                                                source = eligibleSource,
                                                session = session,
                                            )
                                    }
                                },
                            )
                        }
                    } else {
                        null
                    }
                SettingsScreen(
                    state =
                        SettingsUiState(
                            labels =
                                SettingsSharedLabels(
                                    title = stringResource(Res.string.settings),
                                    addMusicFolder =
                                        stringResource(
                                            Res.string.add_music_folder),
                                    folderPickerUnavailable =
                                        stringResource(
                                            Res.string
                                                .folder_picker_unavailable),
                                    clearLibrary =
                                        stringResource(
                                            Res.string.clear_library),
                                    cancel = stringResource(Res.string.cancel),
                                    remove = stringResource(Res.string.remove),
                                    outputSettings =
                                        stringResource(
                                            Res.string.settings_output_session),
                                    outputStatusTitle =
                                        stringResource(
                                            Res.string.output_status_title),
                                    outputStatusUnavailable =
                                        stringResource(
                                            Res.string
                                                .output_status_unavailable),
                                ),
                            appearance = settingsAppearance,
                            playback =
                                SettingsPlaybackState(
                                    replayGainMode =
                                        replayGainState.selectedMode,
                                    replayGainBusy = replayGainState.isBusy,
                                    replayGainError =
                                        replayGainState.saveFailed,
                                    crossfadeDuration =
                                        crossfadeState.selectedDuration,
                                    crossfadeBusy = crossfadeState.isBusy,
                                    crossfadeError = crossfadeState.saveFailed,
                                    gaplessMode = gaplessState.selectedMode,
                                    gaplessBusy = gaplessState.isBusy,
                                    gaplessError = gaplessState.saveFailed,
                                    automaticResumePolicy =
                                        automaticResumeState.selectedPolicy,
                                    automaticResumeBusy =
                                        automaticResumeState.isBusy,
                                    automaticResumeError =
                                        automaticResumeState.saveFailed,
                                    outputStatus =
                                        (outputStatus
                                                as?
                                                com.eterocell.rhythhaus.PlaybackOutputStatus.Available)
                                            ?.names
                                            ?.joinToString(),
                                ),
                            sources =
                                sources.map {
                                    SettingsSourceItem(
                                        id = it.id,
                                        displayName = it.displayName,
                                        accessAvailable =
                                            it.accessStatus ==
                                                com.eterocell.rhythhaus.library
                                                    .LibrarySourceAccessStatus
                                                    .Available,
                                        hasBeenScanned =
                                            it.lastScanAtEpochMillis != null,
                                        trackCount =
                                            sourceTrackCounts[it.id] ?: 0,
                                    )
                                },
                            sourcePickerActionVisible =
                                sourcePickerActionVisible,
                            sourcePickerAvailable =
                                folderPickerLauncher.isAvailable,
                            importMessage = importMessage,
                            mutationsEnabled = mutationsEnabled,
                            hasImportedTracks = snapshot.tracks.isNotEmpty(),
                            notificationRecovery =
                                mediaNotificationPermission
                                    .toSettingsNotificationRecovery(),
                            mediaStoreAudioRecovery =
                                when (mediaStorePermission) {
                                    MediaStoreAudioPermissionState
                                        .Unavailable -> null
                                    MediaStoreAudioPermissionState.Granted ->
                                        MediaStoreAudioRecovery.Add.takeIf {
                                            sources.none {
                                                it.platformKind ==
                                                    LibraryPlatformKind
                                                        .AndroidMediaStoreAudio
                                            }
                                        }
                                    MediaStoreAudioPermissionState
                                        .Requestable ->
                                        MediaStoreAudioRecovery.Requestable
                                    MediaStoreAudioPermissionState
                                        .SettingsRequired ->
                                        MediaStoreAudioRecovery.SettingsRequired
                                },
                        ),
                    actions =
                        SettingsActions(
                            onThemeModeSelected = onThemeModeSelected,
                            onPaletteSelected = onPaletteSelected,
                            onDynamicColorSelected = onDynamicColorSelected,
                            onRetryAppearanceSave = onRetryAppearanceSave,
                            onReplayGainModeSelected = onReplayGainModeSelected,
                            onCrossfadeDurationSelected =
                                onCrossfadeDurationSelected,
                            onGaplessModeSelected = onGaplessModeSelected,
                            onAutomaticResumePolicySelected =
                                onAutomaticResumePolicySelected,
                            onAddMusicFolder = folderPickerLauncher::launch,
                            onRescanSource = { id ->
                                sources
                                    .firstOrNull { it.id == id }
                                    ?.let { source ->
                                        onRescanSource(source)
                                    }
                            },
                            onRecoverSource = { id ->
                                val source = sources.firstOrNull { it.id == id }
                                if (source?.platformKind ==
                                    LibraryPlatformKind.JvmFolder &&
                                    source.handle.startsWith(
                                        "rhythhaus:jvm-dropped-files:v1:")) {
                                    onRescanSource(source)
                                } else if (source?.platformKind ==
                                    LibraryPlatformKind
                                        .AndroidMediaStoreAudio) {
                                    if (mediaStorePermission ==
                                        MediaStoreAudioPermissionState
                                            .SettingsRequired) {
                                        onOpenMediaStoreSettings()
                                    } else {
                                        onRequestMediaStoreAudio()
                                    }
                                } else {
                                    source?.let(onRecoverSource)
                                }
                            },
                            onRemoveSource = { id ->
                                sources
                                    .firstOrNull { it.id == id }
                                    ?.let { source ->
                                        onRemoveSource(source)
                                    }
                            },
                            onRequestClearLibrary = {
                                if (currentMutationsEnabled &&
                                    (currentTrackCount > 0 ||
                                        currentSourceCount > 0) &&
                                    clearLibraryConfirmation == null &&
                                    removeMissingConfirmation == null) {
                                    clearLibraryConfirmationInFlight = false
                                    clearLibraryConfirmation = Any()
                                }
                            },
                            onAboutClick = onShowSettingsAbout,
                            onReviewOnboarding = {
                                pushRoute(
                                    LibraryRoute.Onboarding(
                                        OnboardingLaunchMode.Review,
                                        pageIndex = 0,
                                    ))
                            },
                            onRequestNotificationPermission =
                                onRequestNotificationPermission,
                            onOpenNotificationSettings =
                                onOpenNotificationSettings,
                            onRequestMediaStoreAudio = onRequestMediaStoreAudio,
                            onOpenMediaStoreSettings = onOpenMediaStoreSettings,
                            onAddMediaStoreAudio = onAddMediaStoreAudio,
                            onDismiss = {
                                clearLibraryConfirmation = null
                                clearLibraryConfirmationInFlight = false
                                removeMissingConfirmation = null
                                removeMissingConfirmationInFlight = false
                                onDismiss()
                            },
                            onExclusiveModalChanged =
                                onSettingsExclusiveModalChanged,
                        ),
                    playlistBackupContent = {
                        if (playlistState.hasConfirmedSnapshot) {
                            PlaylistBackupSettingsSection(
                                state = playlistBackupState,
                                launcherAvailable =
                                    backupDocumentAvailable && backupHostActive,
                                labels =
                                    PlaylistBackupSettingsLabels(
                                        cancel =
                                            stringResource(Res.string.cancel),
                                        close =
                                            stringResource(Res.string.close),
                                    ),
                                onExport = onExportPlaylists,
                                onOpen = onOpenPlaylistBackup,
                                staticPlaylists =
                                    playlistState.confirmedSnapshot.playlists,
                                onExportPlaylistFormat = onExportPlaylistFormat,
                                onOpenPlaylistFormat = onOpenPlaylistFormat,
                                onAction = onPlaylistBackupAction,
                            )
                        }
                    },
                    activeScanContent =
                        scanProgress
                            ?.takeIf { it.isActive }
                            ?.session
                            ?.let { session ->
                                {
                                    ScanningCard(
                                        foldersVisited = session.foldersVisited,
                                        filesVisited = session.filesVisited,
                                        tracksAdded = session.tracksAdded,
                                        latestItem = scanProgress.latestItem,
                                        labels = librarySharedLabels(),
                                        onCancel = onCancelScan,
                                    )
                                }
                            },
                    scanOutcomeContent = scanOutcomeContent,
                    clearLibraryDialog =
                        if (clearConfirmation != null) {
                            {
                                AnimatedClearLibraryDialogRoute(
                                    sourceCount = currentSourceCount,
                                    trackCount = currentTrackCount,
                                    confirmEnabled =
                                        clearLibraryConfirmation ===
                                            clearConfirmation &&
                                            !clearLibraryConfirmationInFlight &&
                                            currentMutationsEnabled &&
                                            (currentTrackCount > 0 ||
                                                currentSourceCount > 0),
                                    onDismiss = {
                                        if (clearLibraryConfirmation ===
                                            clearConfirmation &&
                                            !clearLibraryConfirmationInFlight) {
                                            clearLibraryConfirmation = null
                                        }
                                    },
                                    onClearLibrary = {
                                        if (clearLibraryConfirmation ===
                                            clearConfirmation &&
                                            !clearLibraryConfirmationInFlight &&
                                            currentMutationsEnabled &&
                                            (currentTrackCount > 0 ||
                                                currentSourceCount > 0)) {
                                            clearLibraryConfirmationInFlight =
                                                true
                                            try {
                                                currentClearLibrary()
                                            } catch (failure: Throwable) {
                                                if (clearLibraryConfirmation ===
                                                    clearConfirmation) {
                                                    clearLibraryConfirmationInFlight =
                                                        false
                                                }
                                                throw failure
                                            }
                                            if (clearLibraryConfirmation ===
                                                clearConfirmation) {
                                                clearLibraryConfirmation = null
                                                clearLibraryConfirmationInFlight =
                                                    false
                                            }
                                        }
                                    },
                                )
                            }
                        } else if (pendingRemoveMissingConfirmation != null) {
                            val confirmation = pendingRemoveMissingConfirmation
                            {
                                AnimatedRemoveMissingTracksDialogRoute(
                                    sourceName =
                                        (eligibleRemoveMissingSource(
                                                confirmation.source.id,
                                                confirmation.session,
                                            ) ?: confirmation.source)
                                            .displayName
                                            .ifBlank {
                                                confirmation.source.id
                                            },
                                    trackCount =
                                        confirmation.session.changeSummary
                                            ?.missingCount ?: 0,
                                    confirmEnabled =
                                        removeMissingConfirmation ===
                                            confirmation &&
                                            !removeMissingConfirmationInFlight &&
                                            currentMutationsEnabled &&
                                            eligibleRemoveMissingSource(
                                                confirmation.source.id,
                                                confirmation.session,
                                            ) != null,
                                    onDismiss = {
                                        if (removeMissingConfirmation ===
                                            confirmation &&
                                            !removeMissingConfirmationInFlight) {
                                            removeMissingConfirmation = null
                                        }
                                    },
                                    onRemoveMissingTracks = {
                                        val currentSource =
                                            eligibleRemoveMissingSource(
                                                confirmation.source.id,
                                                confirmation.session,
                                            )
                                        if (removeMissingConfirmation ===
                                            confirmation &&
                                            !removeMissingConfirmationInFlight &&
                                            currentMutationsEnabled &&
                                            currentSource != null) {
                                            removeMissingConfirmationInFlight =
                                                true
                                            try {
                                                currentRemoveMissingTracks(
                                                    currentSource,
                                                    confirmation.session,
                                                )
                                            } catch (failure: Throwable) {
                                                if (removeMissingConfirmation ===
                                                    confirmation) {
                                                    removeMissingConfirmationInFlight =
                                                        false
                                                }
                                                throw failure
                                            }
                                            if (removeMissingConfirmation ===
                                                confirmation) {
                                                removeMissingConfirmation = null
                                                removeMissingConfirmationInFlight =
                                                    false
                                            }
                                        }
                                    },
                                )
                            }
                        } else {
                            null
                        },
                    listState = settingsListState,
                    showRouteHeader = false,
                    topContentPadding =
                        safeContentPadding.calculateTopPadding(),
                )
            }

            LibraryRoute.Search ->
                SearchContent(
                    onImport = { pushRoute(LibraryRoute.Settings) },
                    recentTracks = remember(libraryTracks, sources, searchHistory) {
                        if (searchHistory.isEmpty()) emptyList()
                        else {
                            val accessible = sources.filter { it.accessStatus == LibrarySourceAccessStatus.Available }
                                .mapTo(mutableSetOf()) { it.id }
                            libraryTracks.filter { it.sourceId in accessible && it.id in searchHistory }
                                .sortedByDescending { searchHistory.getValue(it.id).lastPlayedAtEpochMillis }
                                .take(10)
                        }
                    },
                    onOpenArtist = { pushRoute(LibraryRoute.ArtistDetail(it)) },
                    onOpenAlbum = { pushRoute(LibraryRoute.AlbumDetail(it.album, it.albumArtist)) },
                    libraryTracks = libraryTracks,
                    currentTrackId = playbackState.currentTrack?.id,
                    isPlaying = playbackState.isPlaying,
                    labels =
                        SearchSharedLabels(
                            stringResource(Res.string.clear),
                            stringResource(Res.string.now_playing_badge)),
                    selectTrackLabel = { title ->
                        stringResource(Res.string.select_track_format, title)
                    },
                    selectionModeActive =
                        trackSelectionState.pageKey ==
                            TrackSelectionPageKey.Search &&
                            trackSelectionState.selectedTrackIds.isNotEmpty(),
                    selectedTrackIds =
                        if (trackSelectionState.pageKey ==
                            TrackSelectionPageKey.Search)
                            trackSelectionState.selectedTrackIds
                        else emptySet(),
                    onStartSelection = { id ->
                        onTrackSelectionAction(
                            TrackSelectionAction.Start(
                                TrackSelectionPageKey.Search, id))
                    },
                    onToggleSelection = { id ->
                        onTrackSelectionAction(
                            TrackSelectionAction.Toggle(
                                TrackSelectionPageKey.Search, id))
                    },
                    onVisibleTrackIdsChanged = { ids ->
                        onTrackSelectionAction(
                            TrackSelectionAction.ReconcileVisible(
                                TrackSelectionPageKey.Search, ids))
                    },
                    onScrollPositionChanged = { index, offset ->
                        onScrollPositionChanged(
                            LibraryScrollPosition(index, offset))
                    },
                    onPlayTrack = { orderedResults, selectedTrack ->
                        playSearchTrack(
                            playbackController,
                            orderedResults,
                            selectedTrack,
                            onDismiss)
                    },
                    onDismiss = onDismiss,
                    onEditTrackMetadata = onEditTrackMetadata,
                    favoriteTrackIds = searchFavoriteTrackIds,
                    onSetTrackFavorite = onSetSearchTrackFavorite,
                    durationLabel = { millis ->
                        formatDuration(
                            (millis / 1000)
                                .coerceAtMost(Int.MAX_VALUE.toLong())
                                .toInt())
                    },
                    playingIndicator = {
                        Box(Modifier.testTag("shared-search-equalizer")) {
                            EqualizerStrip()
                        }
                    },
                    artworkLoader = { id -> searchArtworkLoader(id)?.bytes },
                    interactive = interactive,
                    bottomContentPadding = bottomContentPadding,
                    initialFirstVisibleItemIndex = searchFirstVisibleItemIndex,
                    initialFirstVisibleItemScrollOffset =
                        searchFirstVisibleItemScrollOffset,
                )

            is LibraryRoute.SettingsAbout ->
                SettingsAboutScreen(
                    onOpenLibraries = { title ->
                        onShowOpenSourceLibraries(title)
                    },
                    onDismiss = onDismiss,
                    showRouteHeader = false,
                    topContentPadding =
                        safeContentPadding.calculateTopPadding(),
                )

            is LibraryRoute.OpenSourceLibraries ->
                OpenSourceLibrariesScreen(
                    readCatalogJson = {
                        Res.readBytes("files/aboutlibraries.json")
                            .decodeToString()
                    },
                    onDismiss = onDismiss,
                    showRouteHeader = false,
                    topContentPadding =
                        safeContentPadding.calculateTopPadding(),
                )

            LibraryRoute.Home,
            is LibraryRoute.AlbumDetail,
            is LibraryRoute.ArtistDetail,
            LibraryRoute.NowPlaying,
            LibraryRoute.ClearLibraryDialog,
            LibraryRoute.PlaylistHub,
            is LibraryRoute.PlaylistDetail,
            is LibraryRoute.SmartPlaylistDetail,
            -> Unit

            is LibraryRoute.Onboarding ->
                if (isValidOnboardingPageIndex(route.pageIndex)) {
                    if (interactive &&
                        route.launchMode == OnboardingLaunchMode.FirstRun) {
                        MarkAppStartupDrawn()
                    }
                    OnboardingScreen(
                        pageIndex = route.pageIndex,
                        platform = currentOnboardingPlatform().toGuidance(),
                        saving = onboardingSaving,
                        completionError = onboardingCompletionError,
                        reviewMode =
                            route.launchMode == OnboardingLaunchMode.Review,
                        onBack = {
                            if (route.pageIndex > 0) {
                                onReplaceTop(
                                    LibraryRoute.Onboarding(
                                        route.launchMode, route.pageIndex - 1))
                            } else if (route.launchMode ==
                                OnboardingLaunchMode.Review)
                                onDismiss()
                        },
                        onNext = {
                            if (route.pageIndex < OnboardingPageCount - 1) {
                                onReplaceTop(
                                    LibraryRoute.Onboarding(
                                        route.launchMode, route.pageIndex + 1))
                            }
                        },
                        onSkip = onCompleteOnboarding,
                        onFinish = onCompleteOnboarding,
                        onClose = onCloseOnboarding ?: onDismiss,
                        contentPadding = PaddingValues(),
                    )
                } else {
                    LaunchedEffect(route) { onRejectInvalidOnboarding() }
                    Box(modifier = Modifier.fillMaxSize())
                }
        }
        if (backupHostActive &&
            (route == LibraryRoute.PlaylistHub ||
                route == LibraryRoute.Settings)) {
            PlaylistBackupSettingsHost(
                state = playlistBackupState,
                launcherAvailable = backupDocumentAvailable,
                showEntryActions = false,
                destination =
                    PlaylistFeatureDestination(destinationId.instanceToken),
                appearanceSource = playlistAppearanceSource,
                dismissalPublisher =
                    featureDismissalPublisher(
                        destinationId, registerBackSurface),
                labels =
                    PlaylistBackupSettingsLabels(
                        cancel = stringResource(Res.string.cancel),
                        close = stringResource(Res.string.close),
                    ),
                onExport = onExportPlaylists,
                onOpen = onOpenPlaylistBackup,
                staticPlaylists = playlistState.confirmedSnapshot.playlists,
                onExportPlaylistFormat = onExportPlaylistFormat,
                onOpenPlaylistFormat = onOpenPlaylistFormat,
                onAction = onPlaylistBackupAction,
                onDismissPreview = {
                    onPlaylistBackupAction(
                        PlaylistBackupUiAction.DismissPreview)
                },
                onConfirmPreview = onConfirmPlaylistBackup,
                onDismissResult = {
                    onPlaylistBackupAction(PlaylistBackupUiAction.DismissResult)
                },
            )
        }
    }
}
