package com.eterocell.rhythhaus.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.GaplessPlaybackMode
import com.eterocell.rhythhaus.ReplayGainMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val ReplayGainModePreferenceKey =
    stringPreferencesKey("replaygain_mode")
private val CrossfadeDurationPreferenceKey =
    stringPreferencesKey("crossfade_duration")
private val GaplessPreferenceKey = stringPreferencesKey("gapless_playback")
private val AutomaticResumePolicyPreferenceKey =
    stringPreferencesKey("automatic_resume_policy")

/**
 * Controls whether playback may follow a platform's interruption resume
 * recommendation.
 */
public enum class AutomaticResumePolicy {
    /** Follow the platform's resume recommendation after interruptions. */
    FollowSystemRecommendation,
    /** Never automatically resume after platform interruptions. */
    Never,
}

// --- ReplayGain ---

/**
 * Durable ReplayGain listener preference; emitted values are never optimistic.
 */
public interface ReplayGainPreferenceStore {
    /** Restored committed mode, defaulting Off when missing or unreadable. */
    public val selectedMode: Flow<ReplayGainMode>

    /** Persists [mode] or throws without accepting the selection. */
    public suspend fun setSelectedMode(mode: ReplayGainMode)
}

/** DataStore-backed implementation of [ReplayGainPreferenceStore]. */
public class DataStoreReplayGainPreferenceStore(
    private val dataStore: DataStore<Preferences>,
) : ReplayGainPreferenceStore {
    override val selectedMode: Flow<ReplayGainMode> =
        dataStore.data
            .catch { failure ->
                if (failure is CancellationException) throw failure
                emit(emptyPreferences())
            }
            .map { preferences ->
                val serialized =
                    preferences
                        .asMap()
                        .entries
                        .firstOrNull {
                            it.key.name == ReplayGainModePreferenceKey.name
                        }
                        ?.value as? String
                ReplayGainMode.fromSerialized(serialized)
            }

    override suspend fun setSelectedMode(mode: ReplayGainMode) {
        dataStore.edit { preferences ->
            preferences[ReplayGainModePreferenceKey] = mode.serialized
        }
    }
}

/** Authoritative ReplayGain projection for UI. */
public data class ReplayGainPreferenceState(
    /** Last restored or durably saved mode. */
    public val selectedMode: ReplayGainMode = ReplayGainMode.Off,
    /** True while startup restoration or a write is in progress. */
    public val isBusy: Boolean = true,
    /** True when the last write attempt failed. */
    public val saveFailed: Boolean = false,
)

/** Serialized owner of persisted ReplayGain normalization preference. */
public class ReplayGainPreferenceOwner(
    store: ReplayGainPreferenceStore,
    applyMode: (ReplayGainMode) -> Unit,
) {
    private val projectedState = MutableStateFlow(ReplayGainPreferenceState())
    private val delegate =
        SerializedPreferenceOwner(
            defaultValue = ReplayGainMode.Off,
            readValue = { store.selectedMode.first() },
            writeValue = store::setSelectedMode,
            applyValue = applyMode,
            nonCancellableRestore = false,
            onStateChanged = { projectedState.value = it.toReplayGainState() },
        )

    /** Accepted mode and recoverable UI status. */
    public val state: StateFlow<ReplayGainPreferenceState> =
        projectedState.asStateFlow()

    /** Restores once; a late startup call cannot overwrite a newer choice. */
    public suspend fun restore(): Unit = delegate.restore()

    /** Saves serially, accepting and applying only a durable write. */
    public suspend fun select(mode: ReplayGainMode): Unit =
        delegate.select(mode)
}

private fun SerializedPreferenceState<ReplayGainMode>.toReplayGainState():
    ReplayGainPreferenceState =
    ReplayGainPreferenceState(
        selectedMode = selected,
        isBusy = isBusy,
        saveFailed = saveFailed,
    )

private val sharedReplayGainStore: ReplayGainPreferenceStore by lazy {
    DataStoreReplayGainPreferenceStore(unifiedPreferencesDataStore())
}

/** Returns the process-owned [ReplayGainPreferenceStore]. */
public fun createReplayGainPreferenceStore(): ReplayGainPreferenceStore =
    sharedReplayGainStore

// --- Crossfade ---

/** Durable crossfade preference, with no optimistic requested selections. */
public interface CrossfadePreferenceStore {
    /** Last read or committed duration. */
    public val selectedDuration: StateFlow<CrossfadeDuration>

    /** Reads committed state, defaulting Off on missing/unreadable data. */
    public suspend fun readDuration(): CrossfadeDuration

    /** Persists [duration] or throws without accepting the choice. */
    public suspend fun setDuration(duration: CrossfadeDuration)
}

/** DataStore-backed implementation of [CrossfadePreferenceStore]. */
public class DataStoreCrossfadePreferenceStore(
    private val dataStore: DataStore<Preferences>,
) : CrossfadePreferenceStore {
    private val gate = Mutex()
    private val mutableDuration = MutableStateFlow(CrossfadeDuration.Off)

    override val selectedDuration: StateFlow<CrossfadeDuration> =
        mutableDuration.asStateFlow()

    override suspend fun readDuration(): CrossfadeDuration = gate.withLock {
        val duration =
            try {
                val serialized =
                    dataStore.data
                        .first()
                        .asMap()
                        .entries
                        .firstOrNull {
                            it.key.name == CrossfadeDurationPreferenceKey.name
                        }
                        ?.value as? String
                when (serialized) {
                    "3" -> CrossfadeDuration.Seconds3
                    "5" -> CrossfadeDuration.Seconds5
                    "8" -> CrossfadeDuration.Seconds8
                    else -> CrossfadeDuration.Off
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                CrossfadeDuration.Off
            }
        mutableDuration.value = duration
        duration
    }

    override suspend fun setDuration(duration: CrossfadeDuration) {
        gate.withLock {
            dataStore.edit { preferences ->
                preferences[CrossfadeDurationPreferenceKey] =
                    when (duration) {
                        CrossfadeDuration.Off -> "off"
                        CrossfadeDuration.Seconds3 -> "3"
                        CrossfadeDuration.Seconds5 -> "5"
                        CrossfadeDuration.Seconds8 -> "8"
                    }
            }
            mutableDuration.value = duration
        }
    }
}

/** Authoritative crossfade projection for UI. */
public data class CrossfadePreferenceState(
    /** Last restored or durably saved duration. */
    public val selectedDuration: CrossfadeDuration = CrossfadeDuration.Off,
    /** True while startup restoration or a write is in progress. */
    public val isBusy: Boolean = true,
    /** True when the last write attempt failed. */
    public val saveFailed: Boolean = false,
)

/** Serialized owner of persisted crossfade duration preference. */
public class CrossfadePreferenceOwner(
    store: CrossfadePreferenceStore,
    applyDuration: (CrossfadeDuration) -> Unit,
) {
    private val projectedState = MutableStateFlow(CrossfadePreferenceState())
    private val delegate =
        SerializedPreferenceOwner(
            defaultValue = CrossfadeDuration.Off,
            readValue = store::readDuration,
            writeValue = store::setDuration,
            applyValue = applyDuration,
            nonCancellableRestore = true,
            onStateChanged = { projectedState.value = it.toCrossfadeState() },
        )

    /** Accepted duration and recoverable UI status. */
    public val state: StateFlow<CrossfadePreferenceState> =
        projectedState.asStateFlow()

    /** Restores once; a late startup call cannot overwrite a newer choice. */
    public suspend fun restore(): Unit = delegate.restore()

    /** Saves serially, accepting and applying only a durable write. */
    public suspend fun select(duration: CrossfadeDuration): Unit =
        delegate.select(duration)
}

private fun SerializedPreferenceState<CrossfadeDuration>.toCrossfadeState():
    CrossfadePreferenceState =
    CrossfadePreferenceState(
        selectedDuration = selected,
        isBusy = isBusy,
        saveFailed = saveFailed,
    )

private val sharedCrossfadeStore: CrossfadePreferenceStore by lazy {
    DataStoreCrossfadePreferenceStore(unifiedPreferencesDataStore())
}

/** Returns the process-owned [CrossfadePreferenceStore]. */
public fun createCrossfadePreferenceStore(): CrossfadePreferenceStore =
    sharedCrossfadeStore

// --- Gapless ---

/** Durable gapless playback preference. */
public interface GaplessPreferenceStore {
    /** Last read or committed mode. */
    public val selectedMode: StateFlow<GaplessPlaybackMode>

    /** Reads committed state, defaulting Off on missing/unreadable data. */
    public suspend fun readMode(): GaplessPlaybackMode

    /** Persists [mode] or throws without accepting the choice. */
    public suspend fun setMode(mode: GaplessPlaybackMode)
}

/** DataStore-backed implementation of [GaplessPreferenceStore]. */
public class DataStoreGaplessPreferenceStore(
    private val dataStore: DataStore<Preferences>,
) : GaplessPreferenceStore {
    private val gate = Mutex()
    private val mutableMode = MutableStateFlow(GaplessPlaybackMode.Off)

    override val selectedMode: StateFlow<GaplessPlaybackMode> =
        mutableMode.asStateFlow()

    override suspend fun readMode(): GaplessPlaybackMode = gate.withLock {
        val mode =
            try {
                if (dataStore.data.first().asMap()[GaplessPreferenceKey] ==
                    "on") {
                    GaplessPlaybackMode.On
                } else {
                    GaplessPlaybackMode.Off
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                GaplessPlaybackMode.Off
            }
        mutableMode.value = mode
        mode
    }

    override suspend fun setMode(mode: GaplessPlaybackMode) {
        gate.withLock {
            dataStore.edit {
                it[GaplessPreferenceKey] =
                    if (mode == GaplessPlaybackMode.On) "on" else "off"
            }
            mutableMode.value = mode
        }
    }
}

/** Authoritative gapless playback projection for UI. */
public data class GaplessPreferenceState(
    /** Last restored or durably saved mode. */
    public val selectedMode: GaplessPlaybackMode = GaplessPlaybackMode.Off,
    /** True while startup restoration or a write is in progress. */
    public val isBusy: Boolean = true,
    /** True when the last write attempt failed. */
    public val saveFailed: Boolean = false,
)

/** Serialized owner of persisted gapless playback preference. */
public class GaplessPreferenceOwner(
    store: GaplessPreferenceStore,
    applyMode: (GaplessPlaybackMode) -> Unit,
) {
    private val projectedState = MutableStateFlow(GaplessPreferenceState())
    private val delegate =
        SerializedPreferenceOwner(
            defaultValue = GaplessPlaybackMode.Off,
            readValue = store::readMode,
            writeValue = store::setMode,
            applyValue = applyMode,
            nonCancellableRestore = true,
            onStateChanged = { projectedState.value = it.toGaplessState() },
        )

    /** Accepted mode and recoverable UI status. */
    public val state: StateFlow<GaplessPreferenceState> =
        projectedState.asStateFlow()

    /** Restores once; a late startup call cannot overwrite a newer choice. */
    public suspend fun restore(): Unit = delegate.restore()

    /** Saves serially, accepting and applying only a durable write. */
    public suspend fun select(mode: GaplessPlaybackMode): Unit =
        delegate.select(mode)
}

private fun SerializedPreferenceState<GaplessPlaybackMode>.toGaplessState():
    GaplessPreferenceState =
    GaplessPreferenceState(
        selectedMode = selected,
        isBusy = isBusy,
        saveFailed = saveFailed,
    )

private val sharedGaplessStore: GaplessPreferenceStore by lazy {
    DataStoreGaplessPreferenceStore(unifiedPreferencesDataStore())
}

/** Returns the process-owned [GaplessPreferenceStore]. */
public fun createGaplessPreferenceStore(): GaplessPreferenceStore =
    sharedGaplessStore

// --- Automatic Resume ---

/** Durable automatic-resume policy preference. */
public interface AutomaticResumePreferenceStore {
    /** Last read or committed policy. */
    public val selectedPolicy: StateFlow<AutomaticResumePolicy>

    /** Reads committed state, defaulting to FollowSystemRecommendation. */
    public suspend fun readPolicy(): AutomaticResumePolicy

    /** Persists [policy] or throws without accepting the choice. */
    public suspend fun setPolicy(policy: AutomaticResumePolicy)
}

/** DataStore-backed implementation of [AutomaticResumePreferenceStore]. */
public class DataStoreAutomaticResumePreferenceStore(
    private val dataStore: DataStore<Preferences>,
) : AutomaticResumePreferenceStore {
    private val gate = Mutex()
    private val mutablePolicy =
        MutableStateFlow(AutomaticResumePolicy.FollowSystemRecommendation)

    override val selectedPolicy: StateFlow<AutomaticResumePolicy> =
        mutablePolicy.asStateFlow()

    override suspend fun readPolicy(): AutomaticResumePolicy {
        val policy =
            try {
                when (dataStore.data
                    .first()[AutomaticResumePolicyPreferenceKey]) {
                    "never" -> AutomaticResumePolicy.Never
                    else -> AutomaticResumePolicy.FollowSystemRecommendation
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                AutomaticResumePolicy.FollowSystemRecommendation
            }
        mutablePolicy.value = policy
        return policy
    }

    override suspend fun setPolicy(policy: AutomaticResumePolicy) {
        gate.withLock {
            dataStore.edit { preferences ->
                preferences[AutomaticResumePolicyPreferenceKey] =
                    when (policy) {
                        AutomaticResumePolicy.FollowSystemRecommendation ->
                            "follow-system"
                        AutomaticResumePolicy.Never -> "never"
                    }
            }
            mutablePolicy.value = policy
        }
    }
}

/** Authoritative automatic-resume projection for UI. */
public data class AutomaticResumePreferenceState(
    /** Last restored or durably saved policy. */
    public val selectedPolicy: AutomaticResumePolicy =
        AutomaticResumePolicy.FollowSystemRecommendation,
    /** True while startup restoration or a write is in progress. */
    public val isBusy: Boolean = true,
    /** True when the last write attempt failed. */
    public val saveFailed: Boolean = false,
)

/** Serialized owner of persisted automatic-resume policy preference. */
public class AutomaticResumePreferenceOwner(
    store: AutomaticResumePreferenceStore,
    applyPolicy: (AutomaticResumePolicy) -> Unit,
) {
    private val projectedState =
        MutableStateFlow(AutomaticResumePreferenceState())
    private val delegate =
        SerializedPreferenceOwner(
            defaultValue = AutomaticResumePolicy.FollowSystemRecommendation,
            readValue = store::readPolicy,
            writeValue = store::setPolicy,
            applyValue = applyPolicy,
            nonCancellableRestore = true,
            onStateChanged = {
                projectedState.value = it.toAutomaticResumeState()
            },
        )

    /** Accepted policy and recoverable UI status. */
    public val state: StateFlow<AutomaticResumePreferenceState> =
        projectedState.asStateFlow()

    /** Restores once; a late startup call cannot overwrite a newer choice. */
    public suspend fun restore(): Unit = delegate.restore()

    /** Saves serially, accepting and applying only a durable write. */
    public suspend fun select(policy: AutomaticResumePolicy): Unit =
        delegate.select(policy)
}

private fun SerializedPreferenceState<AutomaticResumePolicy>
    .toAutomaticResumeState(): AutomaticResumePreferenceState =
    AutomaticResumePreferenceState(
        selectedPolicy = selected,
        isBusy = isBusy,
        saveFailed = saveFailed,
    )

private val sharedAutomaticResumeStore: AutomaticResumePreferenceStore by lazy {
    DataStoreAutomaticResumePreferenceStore(unifiedPreferencesDataStore())
}

/** Returns the process-owned [AutomaticResumePreferenceStore]. */
public fun createAutomaticResumePreferenceStore():
    AutomaticResumePreferenceStore = sharedAutomaticResumeStore
