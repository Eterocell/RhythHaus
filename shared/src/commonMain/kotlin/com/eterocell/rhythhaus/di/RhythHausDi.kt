package com.eterocell.rhythhaus.di

import com.eterocell.rhythhaus.AutomaticResumePolicyTarget
import com.eterocell.rhythhaus.PlatformPlaybackEngine
import com.eterocell.rhythhaus.PlaybackController
import com.eterocell.rhythhaus.PlaybackProcessLifecycle
import com.eterocell.rhythhaus.carplay.CarPlayFacade
import com.eterocell.rhythhaus.createPlatformPlaybackEngine
import com.eterocell.rhythhaus.library.LibraryDatabase
import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.libraryImplementationModule
import com.eterocell.rhythhaus.library.playlistsImplementationModule
import com.eterocell.rhythhaus.preferences.OnboardingPreferenceStore
import com.eterocell.rhythhaus.preferences.ThemePreferenceOwner
import com.eterocell.rhythhaus.preferences.ThemePreferenceStore
import com.eterocell.rhythhaus.preferences.createOnboardingPreferenceStore
import com.eterocell.rhythhaus.preferences.createThemePreferenceStore
import com.eterocell.rhythhaus.session.PlaybackSessionController
import com.eterocell.rhythhaus.session.PlaybackSessionCoordinator
import com.eterocell.rhythhaus.session.PlaybackSessionPhase
import com.eterocell.rhythhaus.session.PlaybackSessionReconciler
import com.eterocell.rhythhaus.session.PlaybackSessionStore
import com.eterocell.rhythhaus.session.asLibraryReconciler
import com.eterocell.rhythhaus.session.createPlaybackSessionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

fun rhythHausModule(): Module = module {
    single { com.eterocell.rhythhaus.AuthoritativeLibraryPublicationOwner() }
    single {
        com.eterocell.rhythhaus.AppProcessState(
            repository = get(),
            platformAccess = get(),
            controller = get(),
            lifecycle = get(),
            reconciler = get(),
            publications = get(),
            playlistOwner = get(),
            facade = get(),
            scope = get(),
        )
    }
    single<CoroutineScope> {
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
    includes(libraryImplementationModule())
    // Shared is the sole composition root for the feature-owned playlist
    // bindings.
    includes(playlistsImplementationModule())
    single<PlatformPlaybackEngine> { createPlatformPlaybackEngine() }
    single {
        PlaybackController(
                engine = get(),
                artworkLoader = { trackId ->
                    get<LibraryRepository>().artworkForTrack(trackId)?.bytes
                },
            )
            .also { it.setCommandsEnabled(false) }
    }
    single {
        val playbackSession = get<PlaybackSessionCoordinator>()
        CarPlayFacade(
            libraryRepository = get(),
            playbackController = get(),
            processScope = get(),
            canDispatchPlaybackCommands = {
                when (playbackSession.phase.value) {
                    PlaybackSessionPhase.Ready,
                    PlaybackSessionPhase.FailedSafe -> true
                    PlaybackSessionPhase.NotRestored,
                    PlaybackSessionPhase.Restoring -> false
                }
            },
        )
    }
    single<PlaybackSessionController> { get<PlaybackController>() }
    single<PlaybackSessionStore> {
        createPlaybackSessionStore(database = get<LibraryDatabase>())
    }
    single {
        PlaybackSessionCoordinator(
            controller = get(),
            store = get(),
            processScope = get(),
        )
    }
    single<PlaybackSessionReconciler> {
        get<PlaybackSessionCoordinator>().asLibraryReconciler()
    }
    single {
        val coordinator = get<PlaybackSessionCoordinator>()
        val normalization =
            get<com.eterocell.rhythhaus.preferences.ReplayGainPreferenceOwner>()
        val crossfade =
            get<com.eterocell.rhythhaus.preferences.CrossfadePreferenceOwner>()
        val gapless =
            get<com.eterocell.rhythhaus.preferences.GaplessPreferenceOwner>()
        val automaticResume =
            get<
                com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceOwner>()
        PlaybackProcessLifecycle(
            restoreAction = { tracks ->
                // One failing preference read must not keep the remaining
                // preferences and the session restore from being applied.
                suspend fun restoreEach(block: suspend () -> Unit) {
                    try {
                        block()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // Fall back to the stored default for this preference.
                    }
                }
                restoreEach { normalization.restore() }
                restoreEach { crossfade.restore() }
                restoreEach { gapless.restore() }
                restoreEach { automaticResume.restore() }
                restoreEach { coordinator.restoreOnce(tracks) }
            },
            processScope = get(),
        )
    }
    single<ThemePreferenceStore> { createThemePreferenceStore() }
    single { ThemePreferenceOwner(store = get()) }
    single<com.eterocell.rhythhaus.preferences.ReplayGainPreferenceStore> {
        com.eterocell.rhythhaus.preferences.createReplayGainPreferenceStore()
    }
    single {
        com.eterocell.rhythhaus.preferences.ReplayGainPreferenceOwner(
            store = get(),
            applyMode = get<PlaybackController>()::setReplayGainMode,
        )
    }
    single<com.eterocell.rhythhaus.preferences.CrossfadePreferenceStore> {
        com.eterocell.rhythhaus.preferences.createCrossfadePreferenceStore()
    }
    single {
        com.eterocell.rhythhaus.preferences.CrossfadePreferenceOwner(
            store = get(),
            applyDuration = get<PlaybackController>()::setCrossfadeDuration,
        )
    }
    single<com.eterocell.rhythhaus.preferences.GaplessPreferenceStore> {
        com.eterocell.rhythhaus.preferences.createGaplessPreferenceStore()
    }
    single {
        com.eterocell.rhythhaus.preferences.GaplessPreferenceOwner(
            store = get(),
            applyMode = { mode ->
                get<PlaybackController>()
                    .setGaplessEnabled(
                        mode == com.eterocell.rhythhaus.GaplessPlaybackMode.On)
            },
        )
    }
    single<com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceStore> {
        com.eterocell.rhythhaus.preferences
            .createAutomaticResumePreferenceStore()
    }
    single {
        com.eterocell.rhythhaus.preferences.AutomaticResumePreferenceOwner(
            store = get(),
            applyPolicy = { policy ->
                (get<PlatformPlaybackEngine>() as? AutomaticResumePolicyTarget)
                    ?.setAutomaticResumeAllowed(
                        policy ==
                            com.eterocell.rhythhaus.preferences
                                .AutomaticResumePolicy
                                .FollowSystemRecommendation)
            },
        )
    }
    single<OnboardingPreferenceStore> { createOnboardingPreferenceStore() }
}

fun startRhythHausKoin() {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin {
        modules(rhythHausModule())
    }
}

/** Returns the process-owned CarPlay facade for native platform clients. */
public fun sharedCarPlayFacade(): CarPlayFacade {
    startRhythHausKoin()
    return KoinPlatform.getKoin().get()
}

/**
 * Starts process-owned library/session initialization after native bridges are
 * registered.
 */
public fun startSharedAppProcess() {
    startRhythHausKoin()
    KoinPlatform.getKoin().get<com.eterocell.rhythhaus.AppProcessState>()
}
