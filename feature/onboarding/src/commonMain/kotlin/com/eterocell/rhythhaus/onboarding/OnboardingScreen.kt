package com.eterocell.rhythhaus.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.RhythHausTopAppBar
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.onboarding.generated.resources.Res
import rhythhaus.feature.onboarding.generated.resources.action_back
import rhythhaus.feature.onboarding.generated.resources.action_close
import rhythhaus.feature.onboarding.generated.resources.action_finish
import rhythhaus.feature.onboarding.generated.resources.action_next
import rhythhaus.feature.onboarding.generated.resources.action_retry
import rhythhaus.feature.onboarding.generated.resources.action_skip
import rhythhaus.feature.onboarding.generated.resources.body_add_music
import rhythhaus.feature.onboarding.generated.resources.body_formats
import rhythhaus.feature.onboarding.generated.resources.body_local_first
import rhythhaus.feature.onboarding.generated.resources.body_recovery
import rhythhaus.feature.onboarding.generated.resources.error_save
import rhythhaus.feature.onboarding.generated.resources.guidance_android
import rhythhaus.feature.onboarding.generated.resources.guidance_ios
import rhythhaus.feature.onboarding.generated.resources.guidance_macos
import rhythhaus.feature.onboarding.generated.resources.heading_add_music
import rhythhaus.feature.onboarding.generated.resources.heading_formats
import rhythhaus.feature.onboarding.generated.resources.heading_local_first
import rhythhaus.feature.onboarding.generated.resources.heading_recovery
import rhythhaus.feature.onboarding.generated.resources.onboarding_title
import rhythhaus.feature.onboarding.generated.resources.page_progress
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/** Host-neutral platform wording selected by the composition root. */
public enum class OnboardingPlatformGuidance {
    Android,
    IOS,
    MacOS
}

internal enum class OnboardingPage {
    LocalFirst,
    AddMusic,
    ScanAndFormats,
    Recovery
}

internal val onboardingPages = OnboardingPage.entries

/**
 * Page navigation clamps at both ends: callers may pass an index from a
 * restored gesture or a stale back stack, and an out-of-range page would
 * compose an empty screen.
 */
internal fun nextOnboardingPage(index: Int) =
    (index + 1).coerceIn(0, onboardingPages.lastIndex)

internal fun previousOnboardingPage(index: Int) =
    (index - 1).coerceIn(0, onboardingPages.lastIndex)

/** Stable semantics tag for the onboarding root. */
public const val OnboardingRootTestTag: String = "onboarding-root"
/** Stable semantics tag for the current page. */
public const val OnboardingPageTestTag: String = "onboarding-page"
/** Stable semantics tag for the announced current page heading. */
public const val OnboardingHeadingTestTag: String = "onboarding-heading"
/** Stable semantics tag for page progress. */
public const val OnboardingProgressTestTag: String = "onboarding-progress"
/** Stable semantics tag for completion errors. */
public const val OnboardingErrorTestTag: String = "onboarding-error"
/** Stable semantics tag for Back. */
public const val OnboardingBackTestTag: String = "onboarding-back"
/** Stable semantics tag for Next. */
public const val OnboardingNextTestTag: String = "onboarding-next"
/** Stable semantics tag for Skip. */
public const val OnboardingSkipTestTag: String = "onboarding-skip"
/** Stable semantics tag for Finish. */
public const val OnboardingFinishTestTag: String = "onboarding-finish"
/** Stable semantics tag for Close. */
public const val OnboardingCloseTestTag: String = "onboarding-close"
/** Stable semantics tag for retry. */
public const val OnboardingRetryTestTag: String = "onboarding-retry"
/** Stable semantics tag for rendered platform guidance. */
public const val OnboardingGuidanceTestTag: String = "onboarding-guidance"

/**
 * Renders one stateless onboarding page and its host-owned action callbacks.
 *
 * @param pageIndex current page payload
 * @param platform host platform guidance
 * @param saving whether completion is being persisted
 * @param completionError retryable save error, if any
 * @param reviewMode whether this is review rather than first-run mode
 * @param onBack handles Back
 * @param onNext handles Next
 * @param onSkip handles Skip
 * @param onFinish handles Finish
 * @param onClose handles Close
 * @param modifier root modifier
 */
@Composable
public fun OnboardingScreen(
    pageIndex: Int,
    platform: OnboardingPlatformGuidance,
    saving: Boolean,
    completionError: String?,
    reviewMode: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val page = pageIndex.coerceIn(0, onboardingPages.lastIndex)
    val backAvailable = reviewMode || page > 0
    val title = stringResource(Res.string.onboarding_title)
    Surface(
        color = HausColors.current.background,
        modifier = modifier.fillMaxSize().testTag(OnboardingRootTestTag)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Content padding instead of an outer padding modifier: the
                // final item must be able to scroll clear of system insets
                // rather than being clipped by them.
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(HausSpacing.lg),
            ) {
                item {
                    RhythHausTopAppBar(
                        title,
                        // Keep the affordance visible so the header does not
                        // jump, but never navigate away mid-save: the footer
                        // Back is disabled for the same reason.
                        onBack =
                            onBack
                                .takeIf { backAvailable }
                                ?.let { navigateBack ->
                                    { if (!saving) navigateBack() }
                                },
                    )
                }
                item {
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = HausSpacing.xl)
                            .testTag(OnboardingPageTestTag)) {
                            Text(
                                stringResource(
                                    Res.string.page_progress,
                                    page + 1,
                                    onboardingPages.size),
                                Modifier.testTag(OnboardingProgressTestTag),
                                color = HausColors.current.textSecondary,
                                style = HausTypography.label)
                            Text(
                                pageHeading(page),
                                Modifier.padding(top = HausSpacing.lg)
                                    .testTag(OnboardingHeadingTestTag)
                                    .semantics {
                                        heading()
                                        liveRegion = LiveRegionMode.Polite
                                    },
                                color = HausColors.current.textPrimary,
                                style = HausTypography.pageTitle)
                            Text(
                                pageBody(page),
                                Modifier.padding(top = HausSpacing.sm),
                                color = HausColors.current.textPrimary,
                                style = HausTypography.body)
                            if (onboardingPages[page] ==
                                OnboardingPage.AddMusic) {
                                val guidance = platformGuidance(platform)
                                Text(
                                    guidance,
                                    Modifier.fillMaxWidth()
                                        .padding(top = HausSpacing.md)
                                        .background(
                                            HausColors.current.surface,
                                            RoundedCornerShape(
                                                HausShapes.group),
                                        )
                                        .padding(HausSpacing.md)
                                        .testTag(OnboardingGuidanceTestTag),
                                    color = HausColors.current.textSecondary,
                                    style = HausTypography.secondary)
                            }
                        }
                }
                if (completionError != null) {
                    item {
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = HausSpacing.xl)
                                .background(
                                    HausColors.current.errorContainer,
                                    RoundedCornerShape(HausShapes.group),
                                )
                                .padding(HausSpacing.md)
                                .testTag(OnboardingErrorTestTag)
                                .semantics {
                                    liveRegion = LiveRegionMode.Assertive
                                }) {
                                Text(
                                    stringResource(Res.string.error_save),
                                    color = HausColors.current.error,
                                    style = HausTypography.title)
                                Text(
                                    completionError,
                                    color = HausColors.current.error,
                                    style = HausTypography.secondary)
                                action(
                                    onFinish,
                                    !saving,
                                    OnboardingRetryTestTag,
                                    stringResource(Res.string.action_retry),
                                    primary = true,
                                    modifier = Modifier.fillMaxWidth())
                            }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = HausSpacing.xl),
                        horizontalArrangement =
                            Arrangement.spacedBy(HausSpacing.sm),
                    ) {
                        if (reviewMode) {
                            action(
                                onClose,
                                !saving,
                                OnboardingCloseTestTag,
                                stringResource(Res.string.action_close),
                                primary = false)
                            if (page > 0)
                                action(
                                    onBack,
                                    !saving,
                                    OnboardingBackTestTag,
                                    stringResource(Res.string.action_back),
                                    primary = false)
                            if (page < onboardingPages.lastIndex)
                                action(
                                    onNext,
                                    !saving,
                                    OnboardingNextTestTag,
                                    stringResource(Res.string.action_next),
                                    primary = true)
                        } else {
                            if (page > 0)
                                action(
                                    onBack,
                                    !saving,
                                    OnboardingBackTestTag,
                                    stringResource(Res.string.action_back),
                                    primary = false)
                            if (page < onboardingPages.lastIndex)
                                action(
                                    onNext,
                                    !saving,
                                    OnboardingNextTestTag,
                                    stringResource(Res.string.action_next),
                                    primary = true,
                                    // The row must fit narrow screens and long
                                    // localized labels: only the primary action
                                    // grows, the rest size to their content.
                                    modifier = Modifier.weight(1f))
                            if (page == onboardingPages.lastIndex)
                                action(
                                    onFinish,
                                    !saving,
                                    OnboardingFinishTestTag,
                                    stringResource(Res.string.action_finish),
                                    primary = true,
                                    modifier = Modifier.weight(1f))
                            action(
                                onSkip,
                                !saving,
                                OnboardingSkipTestTag,
                                stringResource(Res.string.action_skip),
                                primary = false)
                        }
                    }
                }
            }
        }
}

@Composable
private fun action(
    onClick: () -> Unit,
    enabled: Boolean,
    tag: String,
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp).testTag(tag),
        cornerRadius = HausShapes.control,
        colors =
            ButtonDefaults.buttonColors(
                color =
                    if (primary) HausColors.current.textPrimary
                    else HausColors.current.surface,
                contentColor =
                    if (primary) HausColors.current.background
                    else HausColors.current.textPrimary,
                disabledColor =
                    HausColors.current.textSecondary.copy(alpha = 0.28f),
                disabledContentColor = HausColors.current.textSecondary),
    ) {
        Text(
            label,
            color =
                if (enabled) {
                    if (primary) HausColors.current.background
                    else HausColors.current.textPrimary
                } else HausColors.current.textSecondary,
            style = HausTypography.secondary)
    }
}

@Composable
private fun pageHeading(page: Int): String =
    stringResource(
        when (onboardingPages[page]) {
            OnboardingPage.LocalFirst -> Res.string.heading_local_first
            OnboardingPage.AddMusic -> Res.string.heading_add_music
            OnboardingPage.ScanAndFormats -> Res.string.heading_formats
            OnboardingPage.Recovery -> Res.string.heading_recovery
        })

@Composable
private fun pageBody(page: Int): String {
    val body =
        when (onboardingPages[page]) {
            OnboardingPage.LocalFirst -> Res.string.body_local_first
            OnboardingPage.AddMusic -> Res.string.body_add_music
            OnboardingPage.ScanAndFormats -> Res.string.body_formats
            OnboardingPage.Recovery -> Res.string.body_recovery
        }
    return stringResource(body)
}

@Composable
private fun platformGuidance(platform: OnboardingPlatformGuidance): String =
    when (platform) {
        OnboardingPlatformGuidance.Android ->
            stringResource(Res.string.guidance_android)
        OnboardingPlatformGuidance.IOS ->
            stringResource(Res.string.guidance_ios)
        OnboardingPlatformGuidance.MacOS ->
            stringResource(Res.string.guidance_macos)
    }
