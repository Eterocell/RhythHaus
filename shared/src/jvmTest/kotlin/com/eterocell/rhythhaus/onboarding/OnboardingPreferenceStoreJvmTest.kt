package com.eterocell.rhythhaus.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.eterocell.rhythhaus.preferences.*
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toOkioPath

class OnboardingPreferenceStoreJvmTest {
    @Test
    fun missingAndOlderVersionsRequireOnboarding() = runBlocking {
        withStore { store, dataStore ->
            assertEquals(
                OnboardingEligibility.Required, store.awaitEligibility())
            dataStore.edit {
                it[intPreferencesKey("completed_schema_version")] = 0
            }
            assertEquals(
                OnboardingEligibility.Required, store.awaitEligibility())
        }
    }

    @Test
    fun currentAndNewerVersionsAreCompleted() = runBlocking {
        withStore { store, dataStore ->
            dataStore.edit {
                it[intPreferencesKey("completed_schema_version")] = 1
            }
            assertEquals(
                OnboardingEligibility.Completed, store.awaitEligibility())
            dataStore.edit {
                it[intPreferencesKey("completed_schema_version")] = 99
            }
            assertEquals(
                OnboardingEligibility.Completed, store.awaitEligibility())
        }
    }

    @Test
    fun markCompletedWritesSchemaOneIdempotently() = runBlocking {
        withStore { store, dataStore ->
            store.markCurrentVersionCompleted()
            assertEquals(
                1,
                dataStore.data
                    .first()[intPreferencesKey("completed_schema_version")])
            store.markCurrentVersionCompleted()
            assertEquals(
                1,
                dataStore.data
                    .first()[intPreferencesKey("completed_schema_version")])
        }
    }

    @Test
    fun markCompletedReplacesWrongTypedCompletionValue() = runBlocking {
        withStore { store, dataStore ->
            dataStore.edit {
                it[stringPreferencesKey("completed_schema_version")] =
                    "not-an-int"
            }
            assertEquals(
                OnboardingEligibility.Required,
                store.awaitEligibility(),
            )

            store.markCurrentVersionCompleted()

            assertEquals(
                1,
                dataStore.data
                    .first()
                    .asMap()
                    .entries
                    .single { it.key.name == "completed_schema_version" }
                    .value,
            )
            assertEquals(
                OnboardingEligibility.Completed,
                store.awaitEligibility(),
            )
        }
    }

    @Test
    fun corruptFileRecoversToRequiredAndRemainsWritable() = runBlocking {
        val root = Files.createTempDirectory("onboarding-corrupt").toFile()
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        try {
            val onboardingFile =
                File(
                        root,
                        "Library/Application Support/RhythHaus/onboarding.preferences_pb")
                    .apply {
                        parentFile?.mkdirs()
                        writeText("not preferences")
                    }
            val store =
                DataStoreOnboardingPreferenceStore(
                    PreferenceDataStoreFactory.createWithPath(
                        corruptionHandler =
                            androidx.datastore.core.handlers
                                .ReplaceFileCorruptionHandler {
                                    androidx.datastore.preferences.core
                                        .emptyPreferences()
                                },
                        scope = scope,
                        produceFile = { onboardingFile.toOkioPath() },
                    ),
                )
            assertEquals(
                OnboardingEligibility.Required, store.awaitEligibility())
            store.markCurrentVersionCompleted()
            assertEquals(
                OnboardingEligibility.Completed, store.awaitEligibility())
        } finally {
            job.cancelAndJoin()
            root.deleteRecursively()
        }
    }

    @Test
    fun readFailureEmitsRequiredInsteadOfCancellingCollector() = runBlocking {
        val failing =
            object : DataStore<Preferences> {
                override val data: Flow<Preferences> = flow {
                    throw IllegalStateException("read")
                }

                override suspend fun updateData(
                    transform: suspend (t: Preferences) -> Preferences
                ): Preferences = error("unused")
            }
        assertEquals(
            OnboardingEligibility.Required,
            DataStoreOnboardingPreferenceStore(failing).awaitEligibility())
    }

    @Test
    fun successfulCompletionRemainsObservableAfterReadFailure() = runBlocking {
        var stored = emptyPreferences()
        val failingReadWritableStore =
            object : DataStore<Preferences> {
                override val data: Flow<Preferences> = flow {
                    throw IllegalStateException("read")
                }

                override suspend fun updateData(
                    transform: suspend (t: Preferences) -> Preferences
                ): Preferences {
                    stored = transform(stored)
                    return stored
                }
            }
        val store = DataStoreOnboardingPreferenceStore(failingReadWritableStore)

        assertEquals(
            OnboardingEligibility.Required,
            store.awaitEligibility(),
        )
        store.markCurrentVersionCompleted()

        assertEquals(
            OnboardingEligibility.Completed,
            store.awaitEligibility(),
        )
    }

    @Test
    fun cancellationStillPropagates() {
        runBlocking {
            val cancelling =
                object : DataStore<Preferences> {
                    override val data: Flow<Preferences> = flow {
                        throw CancellationException("cancel")
                    }

                    override suspend fun updateData(
                        transform: suspend (t: Preferences) -> Preferences
                    ): Preferences = error("unused")
                }
            val failure =
                assertFailsWith<CancellationException> {
                    DataStoreOnboardingPreferenceStore(cancelling)
                        .awaitEligibility()
                }
            assertEquals("cancel", failure.message)
        }
    }

    @Test
    fun onboardingStorageDoesNotOverwriteThemeOrPlaybackKeys() = runBlocking {
        val root = Files.createTempDirectory("onboarding-home").toFile()
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        try {
            val applicationSupport =
                File(root, "Library/Application Support/RhythHaus")
            val themeFile =
                File(applicationSupport, "theme.preferences_pb").apply {
                    parentFile?.mkdirs()
                    writeBytes(byteArrayOf(1, 2, 3, 4))
                }
            val playbackFile =
                File(applicationSupport, "playback_session.preferences_pb")
                    .apply { writeBytes(byteArrayOf(9, 8, 7, 6)) }
            val themeBytes = themeFile.readBytes()
            val playbackBytes = playbackFile.readBytes()
            val expectedOnboardingFile =
                File(
                    root,
                    "Library/Application Support/RhythHaus/onboarding.preferences_pb")
            val store =
                DataStoreOnboardingPreferenceStore(
                    PreferenceDataStoreFactory.createWithPath(
                        scope = scope,
                        produceFile = { expectedOnboardingFile.toOkioPath() },
                    ),
                )
            assertEquals(
                OnboardingEligibility.Required, store.awaitEligibility())
            store.markCurrentVersionCompleted()
            assertEquals(
                OnboardingEligibility.Completed, store.awaitEligibility())
            assertContentEquals(themeBytes, themeFile.readBytes())
            assertContentEquals(playbackBytes, playbackFile.readBytes())
            assertTrue(expectedOnboardingFile.isFile)
            assertTrue(expectedOnboardingFile.length() > 0)
        } finally {
            job.cancelAndJoin()
            root.deleteRecursively()
        }
    }

    @Test
    fun publicFactoryReusesOneStoreInstance() {
        assertSame(
            createOnboardingPreferenceStore(),
            createOnboardingPreferenceStore())
    }

    private suspend fun withStore(
        block:
            suspend (OnboardingPreferenceStore, DataStore<Preferences>) -> Unit
    ) {
        val file =
            File.createTempFile("onboarding", ".preferences_pb").apply {
                delete()
            }
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.IO + job)
        try {
            val dataStore =
                PreferenceDataStoreFactory.createWithPath(
                    corruptionHandler = null,
                    migrations = emptyList(),
                    scope = scope,
                    produceFile = { file.toOkioPath() })
            block(DataStoreOnboardingPreferenceStore(dataStore), dataStore)
        } finally {
            job.cancelAndJoin()
            file.delete()
        }
    }

    private suspend fun OnboardingPreferenceStore.awaitEligibility() =
        withTimeout(5_000) {
            eligibility.first { it != OnboardingEligibility.Loading }
        }
}
