package com.eterocell.rhythhaus.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.GaplessPlaybackMode
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.preferences.AutomaticResumePolicy
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import com.eterocell.rhythhaus.ui.ArtworkCacheClearResult
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.HausVerticalScrollbar
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.RhythHausTopAppBar
import com.eterocell.rhythhaus.ui.hausActionTarget
import com.eterocell.rhythhaus.ui.hausFocusIndicator
import com.eterocell.rhythhaus.ui.rememberArtworkCacheClearAction
import com.eterocell.rhythhaus.ui.supportsHausDesktopPointer
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.settings.generated.resources.Res
import rhythhaus.feature.settings.generated.resources.about
import rhythhaus.feature.settings.generated.resources.automatic_resume_saving
import rhythhaus.feature.settings.generated.resources.clear_artwork_cache
import rhythhaus.feature.settings.generated.resources.clear_artwork_cache_explanation
import rhythhaus.feature.settings.generated.resources.clear_artwork_cache_failure
import rhythhaus.feature.settings.generated.resources.clear_artwork_cache_success
import rhythhaus.feature.settings.generated.resources.configured_folders
import rhythhaus.feature.settings.generated.resources.review_onboarding
import rhythhaus.feature.settings.generated.resources.settings_section_appearance
import rhythhaus.feature.settings.generated.resources.settings_section_information
import rhythhaus.feature.settings.generated.resources.settings_section_maintenance
import rhythhaus.feature.settings.generated.resources.settings_section_playback
import rhythhaus.feature.settings.generated.resources.settings_section_sources
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * Renders the Settings route using cohesive [SettingsUiState] and
 * [SettingsActions] bundles.
 */
@Composable
public fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    playlistBackupContent: @Composable () -> Unit,
    activeScanContent: (@Composable () -> Unit)?,
    scanOutcomeContent: (@Composable () -> Unit)? = null,
    clearLibraryDialog: (@Composable () -> Unit)? = null,
    showRouteHeader: Boolean = true,
    topContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
): Unit =
    SettingsScreen(
        labels = state.labels,
        appearance = state.appearance,
        replayGainMode = state.playback.replayGainMode,
        replayGainBusy = state.playback.replayGainBusy,
        replayGainError = state.playback.replayGainError,
        crossfadeDuration = state.playback.crossfadeDuration,
        crossfadeBusy = state.playback.crossfadeBusy,
        crossfadeError = state.playback.crossfadeError,
        gaplessMode = state.playback.gaplessMode,
        gaplessBusy = state.playback.gaplessBusy,
        gaplessError = state.playback.gaplessError,
        automaticResumePolicy = state.playback.automaticResumePolicy,
        automaticResumeBusy = state.playback.automaticResumeBusy,
        automaticResumeError = state.playback.automaticResumeError,
        outputStatus = state.playback.outputStatus,
        sources = state.sources,
        sourcePickerActionVisible = state.sourcePickerActionVisible,
        sourcePickerAvailable = state.sourcePickerAvailable,
        importMessage = state.importMessage,
        mutationsEnabled = state.mutationsEnabled,
        hasImportedTracks = state.hasImportedTracks,
        playlistBackupContent = playlistBackupContent,
        activeScanContent = activeScanContent,
        scanOutcomeContent = scanOutcomeContent,
        clearLibraryDialog = clearLibraryDialog,
        notificationRecovery = state.notificationRecovery,
        mediaStoreAudioRecovery = state.mediaStoreAudioRecovery,
        onThemeModeSelected = actions.onThemeModeSelected,
        onPaletteSelected = actions.onPaletteSelected,
        onDynamicColorSelected = actions.onDynamicColorSelected,
        onRetryAppearanceSave = actions.onRetryAppearanceSave,
        onReplayGainModeSelected = actions.onReplayGainModeSelected,
        onCrossfadeDurationSelected = actions.onCrossfadeDurationSelected,
        onGaplessModeSelected = actions.onGaplessModeSelected,
        onAutomaticResumePolicySelected =
            actions.onAutomaticResumePolicySelected,
        onAddMusicFolder = actions.onAddMusicFolder,
        onRescanSource = actions.onRescanSource,
        onRecoverSource = actions.onRecoverSource,
        onRemoveSource = actions.onRemoveSource,
        onRequestClearLibrary = actions.onRequestClearLibrary,
        onAboutClick = actions.onAboutClick,
        onReviewOnboarding = actions.onReviewOnboarding,
        onRequestNotificationPermission =
            actions.onRequestNotificationPermission,
        onOpenNotificationSettings = actions.onOpenNotificationSettings,
        onRequestMediaStoreAudio = actions.onRequestMediaStoreAudio,
        onOpenMediaStoreSettings = actions.onOpenMediaStoreSettings,
        onAddMediaStoreAudio = actions.onAddMediaStoreAudio,
        onDismiss = actions.onDismiss,
        showRouteHeader = showRouteHeader,
        topContentPadding = topContentPadding,
        modifier = modifier,
        listState = listState,
        onExclusiveModalChanged = actions.onExclusiveModalChanged,
    )

/**
 * Renders Settings from scalar state, source projections, callbacks, and
 * caller-owned slots.
 *
 * @param labels Shared-owned wording and actions injected into this screen.
 * @param appearance the authoritative persisted and resolved appearance.
 * @param replayGainMode the last restored or durably accepted normalization
 *   mode.
 * @param replayGainBusy excludes normalization input during restoration or
 *   save.
 * @param replayGainError shows a localized recoverable preference-write error.
 * @param crossfadeDuration the last restored or durably accepted overlap
 *   choice.
 * @param crossfadeBusy excludes overlap input during restoration or save.
 * @param crossfadeError shows a localized recoverable overlap-save error.
 * @param sources the authoritative projection of configured library sources.
 * @param sourcePickerActionVisible whether to render the add-folder action.
 * @param sourcePickerAvailable whether the platform folder picker can launch.
 * @param importMessage transient import feedback, or null when absent.
 * @param mutationsEnabled gates every mutation: disabled controls neither
 *   dispatch nor accept input.
 * @param hasImportedTracks whether imported tracks are present; configured
 *   sources also keep the clear action available.
 * @param playlistBackupContent the playlist-backup settings slot.
 * @param activeScanContent the live scan surface slot, or null while idle.
 * @param scanOutcomeContent the terminal scan-outcome panel slot rendered
 *   directly after [activeScanContent], or null while absent.
 * @param clearLibraryDialog the Shared-owned library-maintenance confirmation
 *   slot for clear or remove-missing actions, rendered only when supplied.
 * @param notificationRecovery the actionable denied host media-notification
 *   permission to recover, or null when no card, action, or accessibility node
 *   may be rendered.
 * @param onThemeModeSelected requests a theme mode without changing selection
 *   optimistically.
 * @param onPaletteSelected requests a curated palette without changing the
 *   persisted projection optimistically.
 * @param onDynamicColorSelected requests a Monet preference write without
 *   changing the persisted projection optimistically.
 * @param onRetryAppearanceSave retries the failed appearance preference write.
 * @param onReplayGainModeSelected requests a mode without changing selection
 *   optimistically; the caller publishes only a successfully saved mode.
 * @param onCrossfadeDurationSelected requests a duration without changing the
 *   accepted selection optimistically.
 * @param onAddMusicFolder dispatches the add-folder action.
 * @param onRescanSource dispatches a rescan with the source id.
 * @param onRecoverSource dispatches a lost-access recovery (folder re-pick)
 *   with the source id whose access is lost.
 * @param onRemoveSource dispatches a removal with the source id.
 * @param onRequestClearLibrary requests the Shared clear-library confirmation.
 * @param onAboutClick supplies the feature-localized About route title to the
 *   host when opening the About page.
 * @param onReviewOnboarding navigates to the onboarding review page.
 * @param onRequestNotificationPermission re-requests host notification
 *   permission for the [MediaNotificationRecovery.Requestable] variant.
 * @param onOpenNotificationSettings opens the host notification settings for
 *   the [MediaNotificationRecovery.SettingsRequired] variant.
 * @param onDismiss navigates back.
 * @param modifier applied to the root container.
 * @param onExclusiveModalChanged reports foreground destructive confirmations.
 */
@Composable
public fun SettingsScreen(
    labels: SettingsSharedLabels,
    appearance: SettingsAppearanceState,
    replayGainMode: ReplayGainMode,
    replayGainBusy: Boolean,
    replayGainError: Boolean,
    crossfadeDuration: CrossfadeDuration,
    crossfadeBusy: Boolean,
    crossfadeError: Boolean,
    gaplessMode: GaplessPlaybackMode = GaplessPlaybackMode.Off,
    gaplessBusy: Boolean = false,
    gaplessError: Boolean = false,
    automaticResumePolicy: AutomaticResumePolicy =
        AutomaticResumePolicy.FollowSystemRecommendation,
    automaticResumeBusy: Boolean = false,
    automaticResumeError: Boolean = false,
    outputStatus: String? = null,
    sources: List<SettingsSourceItem>,
    sourcePickerActionVisible: Boolean,
    sourcePickerAvailable: Boolean,
    importMessage: String?,
    mutationsEnabled: Boolean,
    hasImportedTracks: Boolean,
    playlistBackupContent: @Composable () -> Unit,
    activeScanContent: (@Composable () -> Unit)?,
    scanOutcomeContent: (@Composable () -> Unit)? = null,
    clearLibraryDialog: (@Composable () -> Unit)?,
    notificationRecovery: MediaNotificationRecovery?,
    mediaStoreAudioRecovery: MediaStoreAudioRecovery? = null,
    onThemeModeSelected: (RhythHausThemeMode) -> Unit,
    onPaletteSelected: (HausPaletteId) -> Unit,
    onDynamicColorSelected: (Boolean) -> Unit,
    onRetryAppearanceSave: () -> Unit,
    onReplayGainModeSelected: (ReplayGainMode) -> Unit,
    onCrossfadeDurationSelected: (CrossfadeDuration) -> Unit,
    onGaplessModeSelected: (GaplessPlaybackMode) -> Unit = {},
    onAutomaticResumePolicySelected: (AutomaticResumePolicy) -> Unit = {},
    onAddMusicFolder: () -> Unit,
    onRescanSource: (String) -> Unit,
    onRecoverSource: (String) -> Unit,
    onRemoveSource: (String) -> Unit,
    onRequestClearLibrary: () -> Unit,
    onAboutClick: (String) -> Unit,
    onReviewOnboarding: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRequestMediaStoreAudio: () -> Unit = {},
    onOpenMediaStoreSettings: () -> Unit = {},
    onAddMediaStoreAudio: () -> Unit = {},
    onDismiss: () -> Unit,
    showRouteHeader: Boolean = true,
    topContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    onExclusiveModalChanged: (Boolean) -> Unit = {},
) {
    var sourcePendingRemoval by remember {
        mutableStateOf<SettingsSourceItem?>(null)
    }
    var sourceRemovalConfirmationToken by remember {
        mutableStateOf<Any?>(null)
    }
    var sourceRemovalInFlight by remember { mutableStateOf(false) }
    val currentMutationsEnabled by rememberUpdatedState(mutationsEnabled)
    val currentRemoveSource by rememberUpdatedState(onRemoveSource)
    val currentModalCallback by rememberUpdatedState(onExclusiveModalChanged)
    // Report modal visibility only when it changes; SideEffect would re-run the
    // callback on every recomposition of this screen.
    val exclusiveModalVisible =
        clearLibraryDialog != null || sourcePendingRemoval != null
    LaunchedEffect(exclusiveModalVisible) {
        currentModalCallback(exclusiveModalVisible)
    }
    DisposableEffect(Unit) {
        onDispose { currentModalCallback(false) }
    }
    val policy = CompactSettingsLayoutPolicy
    // rememberLazyListState is a composition-scoped slot; calling it only when
    // listState is null would change the slot structure between compositions.
    val fallbackListState = rememberLazyListState()
    val effectiveListState = listState ?: fallbackListState
    val clearArtworkCache = rememberArtworkCacheClearAction()
    val cacheScope = rememberCoroutineScope()
    var cacheMessage by remember { mutableStateOf<String?>(null) }
    var cacheBusy by remember { mutableStateOf(false) }
    val cacheSuccessMessage =
        stringResource(Res.string.clear_artwork_cache_success)
    val cacheFailureMessage =
        stringResource(Res.string.clear_artwork_cache_failure)
    val cacheBusyLabel = stringResource(Res.string.automatic_resume_saving)
    Box(
        modifier
            .fillMaxSize()
            .background(HausColors.current.background)
            .testTag(SettingsRootTestTag)) {
            Box(
                Modifier.matchParentSize()
                    .testTag(SettingsPointerShieldTestTag)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes
                                    .forEach {
                                        it.consume()
                                    }
                            }
                        }
                    })
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = HausColors.current.background) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = HausColors.current.background,
                        contentWindowInsets = WindowInsets(0.dp)) {
                            Box {
                                LazyColumn(
                                    state = effectiveListState,
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .wrapContentWidth(
                                                Alignment.CenterHorizontally)
                                            .widthIn(
                                                max = SettingsContentMaxWidth)
                                            .fillMaxSize()
                                            .testTag(SettingsListTestTag)
                                            .padding(top = topContentPadding)
                                            .padding(
                                                horizontal =
                                                    policy
                                                        .horizontalPagePadding,
                                                vertical =
                                                    policy.verticalPagePadding),
                                    contentPadding =
                                        PaddingValues(
                                            bottom =
                                                policy.bottomContentPadding),
                                    verticalArrangement =
                                        Arrangement.spacedBy(
                                            policy.itemSpacing),
                                ) {
                                    if (showRouteHeader) {
                                        item {
                                            RhythHausTopAppBar(
                                                labels.title,
                                                onDismiss,
                                                titlePadding =
                                                    policy.topBarTitlePadding,
                                                navigationIconPadding =
                                                    policy
                                                        .topBarNavigationIconPadding)
                                        }
                                    }
                                    item(key = SettingsSectionAppearanceTag) {
                                        SettingsSectionHeading(
                                            stringResource(
                                                Res.string
                                                    .settings_section_appearance),
                                            SettingsSectionAppearanceTag)
                                    }
                                    item {
                                        AppearancePreferences(
                                            appearance = appearance,
                                            onThemeModeSelected =
                                                onThemeModeSelected,
                                            onPaletteSelected =
                                                onPaletteSelected,
                                            onDynamicColorSelected =
                                                onDynamicColorSelected,
                                            onRetryAppearanceSave =
                                                onRetryAppearanceSave,
                                            modalVisible =
                                                clearLibraryDialog != null ||
                                                    sourcePendingRemoval !=
                                                        null,
                                            policy
                                                .appearanceHorizontalInsidePadding,
                                            policy
                                                .appearanceVerticalInsidePadding)
                                    }
                                    item(key = SettingsSectionPlaybackTag) {
                                        SettingsSectionHeading(
                                            stringResource(
                                                Res.string
                                                    .settings_section_playback),
                                            SettingsSectionPlaybackTag)
                                    }
                                    notificationRecovery?.let { variant ->
                                        item {
                                            MediaNotificationRecoveryCard(
                                                variant,
                                                onRequestNotificationPermission,
                                                onOpenNotificationSettings)
                                        }
                                    }
                                    item {
                                        ReplayGainPreference(
                                            current = replayGainMode,
                                            busy = replayGainBusy,
                                            modalVisible =
                                                clearLibraryDialog != null ||
                                                    sourcePendingRemoval !=
                                                        null,
                                            saveFailed = replayGainError,
                                            onSelected =
                                                onReplayGainModeSelected)
                                    }
                                    item {
                                        CrossfadePreference(
                                            current = crossfadeDuration,
                                            busy = crossfadeBusy,
                                            modalVisible =
                                                clearLibraryDialog != null ||
                                                    sourcePendingRemoval !=
                                                        null,
                                            saveFailed = crossfadeError,
                                            onSelected =
                                                onCrossfadeDurationSelected)
                                    }
                                    item {
                                        GaplessPreference(
                                            current = gaplessMode,
                                            busy = gaplessBusy,
                                            modalVisible =
                                                clearLibraryDialog != null ||
                                                    sourcePendingRemoval !=
                                                        null,
                                            saveFailed = gaplessError,
                                            onSelected = onGaplessModeSelected)
                                    }
                                    item {
                                        AutomaticResumePreference(
                                            sectionTitle =
                                                labels.outputSettings,
                                            current = automaticResumePolicy,
                                            busy = automaticResumeBusy,
                                            modalVisible =
                                                clearLibraryDialog != null ||
                                                    sourcePendingRemoval !=
                                                        null,
                                            saveFailed = automaticResumeError,
                                            onSelected =
                                                onAutomaticResumePolicySelected,
                                        )
                                    }
                                    item {
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .padding(horizontal = 2.dp),
                                            verticalArrangement =
                                                Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    labels.outputStatusTitle,
                                                    color =
                                                        HausColors.current
                                                            .textPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight =
                                                        FontWeight.Bold)
                                                Text(
                                                    outputStatus
                                                        ?: labels
                                                            .outputStatusUnavailable,
                                                    modifier =
                                                        Modifier.testTag(
                                                            "settings-output-status"),
                                                    color =
                                                        HausColors.current
                                                            .textSecondary,
                                                    fontSize = 13.sp)
                                            }
                                    }
                                    item(key = SettingsSectionSourcesTag) {
                                        SettingsSectionHeading(
                                            stringResource(
                                                Res.string
                                                    .settings_section_sources),
                                            SettingsSectionSourcesTag)
                                    }
                                    mediaStoreAudioRecovery?.let { variant ->
                                        item {
                                            MediaStoreAudioRecoveryCard(
                                                variant = variant,
                                                enabled = mutationsEnabled,
                                                onRequest =
                                                    onRequestMediaStoreAudio,
                                                onOpenSettings =
                                                    onOpenMediaStoreSettings,
                                                onAdd = onAddMediaStoreAudio,
                                            )
                                        }
                                    }
                                    activeScanContent?.let { content ->
                                        item { content() }
                                    }
                                    scanOutcomeContent?.let { item { it() } }
                                    if (sources.isNotEmpty()) {
                                        item {
                                            Text(
                                                stringResource(
                                                    Res.string
                                                        .configured_folders),
                                                color =
                                                    HausColors.current
                                                        .textSecondary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold)
                                        }
                                        items(
                                            sources,
                                            key = SettingsSourceItem::id) {
                                                source ->
                                                ConfiguredSourceRow(
                                                    source,
                                                    mutationsEnabled,
                                                    {
                                                        onRescanSource(
                                                            source.id)
                                                    },
                                                    onRecover = {
                                                        onRecoverSource(
                                                            source.id)
                                                    }) {
                                                        if (currentMutationsEnabled) {
                                                            sourceRemovalInFlight =
                                                                false
                                                            sourceRemovalConfirmationToken =
                                                                Any()
                                                            sourcePendingRemoval =
                                                                source
                                                        }
                                                    }
                                            }
                                    }
                                    if (sourcePickerActionVisible)
                                        item {
                                            val pickerEnabled =
                                                sourcePickerAvailable &&
                                                    mutationsEnabled
                                            val pickerLabel =
                                                if (sourcePickerAvailable) {
                                                    labels.addMusicFolder
                                                } else {
                                                    labels
                                                        .folderPickerUnavailable
                                                }
                                            val pickerModifier =
                                                Modifier.fillMaxWidth()
                                                    .height(48.dp)
                                            if (!pickerEnabled) {
                                                Box(
                                                    pickerModifier
                                                        .testTag(
                                                            SettingsPickerTestTag)
                                                        .clearAndSetSemantics {
                                                            contentDescription =
                                                                pickerLabel
                                                            disabled()
                                                        }) {
                                                        Button(
                                                            onClick =
                                                                onAddMusicFolder,
                                                            enabled = false,
                                                            modifier =
                                                                pickerModifier,
                                                            cornerRadius =
                                                                16.dp,
                                                            colors =
                                                                ButtonDefaults
                                                                    .buttonColors(
                                                                        color =
                                                                            HausColors
                                                                                .current
                                                                                .textPrimary,
                                                                        contentColor =
                                                                            HausColors
                                                                                .current
                                                                                .background,
                                                                        disabledColor =
                                                                            HausColors
                                                                                .current
                                                                                .textSecondary
                                                                                .copy(
                                                                                    alpha =
                                                                                        .28f),
                                                                        disabledContentColor =
                                                                            HausColors
                                                                                .current
                                                                                .textSecondary)) {
                                                                Text(
                                                                    pickerLabel,
                                                                    fontSize =
                                                                        14.sp,
                                                                    fontWeight =
                                                                        FontWeight
                                                                            .Bold)
                                                            }
                                                    }
                                            } else
                                                Button(
                                                    onClick = onAddMusicFolder,
                                                    enabled = true,
                                                    modifier =
                                                        pickerModifier.testTag(
                                                            SettingsPickerTestTag),
                                                    cornerRadius = 16.dp,
                                                    colors =
                                                        ButtonDefaults
                                                            .buttonColors(
                                                                color =
                                                                    HausColors
                                                                        .current
                                                                        .textPrimary,
                                                                contentColor =
                                                                    HausColors
                                                                        .current
                                                                        .background,
                                                                disabledColor =
                                                                    HausColors
                                                                        .current
                                                                        .textSecondary
                                                                        .copy(
                                                                            alpha =
                                                                                .28f),
                                                                disabledContentColor =
                                                                    HausColors
                                                                        .current
                                                                        .textSecondary)) {
                                                        Text(
                                                            pickerLabel,
                                                            fontSize = 14.sp,
                                                            fontWeight =
                                                                FontWeight.Bold)
                                                    }
                                        }
                                    importMessage?.let { message ->
                                        item {
                                            Text(
                                                message,
                                                color =
                                                    HausColors.current
                                                        .textSecondary,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    item(key = SettingsSectionMaintenanceTag) {
                                        SettingsSectionHeading(
                                            stringResource(
                                                Res.string
                                                    .settings_section_maintenance),
                                            SettingsSectionMaintenanceTag)
                                    }
                                    item { playlistBackupContent() }

                                    if (hasImportedTracks ||
                                        sources.isNotEmpty())
                                        item {
                                            val clearModifier =
                                                Modifier.fillMaxWidth()
                                                    .height(48.dp)
                                            if (!mutationsEnabled) {
                                                Box(
                                                    clearModifier
                                                        .testTag(
                                                            SettingsClearTestTag)
                                                        .clearAndSetSemantics {
                                                            contentDescription =
                                                                labels
                                                                    .clearLibrary
                                                            disabled()
                                                        }) {
                                                        Button(
                                                            onClick =
                                                                onRequestClearLibrary,
                                                            enabled = false,
                                                            modifier =
                                                                clearModifier,
                                                            cornerRadius =
                                                                16.dp,
                                                            colors =
                                                                ButtonDefaults
                                                                    .buttonColors(
                                                                        color =
                                                                            HausColors
                                                                                .current
                                                                                .errorContainer,
                                                                        contentColor =
                                                                            HausColors
                                                                                .current
                                                                                .error,
                                                                        disabledColor =
                                                                            HausColors
                                                                                .current
                                                                                .errorContainer,
                                                                        disabledContentColor =
                                                                            HausColors
                                                                                .current
                                                                                .error)) {
                                                                Text(
                                                                    labels
                                                                        .clearLibrary,
                                                                    fontSize =
                                                                        14.sp,
                                                                    fontWeight =
                                                                        FontWeight
                                                                            .Bold)
                                                            }
                                                    }
                                            } else
                                                Button(
                                                    onClick =
                                                        onRequestClearLibrary,
                                                    enabled = true,
                                                    modifier =
                                                        clearModifier.testTag(
                                                            SettingsClearTestTag),
                                                    cornerRadius = 16.dp,
                                                    colors =
                                                        ButtonDefaults
                                                            .buttonColors(
                                                                color =
                                                                    HausColors
                                                                        .current
                                                                        .errorContainer,
                                                                contentColor =
                                                                    HausColors
                                                                        .current
                                                                        .error)) {
                                                        Text(
                                                            labels.clearLibrary,
                                                            fontSize = 14.sp,
                                                            fontWeight =
                                                                FontWeight.Bold)
                                                    }
                                        }
                                    item {
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .background(
                                                    HausColors.current.surface
                                                        .copy(alpha = .54f),
                                                    RoundedCornerShape(16.dp))
                                                .border(
                                                    1.dp,
                                                    HausColors.current.divider,
                                                    RoundedCornerShape(16.dp))
                                                .padding(14.dp),
                                            verticalArrangement =
                                                Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    stringResource(
                                                        Res.string
                                                            .clear_artwork_cache),
                                                    color =
                                                        HausColors.current
                                                            .textPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight =
                                                        FontWeight.Bold)
                                                Text(
                                                    stringResource(
                                                        Res.string
                                                            .clear_artwork_cache_explanation),
                                                    color =
                                                        HausColors.current
                                                            .textSecondary,
                                                    fontSize = 12.sp)
                                                Button(
                                                    onClick = {
                                                        if (!cacheBusy) {
                                                            cacheBusy = true
                                                            cacheMessage = null
                                                            cacheScope.launch {
                                                                try {
                                                                    cacheMessage =
                                                                        when (clearArtworkCache()) {
                                                                            ArtworkCacheClearResult
                                                                                .Success ->
                                                                                cacheSuccessMessage
                                                                            ArtworkCacheClearResult
                                                                                .Failure ->
                                                                                cacheFailureMessage
                                                                        }
                                                                } finally {
                                                                    // An
                                                                    // exception,
                                                                    // or a
                                                                    // cancellation
                                                                    // that
                                                                    // escapes
                                                                    // the
                                                                    // action,
                                                                    // must
                                                                    // not leave
                                                                    // the
                                                                    // control
                                                                    // disabled
                                                                    // for
                                                                    // the rest
                                                                    // of
                                                                    // the
                                                                    // route's
                                                                    // lifetime.
                                                                    cacheBusy =
                                                                        false
                                                                }
                                                            }
                                                        }
                                                    },
                                                    enabled =
                                                        !cacheBusy &&
                                                            clearLibraryDialog ==
                                                                null &&
                                                            sourcePendingRemoval ==
                                                                null,
                                                    modifier =
                                                        Modifier.fillMaxWidth()
                                                            .height(48.dp)) {
                                                        Text(
                                                            if (cacheBusy)
                                                                cacheBusyLabel
                                                            else
                                                                stringResource(
                                                                    Res.string
                                                                        .clear_artwork_cache),
                                                            fontWeight =
                                                                FontWeight.Bold)
                                                    }
                                                cacheMessage?.let { message ->
                                                    Text(
                                                        message,
                                                        modifier =
                                                            Modifier.semantics {
                                                                liveRegion =
                                                                    LiveRegionMode
                                                                        .Polite
                                                            },
                                                        color =
                                                            HausColors.current
                                                                .textSecondary,
                                                        fontSize = 12.sp)
                                                }
                                            }
                                    }
                                    item(key = SettingsSectionInformationTag) {
                                        SettingsSectionHeading(
                                            stringResource(
                                                Res.string
                                                    .settings_section_information),
                                            SettingsSectionInformationTag)
                                    }
                                    item {
                                        ReviewOnboardingRow(onReviewOnboarding)
                                    }
                                    item {
                                        val aboutTitle =
                                            stringResource(Res.string.about)
                                        AboutRow { onAboutClick(aboutTitle) }
                                    }
                                }
                                if (supportsHausDesktopPointer &&
                                    LocalHausDesktopDensity.current) {
                                    HausVerticalScrollbar(
                                        effectiveListState,
                                        Modifier.align(Alignment.CenterEnd))
                                }
                            }
                        }
                }
            clearLibraryDialog?.invoke()
            sourcePendingRemoval?.let { source ->
                val confirmation = sourceRemovalConfirmationToken
                if (confirmation != null) {
                    RemoveSourceDialog(
                        source = source,
                        labels = labels,
                        mutationsEnabled =
                            mutationsEnabled && !sourceRemovalInFlight,
                        onDismiss = {
                            if (sourceRemovalConfirmationToken ===
                                confirmation && !sourceRemovalInFlight) {
                                sourcePendingRemoval = null
                                sourceRemovalConfirmationToken = null
                            }
                        },
                        onConfirm = {
                            if (sourceRemovalConfirmationToken ===
                                confirmation &&
                                !sourceRemovalInFlight &&
                                currentMutationsEnabled) {
                                sourceRemovalInFlight = true
                                try {
                                    currentRemoveSource(source.id)
                                } catch (failure: Throwable) {
                                    if (sourceRemovalConfirmationToken ===
                                        confirmation) {
                                        sourceRemovalInFlight = false
                                    }
                                    throw failure
                                }
                                if (sourceRemovalConfirmationToken ===
                                    confirmation) {
                                    sourcePendingRemoval = null
                                    sourceRemovalConfirmationToken = null
                                    sourceRemovalInFlight = false
                                }
                            }
                        },
                    )
                }
            }
        }
}

@Composable
private fun SettingsSectionHeading(label: String, tag: String) {
    Text(
        label,
        modifier =
            Modifier.fillMaxWidth()
                .padding(top = HausSpacing.lg)
                .testTag(tag)
                .semantics { heading() }
                .padding(bottom = HausSpacing.sm),
        color = HausColors.current.textPrimary,
        style = HausTypography.section)
}

@Composable
private fun ReviewOnboardingRow(onClick: () -> Unit) {
    val label = stringResource(Res.string.review_onboarding)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = hausActionTarget)
            .hausFocusIndicator(shape = RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(SettingsReviewOnboardingTestTag)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Default.Info,
            null,
            tint = HausColors.current.textPrimary,
            modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            Modifier.weight(1f),
            HausColors.current.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            null,
            tint = HausColors.current.textSecondary,
            modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun AboutRow(onClick: () -> Unit) =
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = hausActionTarget)
            .hausFocusIndicator(shape = RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(SettingsAboutTestTag)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RhythHausAppIcon(
            Modifier.size(22.dp)
                .clip(RoundedCornerShape(HausShapes.artwork))
                .testTag("settings-about-app-icon"))
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(Res.string.about),
            Modifier.weight(1f),
            HausColors.current.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold)
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            null,
            tint = HausColors.current.textSecondary,
            modifier = Modifier.size(22.dp))
    }
