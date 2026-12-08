package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import com.eterocell.rhythhaus.theme.serialized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val ThemeModePreferenceKey = stringPreferencesKey("theme_mode")
private val PaletteIdPreferenceKey = stringPreferencesKey("palette_id")
private val DynamicColorEnabledPreferenceKey =
    booleanPreferencesKey("dynamic_color_enabled")

/**
 * Immutable user-selected appearance settings persisted by
 * [ThemePreferenceStore].
 */
public data class ThemePreferenceState(
    /** Requested system, light, or dark appearance mode. */
    public val mode: RhythHausThemeMode,
    /** Selected curated palette, retained while dynamic colors are enabled. */
    public val paletteId: HausPaletteId,
    /** Whether Android dynamic colors are requested. */
    public val dynamicColorEnabled: Boolean,
)

/** Persists the user's independent appearance choices. */
public interface ThemePreferenceStore {
    /** Emits the latest persisted mode, palette, and dynamic-color request. */
    public val state: Flow<ThemePreferenceState>

    /**
     * Persists the requested appearance mode without changing other choices.
     */
    public suspend fun setMode(mode: RhythHausThemeMode)

    /** Persists the curated palette and disables dynamic colors atomically. */
    public suspend fun setPaletteId(paletteId: HausPaletteId)

    /** Persists whether Android dynamic colors are requested. */
    public suspend fun setDynamicColorEnabled(enabled: Boolean)
}

/** DataStore-backed implementation of [ThemePreferenceStore]. */
public class DataStoreThemePreferenceStore(
    private val dataStore: DataStore<Preferences>,
) : ThemePreferenceStore {
    override val state: Flow<ThemePreferenceState> =
        dataStore.data
            .catch { failure ->
                if (failure is CancellationException) throw failure
                emit(emptyPreferences())
            }
            .map { preferences ->
                ThemePreferenceState(
                    mode =
                        RhythHausThemeMode.fromSerialized(
                            preferences[ThemeModePreferenceKey]),
                    paletteId =
                        HausPaletteId.fromSerialized(
                            preferences[PaletteIdPreferenceKey]),
                    dynamicColorEnabled =
                        preferences[DynamicColorEnabledPreferenceKey] ?: false,
                )
            }

    override suspend fun setMode(mode: RhythHausThemeMode) {
        dataStore.edit { preferences ->
            preferences[ThemeModePreferenceKey] = mode.serialized
        }
    }

    override suspend fun setPaletteId(paletteId: HausPaletteId) {
        dataStore.edit { preferences ->
            preferences[PaletteIdPreferenceKey] = paletteId.serialized
            preferences[DynamicColorEnabledPreferenceKey] = false
        }
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[DynamicColorEnabledPreferenceKey] = enabled
        }
    }
}

/** Current progress and recoverable failure state for appearance writes. */
public data class ThemePreferenceWriteState(
    /** True while a theme preference write is in progress. */
    public val isBusy: Boolean = false,
    /** True when the last appearance write failed and can be retried. */
    public val saveFailed: Boolean = false,
)

/**
 * Serializes appearance writes and retains the last failed action for retry.
 */
public class ThemePreferenceOwner(
    private val store: ThemePreferenceStore,
) {
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow(ThemePreferenceWriteState())
    private var failedAction: Action? = null

    /** Observable write progress and failure state. */
    public val state: StateFlow<ThemePreferenceWriteState> =
        mutableState.asStateFlow()

    /** Persists [mode] serially. */
    public suspend fun selectMode(mode: RhythHausThemeMode) {
        persist(Action.Mode(mode))
    }

    /** Persists [paletteId] serially. */
    public suspend fun selectPalette(paletteId: HausPaletteId) {
        persist(Action.Palette(paletteId))
    }

    /** Persists dynamic-color [enabled] serially. */
    public suspend fun selectDynamicColor(enabled: Boolean) {
        persist(Action.DynamicColor(enabled))
    }

    /** Retries the most recent failed appearance write, if any. */
    public suspend fun retry() {
        mutex.withLock {
            val action = failedAction ?: return@withLock
            persistLocked(action)
        }
        currentCoroutineContext().ensureActive()
    }

    private suspend fun persist(action: Action) {
        mutex.withLock { persistLocked(action) }
        currentCoroutineContext().ensureActive()
    }

    private suspend fun persistLocked(action: Action) {
        withContext(NonCancellable) {
            mutableState.value = ThemePreferenceWriteState(isBusy = true)
            try {
                action.persist(store)
                failedAction = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failedAction = action
            } finally {
                mutableState.value =
                    ThemePreferenceWriteState(saveFailed = failedAction != null)
            }
        }
    }

    private sealed interface Action {
        suspend fun persist(store: ThemePreferenceStore)

        data class Mode(val value: RhythHausThemeMode) : Action {
            override suspend fun persist(store: ThemePreferenceStore) {
                store.setMode(value)
            }
        }

        data class Palette(val value: HausPaletteId) : Action {
            override suspend fun persist(store: ThemePreferenceStore) {
                store.setPaletteId(value)
            }
        }

        data class DynamicColor(val value: Boolean) : Action {
            override suspend fun persist(store: ThemePreferenceStore) {
                store.setDynamicColorEnabled(value)
            }
        }
    }
}

private val sharedThemeStore: ThemePreferenceStore by lazy {
    DataStoreThemePreferenceStore(unifiedPreferencesDataStore())
}

/** Returns the process-owned [ThemePreferenceStore]. */
public fun createThemePreferenceStore(): ThemePreferenceStore = sharedThemeStore
