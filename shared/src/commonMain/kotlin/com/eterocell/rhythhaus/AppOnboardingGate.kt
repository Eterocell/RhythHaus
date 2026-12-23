package com.eterocell.rhythhaus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import com.eterocell.rhythhaus.ui.HausStatus
import com.eterocell.rhythhaus.ui.HausStatusKind
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import com.eterocell.rhythhaus.library.ui.OnboardingLaunchMode
import com.eterocell.rhythhaus.preferences.OnboardingEligibility
import com.eterocell.rhythhaus.preferences.OnboardingPreferenceStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import rhythhaus.shared.generated.resources.Res
import rhythhaus.shared.generated.resources.onboarding_loading
import rhythhaus.shared.generated.resources.onboarding_save_failed
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausSpacing

internal data class AppOnboardingPresentation(
    val initialOnboarding: OnboardingLaunchMode?,
    val saving: Boolean,
    val completionError: String?,
    val completeOnboarding: () -> Unit,
)

@Composable
internal fun AppOnboardingGate(
    onboardingPreferenceStore: OnboardingPreferenceStore,
    loadingContent: @Composable () -> Unit,
    content: @Composable (AppOnboardingPresentation) -> Unit,
) {
    val eligibility by
        onboardingPreferenceStore.eligibility.collectAsState(
            OnboardingEligibility.Loading)
    var saving by remember { mutableStateOf(false) }
    var completionError by remember { mutableStateOf<String?>(null) }
    // Localized, non-technical copy: the raw throwable message must never
    // reach the user, and the fallback literal is not translatable.
    val saveFailedMessage = stringResource(Res.string.onboarding_save_failed)
    val scope = rememberCoroutineScope()
    val completeOnboarding: () -> Unit = {
        if (!saving) {
            saving = true
            completionError = null
            scope.launch {
                try {
                    onboardingPreferenceStore.markCurrentVersionCompleted()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    // A fatal Error must propagate: presenting it as a
                    // retryable save failure would hide a real crash.
                    completionError = saveFailedMessage
                } finally {
                    saving = false
                }
            }
        }
    }
    if (eligibility == OnboardingEligibility.Loading) {
        loadingContent()
    } else {
        content(
            AppOnboardingPresentation(
                initialOnboarding =
                    OnboardingLaunchMode.FirstRun.takeIf {
                        eligibility == OnboardingEligibility.Required
                    },
                saving = saving,
                completionError = completionError,
                completeOnboarding = completeOnboarding,
            ),
        )
    }
}

@Composable
internal fun OnboardingLoadingSurface() {
    Box(
        modifier =
            androidx.compose.ui.Modifier.fillMaxSize()
                .testTag("onboarding-loading"),
        contentAlignment = Alignment.Center,
    ) {
        HausStatus(
            stringResource(Res.string.onboarding_loading),
            HausStatusKind.Loading,
            androidx.compose.ui.Modifier.widthIn(max = 480.dp).padding(HausSpacing.lg),
        )
    }
}
