package com.eterocell.rhythhaus.settings

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.GaplessPlaybackMode
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.preferences.AutomaticResumePolicy
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.RhythHausThemeMode

internal val SettingsAppearanceShape = RoundedCornerShape(12.dp)

/** Shared-owned wording and actions injected into [SettingsScreen]. */
public data class SettingsSharedLabels(
    /** Settings route title resolved by Shared. */
    public val title: String,
    /** Shared-owned add-folder action wording. */
    public val addMusicFolder: String,
    /** Shared-owned unavailable-picker wording. */
    public val folderPickerUnavailable: String,
    /** Shared-owned clear-library action wording. */
    public val clearLibrary: String,
    /** Shared-owned generic cancellation wording. */
    public val cancel: String,
    /** Shared-owned generic removal wording. */
    public val remove: String,
    /** Shared-owned output section wording. */
    public val outputSettings: String = "Output and session",
    /** Current output heading. */
    public val outputStatusTitle: String = "Current audio output",
    /** Output state shown when the host cannot identify a route. */
    public val outputStatusUnavailable: String = "Active output unavailable",
)

/** Host-neutral recovery state for the optional device-audio source. */
public enum class MediaStoreAudioRecovery {
    /** Access is available and the user can explicitly register the source. */
    Add,
    /** The host can request audio permission. */
    Requestable,
    /** Permission recovery requires system app settings. */
    SettingsRequired,
}

/**
 * Immutable, feature-safe rendering projection for one authoritative Library
 * source.
 */
public data class SettingsSourceItem(
    /** Stable source identifier returned to Shared callbacks. */
    public val id: String,
    /** User-visible source name already selected by Shared. */
    public val displayName: String,
    /** Whether the source remains accessible to the platform. */
    public val accessAvailable: Boolean,
    /** Whether the source has completed at least one scan. */
    public val hasBeenScanned: Boolean,
    /** Number of currently indexed tracks attributed to this source. */
    public val trackCount: Int,
)

/**
 * Feature-safe projection of a denied host media-notification permission.
 *
 * Settings renders its recovery card only for these two actionable denied
 * variants; an unavailable, granted, or non-Android permission surface never
 * reaches this screen. The projection carries no Android or Shared framework
 * type, so the feature stays host-neutral.
 */
public enum class MediaNotificationRecovery {
    /** The host permission dialog can be requested again. */
    Requestable,

    /** Only the host notification settings can restore the permission. */
    SettingsRequired,
}

internal enum class SettingsSourceAccess {
    Available,
    Lost,
}

internal enum class SettingsSourceScan {
    NeverScanned,
    HasBeenScanned,
}

internal data class SettingsSourcePresentation(
    val displayNameFallbackRequired: Boolean,
    val access: SettingsSourceAccess,
    val scan: SettingsSourceScan,
)

internal fun SettingsSourceItem.presentation(): SettingsSourcePresentation =
    SettingsSourcePresentation(
        displayNameFallbackRequired = displayName.isBlank(),
        access =
            if (accessAvailable) SettingsSourceAccess.Available
            else SettingsSourceAccess.Lost,
        scan =
            if (hasBeenScanned) SettingsSourceScan.HasBeenScanned
            else SettingsSourceScan.NeverScanned)

internal data class SettingsLayoutPolicy(
    val horizontalPagePadding: Dp,
    val verticalPagePadding: Dp,
    val itemSpacing: Dp,
    val bottomContentPadding: Dp,
    val topBarTitlePadding: Dp,
    val topBarNavigationIconPadding: Dp,
    val appearanceHorizontalInsidePadding: Dp,
    val appearanceVerticalInsidePadding: Dp,
)

internal val CompactSettingsLayoutPolicy =
    SettingsLayoutPolicy(16.dp, 8.dp, 12.dp, 8.dp, 0.dp, 0.dp, 0.dp, 16.dp)
internal val SettingsContentMaxWidth = 720.dp
internal const val SettingsPickerTestTag = "settings-picker"
internal const val SettingsClearTestTag = "settings-clear"
internal const val SettingsAboutTestTag = "settings-about"
internal const val SettingsReviewOnboardingTestTag =
    "settings-review-onboarding"
internal const val SettingsRescanPrefix = "settings-rescan-"
internal const val SettingsRecoverPrefix = "settings-recover-"
internal const val SettingsRemovePrefix = "settings-remove-"
internal const val SettingsRemoveConfirmTestTag = "settings-remove-confirm"
internal const val SettingsRemoveDismissTestTag = "settings-remove-dismiss"
internal const val SettingsRootTestTag = "settings-root"
internal const val SettingsNotificationRecoveryTestTag =
    "settings-notification-recovery"
internal const val SettingsPointerShieldTestTag = "settings-pointer-shield"
internal const val SettingsListTestTag = "settings-list"
internal const val SettingsThemeTestTag = "settings-theme"
internal const val SettingsReplayGainPrefix = "settings-replaygain-"
internal const val SettingsReplayGainExplanationTestTag =
    "settings-replaygain-explanation"
internal const val SettingsReplayGainSavingTestTag =
    "settings-replaygain-saving"
internal const val SettingsReplayGainErrorTestTag = "settings-replaygain-error"
internal const val SettingsCrossfadePrefix = "settings-crossfade-"
internal const val SettingsCrossfadeExplanationTestTag =
    "settings-crossfade-explanation"
internal const val SettingsCrossfadeSavingTestTag = "settings-crossfade-saving"
internal const val SettingsCrossfadeErrorTestTag = "settings-crossfade-error"
internal const val SettingsGaplessPrefix = "settings-gapless-"
internal const val SettingsSectionAppearanceTag = "settings-section-appearance"
internal const val SettingsSectionPlaybackTag = "settings-section-playback"
internal const val SettingsSectionSourcesTag = "settings-section-sources"
internal const val SettingsSectionMaintenanceTag =
    "settings-section-maintenance"
internal const val SettingsSectionInformationTag =
    "settings-section-information"

/** Cohesive playback preference state rendered by [SettingsScreen]. */
public data class SettingsPlaybackState(
    /** Current accepted ReplayGain mode. */
    public val replayGainMode: ReplayGainMode = ReplayGainMode.Off,
    /** Whether ReplayGain persistence is busy. */
    public val replayGainBusy: Boolean = false,
    /** Whether the last ReplayGain write failed. */
    public val replayGainError: Boolean = false,
    /** Current accepted crossfade duration. */
    public val crossfadeDuration: CrossfadeDuration = CrossfadeDuration.Off,
    /** Whether crossfade persistence is busy. */
    public val crossfadeBusy: Boolean = false,
    /** Whether the last crossfade write failed. */
    public val crossfadeError: Boolean = false,
    /** Current accepted gapless playback mode. */
    public val gaplessMode: GaplessPlaybackMode = GaplessPlaybackMode.Off,
    /** Whether gapless persistence is busy. */
    public val gaplessBusy: Boolean = false,
    /** Whether the last gapless write failed. */
    public val gaplessError: Boolean = false,
    /** Current accepted automatic-resume policy. */
    public val automaticResumePolicy: AutomaticResumePolicy =
        AutomaticResumePolicy.FollowSystemRecommendation,
    /** Whether automatic-resume persistence is busy. */
    public val automaticResumeBusy: Boolean = false,
    /** Whether the last automatic-resume write failed. */
    public val automaticResumeError: Boolean = false,
    /** Human-readable current audio output description, if known. */
    public val outputStatus: String? = null,
)

/** Cohesive UI state bundle for [SettingsScreen]. */
public data class SettingsUiState(
    /** Shared-owned labels injected by the host. */
    public val labels: SettingsSharedLabels,
    /** Current appearance selection and write status. */
    public val appearance: SettingsAppearanceState,
    /** Current playback preference state. */
    public val playback: SettingsPlaybackState,
    /** Configured library sources. */
    public val sources: List<SettingsSourceItem>,
    /** Whether the add-folder button is shown. */
    public val sourcePickerActionVisible: Boolean,
    /** Whether the platform folder picker is available. */
    public val sourcePickerAvailable: Boolean,
    /** Optional import status banner message. */
    public val importMessage: String? = null,
    /** Whether library/source mutations are currently enabled. */
    public val mutationsEnabled: Boolean = true,
    /** Whether the library currently contains imported tracks. */
    public val hasImportedTracks: Boolean = false,
    /** Optional notification permission recovery state. */
    public val notificationRecovery: MediaNotificationRecovery? = null,
    /** Optional MediaStore audio permission/source recovery state. */
    public val mediaStoreAudioRecovery: MediaStoreAudioRecovery? = null,
)

/** Cohesive action callbacks for [SettingsScreen]. */
public data class SettingsActions(
    /** Selects a theme mode. */
    public val onThemeModeSelected: (RhythHausThemeMode) -> Unit = {},
    /** Selects a curated color palette. */
    public val onPaletteSelected: (HausPaletteId) -> Unit = {},
    /** Toggles Android dynamic color. */
    public val onDynamicColorSelected: (Boolean) -> Unit = {},
    /** Retries a failed appearance save. */
    public val onRetryAppearanceSave: () -> Unit = {},
    /** Selects a ReplayGain mode. */
    public val onReplayGainModeSelected: (ReplayGainMode) -> Unit = {},
    /** Selects a crossfade duration. */
    public val onCrossfadeDurationSelected: (CrossfadeDuration) -> Unit = {},
    /** Selects a gapless playback mode. */
    public val onGaplessModeSelected: (GaplessPlaybackMode) -> Unit = {},
    /** Selects an automatic-resume policy. */
    public val onAutomaticResumePolicySelected:
        (AutomaticResumePolicy) -> Unit =
        {},
    /** Launches the add-folder flow. */
    public val onAddMusicFolder: () -> Unit = {},
    /** Rescans a configured source by ID. */
    public val onRescanSource: (String) -> Unit = {},
    /** Recovers access for a source by ID. */
    public val onRecoverSource: (String) -> Unit = {},
    /** Removes a configured source by ID. */
    public val onRemoveSource: (String) -> Unit = {},
    /** Opens the clear-library confirmation flow. */
    public val onRequestClearLibrary: () -> Unit = {},
    /** Opens the About screen with the localized title. */
    public val onAboutClick: (String) -> Unit = {},
    /** Reopens onboarding. */
    public val onReviewOnboarding: () -> Unit = {},
    /** Requests media notification permission. */
    public val onRequestNotificationPermission: () -> Unit = {},
    /** Opens system notification settings. */
    public val onOpenNotificationSettings: () -> Unit = {},
    /** Requests MediaStore audio permission. */
    public val onRequestMediaStoreAudio: () -> Unit = {},
    /** Opens system app settings for MediaStore audio permission. */
    public val onOpenMediaStoreSettings: () -> Unit = {},
    /** Explicitly registers the MediaStore audio source. */
    public val onAddMediaStoreAudio: () -> Unit = {},
    /** Dismisses the Settings screen. */
    public val onDismiss: () -> Unit = {},
    /** Reports foreground destructive confirmation visibility. */
    public val onExclusiveModalChanged: (Boolean) -> Unit = {},
)
