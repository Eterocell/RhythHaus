package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

class LibraryOperationCoordinatorTest {
    @Test
    fun cancellationJoinFailureReturnsCoordinatorToIdleAndRethrowsOriginalFailure() =
        runBlocking {
            val failure = IllegalStateException("join failed")
            val coordinator = AppLibraryOperationCoordinator { throw failure }
            coordinator.admitScan()

            val thrown =
                assertFailsWith<IllegalStateException> {
                    coordinator.admitMutation(LibraryOperationKind.Clear)
                }

            assertSame(failure, thrown)
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
            assertCanAdmitMutationAfterRecovery(coordinator)
        }

    @Test
    fun cancelledMutationWaitingForCancellationJoinReturnsCoordinatorToIdle() =
        runBlocking {
            val joinStarted = CompletableDeferred<Unit>()
            val continueJoin = CompletableDeferred<Unit>()
            var callbackCancellation: CancellationException? = null
            val coordinator = AppLibraryOperationCoordinator {
                joinStarted.complete(Unit)
                try {
                    continueJoin.await()
                } catch (failure: CancellationException) {
                    callbackCancellation = failure
                    throw failure
                }
            }
            coordinator.admitScan()
            val cancellation = CancellationException("mutation cancelled")
            var caught: CancellationException? = null

            coroutineScope {
                val mutation = async {
                    try {
                        coordinator.admitMutation(LibraryOperationKind.Clear)
                    } catch (failure: CancellationException) {
                        caught = failure
                        throw failure
                    }
                }
                joinStarted.await()
                mutation.cancel(cancellation)

                assertFailsWith<CancellationException> { mutation.await() }
            }

            val callbackFailure = assertNotNull(callbackCancellation)
            assertSame(callbackFailure, assertNotNull(caught))
            assertEquals(LibraryOperationState.Idle, coordinator.state.value)
            assertCanAdmitMutationAfterRecovery(coordinator)
        }

    @Test
    fun cancelledFavouriteAdmissionWaitingForTheMutexReleasesItsPermit() =
        runBlocking {
            // Inject the admission mutex so the regression can reproduce the
            // contention window: a favorite admission that cancels while it
            // waits for the mutex must still release its single permit. Since
            // report #1235 the mutex is no longer held by publishIfCurrent
            // itself, so the publication body acquires it explicitly here.
            val admissionMutex = Mutex()
            val coordinator =
                AppLibraryOperationCoordinator(
                    mutex = admissionMutex,
                    requestScanCancellationAndJoin = { },
                )
            val scan =
                coordinator.admitScan() as LibraryOperationAdmission.Admitted
            val publicationEntered = CompletableDeferred<Unit>()
            val releasePublication = CompletableDeferred<Unit>()
            val publication =
                async(Dispatchers.Unconfined) {
                    coordinator.publishIfCurrent(scan.token) {
                        admissionMutex.withLock {
                            publicationEntered.complete(Unit)
                            releasePublication.await()
                        }
                    }
                }
            publicationEntered.await()

            val favourite =
                async(Dispatchers.Unconfined) {
                    coordinator.admitMutation(
                        LibraryOperationKind.SetTrackFavorite)
                }
            // Unconfined ran the admission up to the mutex wait.
            favourite.cancel()
            runCatching { favourite.await() }
            releasePublication.complete(Unit)
            publication.await()

            // A leaked permit would block this admission indefinitely.
            val admitted =
                withTimeout(5_000) {
                    coordinator.admitMutation(
                        LibraryOperationKind.SetTrackFavorite)
                }
            assertTrue(admitted is LibraryOperationAdmission.Admitted)
            coordinator.complete(admitted.token)
        }

    @Test
    fun completingFavouriteTwiceDoesNotOverReleaseThePermit() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator { }
            val first =
                coordinator.admitMutation(
                    LibraryOperationKind.SetTrackFavorite)
                    as LibraryOperationAdmission.Admitted
            coordinator.complete(first.token)
            coordinator.complete(first.token)

            val second =
                coordinator.admitMutation(
                    LibraryOperationKind.SetTrackFavorite)
                    as LibraryOperationAdmission.Admitted
            // An over-released semaphore would admit this one concurrently.
            assertFailsWith<TimeoutCancellationException> {
                withTimeout(500) {
                    coordinator.admitMutation(
                        LibraryOperationKind.SetTrackFavorite)
                }
            }
            coordinator.complete(second.token)
            val third =
                withTimeout(5_000) {
                    coordinator.admitMutation(
                        LibraryOperationKind.SetTrackFavorite)
                }
            assertTrue(third is LibraryOperationAdmission.Admitted)
            coordinator.complete(third.token)
        }

    @Test
    fun publicationRunsOutsideAdmissionLockSoAnotherPublicationIsNotBlocked() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator { }
            val scan =
                coordinator.admitScan() as LibraryOperationAdmission.Admitted
            val firstEntered = CompletableDeferred<Unit>()
            val releaseFirst = CompletableDeferred<Unit>()
            val first =
                async(Dispatchers.Unconfined) {
                    coordinator.publishIfCurrent(scan.token) {
                        firstEntered.complete(Unit)
                        releaseFirst.await()
                    }
                }
            firstEntered.await()

            // Report #1235: a publication body must run outside the admission
            // mutex, so a second publication for the still-current token can
            // proceed instead of blocking behind the first (the old
            // implementation deadlocked here until the timeout fired).
            var secondRan = false
            withTimeout(5_000) {
                coordinator.publishIfCurrent(scan.token) { secondRan = true }
            }
            assertTrue(secondRan)

            releaseFirst.complete(Unit)
            first.await()
            coordinator.complete(scan.token)
        }

    @Test
    fun publicationBodyMayReenterCoordinatorWithoutDeadlock() = runBlocking {
        val coordinator = AppLibraryOperationCoordinator { }
        val scan =
            coordinator.admitScan() as LibraryOperationAdmission.Admitted
        var innerRan = false

        // Report #1235: a publication that calls back into the coordinator must
        // not self-deadlock on the non-reentrant mutex.
        val outer =
            withTimeout(5_000) {
                coordinator.publishIfCurrent(scan.token) {
                    innerRan =
                        coordinator.publishIfCurrent(scan.token) { true } ==
                            true
                    "outer"
                }
            }

        assertEquals("outer", outer)
        assertTrue(innerRan)
        coordinator.complete(scan.token)
        assertEquals(LibraryOperationState.Idle, coordinator.state.value)
    }

    @Test
    fun destructiveAdmissionSupersedesStaleFavoritePublication() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator { }
            val favorite =
                coordinator.admitMutation(
                    LibraryOperationKind.SetTrackFavorite)
                    as LibraryOperationAdmission.Admitted
            // A destructive mutation does not preempt (favorites bypass
            // `current`), but admitting it supersedes the in-flight favorite so
            // its stale projection cannot resurrect removed content.
            val clear =
                coordinator.admitMutation(LibraryOperationKind.Clear)
                    as LibraryOperationAdmission.Admitted

            var favoritePublished = false
            coordinator.publishIfCurrent(favorite.token) {
                favoritePublished = true
            }
            assertFalse(favoritePublished)

            var clearPublished = false
            coordinator.publishIfCurrent(clear.token) {
                clearPublished = true
            }
            assertTrue(clearPublished)

            coordinator.complete(favorite.token)
            coordinator.complete(clear.token)
        }

    @Test
    fun scanAdmissionDoesNotSupersedeInFlightFavoritePreservingConcurrency() =
        runBlocking {
            val coordinator = AppLibraryOperationCoordinator { }
            val favorite =
                coordinator.admitMutation(
                    LibraryOperationKind.SetTrackFavorite)
                    as LibraryOperationAdmission.Admitted

            // A scan is admitted while the favorite is in flight (favorites do
            // not hold `current`): the permitted scan/favorite concurrency.
            val scan =
                coordinator.admitScan() as LibraryOperationAdmission.Admitted

            var favoritePublished = false
            coordinator.publishIfCurrent(favorite.token) {
                favoritePublished = true
            }
            assertTrue(favoritePublished)

            coordinator.complete(favorite.token)
            coordinator.complete(scan.token)
        }

    private suspend fun assertCanAdmitMutationAfterRecovery(
        coordinator: AppLibraryOperationCoordinator,
    ) {
        val admission = coordinator.admitMutation(LibraryOperationKind.Clear)

        assertTrue(admission is LibraryOperationAdmission.Admitted)
        coordinator.complete(admission.token)
        assertEquals(LibraryOperationState.Idle, coordinator.state.value)
    }
}
