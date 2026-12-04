package com.eterocell.rhythhaus.di

import com.eterocell.rhythhaus.PlatformPlaybackEngine
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackProcessLifecycle
import com.eterocell.rhythhaus.carplay.CarPlayFacade
import com.eterocell.rhythhaus.library.InMemoryLibraryRepository
import com.eterocell.rhythhaus.library.LibraryDatabase
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.LibraryScanner
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.PlatformSourceAccess
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.ScanStatus
import com.eterocell.rhythhaus.library.impl.AudioMetadataReader
import com.eterocell.rhythhaus.library.impl.PlatformScanEvent
import com.eterocell.rhythhaus.library.libraryImplementationModule
import com.eterocell.rhythhaus.library.ui.PlaylistStateOwner
import com.eterocell.rhythhaus.onboarding.OnboardingPreferenceStore
import com.eterocell.rhythhaus.session.PlaybackCheckpoint
import com.eterocell.rhythhaus.session.PlaybackSessionController
import com.eterocell.rhythhaus.session.PlaybackSessionCoordinator
import com.eterocell.rhythhaus.session.PlaybackSessionReconciler
import com.eterocell.rhythhaus.session.PlaybackSessionSnapshot
import com.eterocell.rhythhaus.session.PlaybackSessionStore
import com.eterocell.rhythhaus.session.RevisionedPlaybackSessionSnapshot
import com.eterocell.rhythhaus.taglib.TagLibReader
import com.eterocell.rhythhaus.taglib.TagReadResult
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

class RhythHausDiTest {
    @BeforeTest fun preparePlatformBindings() = prepareDiTestPlatform()

    @Test
    fun sharedCompositionResolvesSqlDelightRepositoriesAsSingletons() {
        stopKoin()
        val application = startKoin { modules(rhythHausModule()) }

        try {
            val koin = application.koin
            // The SQLDelight binding identity is asserted in
            // LibraryKoinIdentityTest; this test verifies graph wiring and
            // singleton identity only.
            assertNotNull(koin.get<LibraryRepository>())
            assertNotNull(koin.get<PlaylistRepository>())
            assertSame(
                koin.get<LibraryRepository>(), koin.get<LibraryRepository>())
            assertSame(
                koin.get<PlaylistRepository>(), koin.get<PlaylistRepository>())
            assertSame(
                koin.get<PlaylistStateOwner>(), koin.get<PlaylistStateOwner>())
            assertSame(koin.get<CarPlayFacade>(), sharedCarPlayFacade())
        } finally {
            stopKoin()
        }
    }

    @Test
    fun sharedCompositionResolvesOnboardingPreferenceStoreAsSingleton() {
        stopKoin()
        val application = startKoin { modules(rhythHausModule()) }
        try {
            val koin = application.koin
            assertNotNull(koin.get<OnboardingPreferenceStore>())
            assertSame(
                koin.get<OnboardingPreferenceStore>(),
                koin.get<OnboardingPreferenceStore>())
        } finally {
            stopKoin()
        }
    }

    @Test
    fun libraryFactoryOwnsLibraryBindingsAndExcludesPlaylistRepository() {
        stopKoin()
        val application = startKoin { modules(libraryImplementationModule()) }

        try {
            val koin = application.koin
            assertNotNull(koin.get<TagLibReader>())
            assertNotNull(koin.get<AudioMetadataReader>())
            assertNotNull(koin.get<LibraryDatabase>())
            assertNotNull(koin.get<LibraryRepository>())
            assertNotNull(koin.get<PlatformSourceAccess>())
            assertNotNull(koin.get<LibraryScanner>())
            assertEquals(null, koin.getOrNull<PlaylistRepository>())
        } finally {
            stopKoin()
        }
    }

    @Test
    fun sharedCompositionContainsExactlyOneDefinitionForEachRepositoryInterface() {
        stopKoin()
        val application = startKoin { modules(rhythHausModule()) }

        try {
            val koin = application.koin
            assertEquals(1, koin.getAll<LibraryRepository>().size)
            assertEquals(1, koin.getAll<PlaylistRepository>().size)
            assertEquals(1, koin.getAll<PlaylistStateOwner>().size)
        } finally {
            stopKoin()
        }
    }

    @Test
    fun concurrentAndRepeatedRestoreOnceInvocationsRunOneCoordinatorRestore() =
        runBlocking {
            withRestoreScope { processScope ->
                val controller = CountingRestoreController()
                val lifecycle =
                    PlaybackProcessLifecycle(
                        coordinator =
                            PlaybackSessionCoordinator(
                                controller, EmptySessionStore, processScope),
                        processScope = processScope,
                    )

                coroutineScope {
                    repeat(20) { launch { lifecycle.restoreOnce(emptyList()) } }
                }
                lifecycle.restoreOnce(emptyList())

                assertEquals(1, controller.restoreCount)
            }
        }

    @Test
    fun cancelledFirstWaiterDoesNotReplaceSharedRestoreAttempt() = runBlocking {
        withRestoreScope { processScope ->
            val controller = CountingRestoreController(blockRestore = true)
            val lifecycle =
                PlaybackProcessLifecycle(
                    coordinator =
                        PlaybackSessionCoordinator(
                            controller, EmptySessionStore, processScope),
                    processScope = processScope,
                )

            val first = launch { lifecycle.restoreOnce(emptyList()) }
            controller.restoreStarted.await()
            first.cancelAndJoin()

            val second = async { lifecycle.restoreOnce(emptyList()) }
            controller.allowRestore.complete(Unit)
            second.await()

            assertEquals(1, controller.restoreCount)
        }
    }

    @Test
    fun failedSharedRestoreIsRetainedAndObservedByLaterCallers() = runBlocking {
        withRestoreScope { processScope ->
            var restoreCount = 0
            val lifecycle =
                PlaybackProcessLifecycle(
                    restoreAction = {
                        restoreCount++
                        throw IllegalStateException("restore failed")
                    },
                    processScope = processScope,
                )

            assertFailsWith<IllegalStateException> {
                lifecycle.restoreOnce(emptyList())
            }
            assertFailsWith<IllegalStateException> {
                lifecycle.restoreOnce(emptyList())
            }
            assertEquals(1, restoreCount)
        }
    }

    @Test
    fun processScopeCancellationTerminatesSharedRestoreAndLaterCallerDoesNotHang() =
        runBlocking {
            withRestoreScope { processScope ->
                val controller = CountingRestoreController(blockRestore = true)
                val lifecycle =
                    PlaybackProcessLifecycle(
                        coordinator =
                            PlaybackSessionCoordinator(
                                controller, EmptySessionStore, processScope),
                        processScope = processScope,
                    )

                val first = async {
                    runCatching { lifecycle.restoreOnce(emptyList()) }
                        .exceptionOrNull()
                }
                controller.restoreStarted.await()
                processScope.cancel()
                assertEquals(true, first.await() is CancellationException)

                val second = async {
                    runCatching { lifecycle.restoreOnce(emptyList()) }
                        .exceptionOrNull()
                }
                assertEquals(true, second.await() is CancellationException)
                assertEquals(1, controller.restoreCount)
            }
        }

    @Test
    fun playbackSessionBindingsAreProcessSingletonsAndInterfaceAliases() {
        stopKoin()
        val application = startKoin {
            allowOverride(true)
            modules(
                rhythHausModule(),
                module {
                    single<PlaybackSessionStore> { EmptySessionStore }
                },
            )
        }

        try {
            val koin = application.koin
            assertSame(
                koin.get<PlatformPlaybackEngine>(),
                koin.get<PlatformPlaybackEngine>())
            assertSame(
                koin.get<PlaybackController>(), koin.get<PlaybackController>())
            assertSame(
                koin.get<PlaybackController>(),
                koin.get<PlatformPlaybackEngine>().listener)
            assertSame(
                koin.get<PlaybackController>(),
                koin.get<PlaybackSessionController>())
            assertSame(EmptySessionStore, koin.get<PlaybackSessionStore>())
            assertSame(
                koin.get<PlaybackSessionCoordinator>(),
                koin.get<PlaybackSessionCoordinator>())
            assertSame(
                koin.get<PlaybackSessionCoordinator>(),
                koin.get<PlaybackSessionReconciler>())
            assertSame(
                koin.get<PlaybackProcessLifecycle>(),
                koin.get<PlaybackProcessLifecycle>())
        } finally {
            try {
                application.koin.get<CoroutineScope>().cancel()
            } finally {
                stopKoin()
            }
        }
    }

    @Test
    fun koinResolvesLibraryScannerFromTestSafeDependencies() {
        stopKoin()
        val koinApplication = startKoin {
            modules(
                module {
                    single<TagLibReader> { FakeTagLibReader }
                    single { AudioMetadataReader(tagLibReader = get()) }
                    single<LibraryRepository> { InMemoryLibraryRepository() }
                    single<PlatformSourceAccess> { FakePlatformSourceAccess }
                    single {
                        val platformAccess = get<PlatformSourceAccess>()
                        LibraryScanner(
                            repository = get(),
                            platformScanner = platformAccess,
                            metadataReader = get(),
                            now = { 100L },
                            idFactory = { prefix -> "$prefix-id" },
                        )
                    }
                },
            )
        }

        try {
            val scanner = koinApplication.koin.get<LibraryScanner>()
            val source =
                LibrarySource(
                    id = "source-1",
                    platformKind = LibraryPlatformKind.JvmFolder,
                    displayName = "Music",
                    handle = "/Music",
                    createdAtEpochMillis = 1L,
                )

            val result = scanner.scan(source)

            assertEquals(ScanStatus.Completed, result.status)
            assertEquals(0, result.filesVisited)
        } finally {
            stopKoin()
        }
    }
}

internal expect fun prepareDiTestPlatform()

private class CountingRestoreController(
    private val blockRestore: Boolean = false,
    private val restoreFailure: Throwable? = null,
) : PlaybackSessionController {
    override val checkpoints: Flow<PlaybackCheckpoint> = emptyFlow()
    val restoreStarted = CompletableDeferred<Unit>()
    val allowRestore = CompletableDeferred<Unit>()
    var restoreCount: Int = 0
        private set

    override fun sessionSnapshot(): PlaybackSessionSnapshot =
        PlaybackSessionSnapshot()

    override suspend fun restoreSession(
        snapshot: PlaybackSessionSnapshot,
        tracks: List<PlayableTrack>,
    ): RevisionedPlaybackSessionSnapshot {
        restoreCount++
        restoreStarted.complete(Unit)
        if (blockRestore) allowRestore.await()
        restoreFailure?.let { throw it }
        return RevisionedPlaybackSessionSnapshot(
            PlaybackSessionSnapshot(), null)
    }

    override suspend fun reconcileSession(
        tracks: List<PlayableTrack>
    ): RevisionedPlaybackSessionSnapshot =
        RevisionedPlaybackSessionSnapshot(PlaybackSessionSnapshot(), null)

    override suspend fun awaitCheckpointFence() = Unit

    override fun setCommandsEnabled(enabled: Boolean) = Unit
}

private object EmptySessionStore : PlaybackSessionStore {
    override suspend fun read(): PlaybackSessionSnapshot =
        PlaybackSessionSnapshot()

    override suspend fun save(snapshot: PlaybackSessionSnapshot) = Unit

    override suspend fun savePosition(
        currentOccurrenceId: String,
        positionMillis: Long,
    ) = Unit
}

private suspend fun withRestoreScope(
    block: suspend CoroutineScope.(CoroutineScope) -> Unit,
) =
    withTimeout(5_000) {
        val processScope =
            CoroutineScope(coroutineContext.minusKey(Job) + SupervisorJob())
        try {
            block(processScope)
        } finally {
            processScope.cancel()
        }
    }

private object FakePlatformSourceAccess : PlatformSourceAccess {
    override fun scan(source: LibrarySource): Sequence<PlatformScanEvent> =
        emptySequence()
}

private object FakeTagLibReader : TagLibReader {
    override fun readPath(path: String): TagReadResult =
        TagReadResult.Unsupported("not used")

    override fun readProperties(path: String): Map<String, String> = emptyMap()
}
