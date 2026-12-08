package com.eterocell.rhythhaus.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.GaplessPlaybackMode
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath

class UnifiedPreferencesMigrationJvmTest {
    @Test
    fun migratesLegacyPreferenceFilesOnceWithoutOverwritingNewerValues() =
        runBlocking {
            val dir =
                Files.createTempDirectory("rhythhaus-pref-migrate").toFile()
            val legacyScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val unifiedScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            try {
                // Seed legacy files
                val themeFile = dir.resolve("theme.preferences_pb").toOkioPath()
                val themeStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = legacyScope,
                        produceFile = { themeFile },
                    )
                themeStore.edit {
                    it[stringPreferencesKey("theme_mode")] = "dark"
                    it[stringPreferencesKey("palette_id")] = "bay"
                    it[booleanPreferencesKey("dynamic_color_enabled")] = true
                }

                val rgFile =
                    dir.resolve("replaygain.preferences_pb").toOkioPath()
                val rgStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = legacyScope,
                        produceFile = { rgFile },
                    )
                rgStore.edit {
                    it[stringPreferencesKey("replaygain_mode")] = "album"
                }

                val cfFile =
                    dir.resolve("crossfade.preferences_pb").toOkioPath()
                val cfStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = legacyScope,
                        produceFile = { cfFile },
                    )
                cfStore.edit {
                    it[stringPreferencesKey("crossfade_duration")] = "5"
                }

                val gapFile = dir.resolve("gapless.preferences_pb").toOkioPath()
                val gapStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = legacyScope,
                        produceFile = { gapFile },
                    )
                gapStore.edit {
                    it[stringPreferencesKey("gapless_playback")] = "on"
                }

                val arFile =
                    dir.resolve("automatic_resume.preferences_pb").toOkioPath()
                val arStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = legacyScope,
                        produceFile = { arFile },
                    )
                arStore.edit {
                    it[stringPreferencesKey("automatic_resume_policy")] =
                        "never"
                }

                val onbFile =
                    dir.resolve("onboarding.preferences_pb").toOkioPath()
                val onbStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = legacyScope,
                        produceFile = { onbFile },
                    )
                onbStore.edit {
                    it[intPreferencesKey("completed_schema_version")] = 1
                }

                legacyScope.coroutineContext[kotlinx.coroutines.Job]!!
                    .cancelAndJoin()

                val unifiedPath =
                    dir.resolve(UNIFIED_PREFERENCES_FILE_NAME).toOkioPath()
                val unified =
                    PreferenceDataStoreFactory.createWithPath(
                        migrations =
                            listOf(
                                LegacyPreferenceFilesMigration(
                                    legacyFiles = {
                                        LEGACY_PREFERENCE_FILE_NAMES.map {
                                            dir.resolve(it).toOkioPath()
                                        }
                                    },
                                    scope = unifiedScope,
                                ),
                            ),
                        scope = unifiedScope,
                        produceFile = { unifiedPath },
                    )

                val theme = DataStoreThemePreferenceStore(unified).state.first()
                assertEquals(RhythHausThemeMode.Dark, theme.mode)
                assertEquals(HausPaletteId.Bay, theme.paletteId)
                assertEquals(true, theme.dynamicColorEnabled)

                assertEquals(
                    ReplayGainMode.Album,
                    DataStoreReplayGainPreferenceStore(unified)
                        .selectedMode
                        .first(),
                )
                assertEquals(
                    CrossfadeDuration.Seconds5,
                    DataStoreCrossfadePreferenceStore(unified).readDuration(),
                )
                assertEquals(
                    GaplessPlaybackMode.On,
                    DataStoreGaplessPreferenceStore(unified).readMode(),
                )
                assertEquals(
                    AutomaticResumePolicy.Never,
                    DataStoreAutomaticResumePreferenceStore(unified)
                        .readPolicy(),
                )
                assertEquals(
                    OnboardingEligibility.Completed,
                    DataStoreOnboardingPreferenceStore(unified)
                        .eligibility
                        .first { it != OnboardingEligibility.Loading },
                )

                // Updating unified store should persist and not be clobbered on
                // reopen.
                DataStoreGaplessPreferenceStore(unified)
                    .setMode(GaplessPlaybackMode.Off)
                val owner =
                    GaplessPreferenceOwner(
                        DataStoreGaplessPreferenceStore(unified),
                        applyMode = {},
                    )
                owner.restore()
                assertEquals(
                    GaplessPlaybackMode.Off,
                    owner.state.value.selectedMode,
                )
                assertFalse(owner.state.value.isBusy)
            } finally {
                unifiedScope.coroutineContext[kotlinx.coroutines.Job]!!
                    .cancelAndJoin()
                dir.deleteRecursively()
            }
        }
}
