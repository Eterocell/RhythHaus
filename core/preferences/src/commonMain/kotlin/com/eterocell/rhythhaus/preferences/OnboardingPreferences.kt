package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart

/** Current onboarding schema version persisted on completion. */
public const val CURRENT_ONBOARDING_SCHEMA_VERSION: Int = 1

private val CompletedSchemaVersionKey =
    intPreferencesKey("completed_schema_version")

private fun Preferences.completedSchemaVersion(): Int =
    asMap()
        .entries
        .firstOrNull { it.key.name == CompletedSchemaVersionKey.name }
        ?.value as? Int ?: 0

/** Eligibility state for first-run onboarding. */
public enum class OnboardingEligibility {
    /** Waiting for the persisted onboarding status to load. */
    Loading,
    /** Onboarding has not been completed for the current schema version. */
    Required,
    /** Onboarding is complete for the current schema version. */
    Completed,
}

/** Persists whether the user has completed onboarding. */
public interface OnboardingPreferenceStore {
    /**
     * Emits onboarding eligibility starting with
     * [OnboardingEligibility.Loading].
     */
    public val eligibility: Flow<OnboardingEligibility>

    /** Records completion for [CURRENT_ONBOARDING_SCHEMA_VERSION]. */
    public suspend fun markCurrentVersionCompleted()
}

/** DataStore-backed implementation of [OnboardingPreferenceStore]. */
public class DataStoreOnboardingPreferenceStore(
    private val dataStore: DataStore<Preferences>,
) : OnboardingPreferenceStore {
    private val completionConfirmed = MutableStateFlow(false)

    override val eligibility: Flow<OnboardingEligibility> =
        dataStore.data
            .catch { failure ->
                if (failure is CancellationException) throw failure
                emit(emptyPreferences())
            }
            .combine(completionConfirmed) { preferences, completed ->
                if (completed ||
                    preferences.completedSchemaVersion() >=
                        CURRENT_ONBOARDING_SCHEMA_VERSION) {
                    OnboardingEligibility.Completed
                } else {
                    OnboardingEligibility.Required
                }
            }
            .onStart { emit(OnboardingEligibility.Loading) }

    override suspend fun markCurrentVersionCompleted() {
        dataStore.edit { preferences ->
            val existing = preferences.completedSchemaVersion()
            if (existing < CURRENT_ONBOARDING_SCHEMA_VERSION) {
                preferences[CompletedSchemaVersionKey] =
                    CURRENT_ONBOARDING_SCHEMA_VERSION
            }
        }
        completionConfirmed.value = true
    }
}

private val sharedOnboardingStore: OnboardingPreferenceStore by lazy {
    DataStoreOnboardingPreferenceStore(unifiedPreferencesDataStore())
}

/** Returns the process-owned [OnboardingPreferenceStore]. */
public fun createOnboardingPreferenceStore(): OnboardingPreferenceStore =
    sharedOnboardingStore
