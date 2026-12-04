package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.ScanProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Single admission boundary for App-owned library operations. */
internal class AppLibraryOperationCoordinator(
    private val mutex: Mutex = Mutex(),
    private val requestScanCancellationAndJoin: suspend () -> Unit,
) {
    private var nextOperationId = 0L
    private var current: LibraryOperationToken? = null
    private val favoriteSlot = Semaphore(1)
    private val activeFavoriteTokens = mutableSetOf<LibraryOperationToken>()
    private val supersededFavoriteTokens = mutableSetOf<LibraryOperationToken>()
    private val _state: MutableStateFlow<LibraryOperationState> =
        MutableStateFlow(LibraryOperationState.Idle)

    val state: StateFlow<LibraryOperationState> = _state.asStateFlow()

    suspend fun admitScan(): LibraryOperationAdmission = mutex.withLock {
        if (current != null) return@withLock LibraryOperationAdmission.Rejected
        val token = token(LibraryOperationKind.Scan)
        current = token
        _state.value = LibraryOperationState.Running(token)
        LibraryOperationAdmission.Admitted(token)
    }

    suspend fun admitMutation(
        kind: LibraryOperationKind
    ): LibraryOperationAdmission {
        if (kind == LibraryOperationKind.SetTrackFavorite) {
            favoriteSlot.acquire()
            var registered: LibraryOperationToken? = null
            try {
                // Decide reject-vs-register in a single critical section so a
                // destructive mutation cannot slip in between the `current`
                // check and registration (which would leave this favorite
                // unsuperseded and able to resurrect state the destructive
                // operation already removed — report #1239). Favorites still
                // coexist with a scan (`current` of kind Scan), preserving the
                // permitted scan/favorite concurrency.
                val admitted =
                    mutex.withLock {
                        val blockedByNonScanCurrent =
                            current?.kind?.let {
                                it != LibraryOperationKind.Scan
                            } == true
                        if (blockedByNonScanCurrent) {
                            null
                        } else {
                            token(kind).also {
                                activeFavoriteTokens += it
                                registered = it
                            }
                        }
                    }
                if (admitted == null) {
                    favoriteSlot.release()
                    return LibraryOperationAdmission.Rejected
                }
                return LibraryOperationAdmission.Admitted(admitted)
            } catch (failure: Throwable) {
                // Cancelling while waiting for the mutex must not leak the
                // single favorite permit, which is otherwise only released by
                // complete(); a token registered before the failure gives the
                // permit back the same way.
                withContext(NonCancellable) {
                    val token = registered
                    if (token == null) {
                        favoriteSlot.release()
                    } else {
                        mutex.withLock {
                            supersededFavoriteTokens.remove(token)
                            if (activeFavoriteTokens.remove(token)) {
                                favoriteSlot.release()
                            }
                        }
                    }
                }
                throw failure
            }
        }
        val scan = mutex.withLock {
            when (val active = current) {
                null -> null
                else ->
                    if (active.kind == LibraryOperationKind.Scan) {
                        _state.value = LibraryOperationState.Cancelling(active)
                        active
                    } else {
                        return@withLock LibraryOperationAdmission.Rejected
                    }
            }
        }

        scan?.let { token ->
            try {
                requestScanCancellationAndJoin()
            } catch (failure: Throwable) {
                withContext(NonCancellable) {
                    mutex.withLock {
                        if (current == token) {
                            current = null
                            _state.value = LibraryOperationState.Idle
                        }
                    }
                }
                throw failure
            }
            mutex.withLock {
                if (current == token) {
                    current = null
                    _state.value = LibraryOperationState.Idle
                }
            }
        }

        return mutex.withLock {
            if (current != null)
                return@withLock LibraryOperationAdmission.Rejected
            // A destructive mutation supersedes any favorite publication that
            // was authorized before it. The in-flight favorite keeps its
            // permit until complete(), but it can no longer publish state that
            // this newer operation already replaced (e.g. tracks removed by
            // Clear). Scans never supersede favorites, so the permitted
            // scan/favorite concurrency remains.
            if (kind != LibraryOperationKind.AddSource &&
                kind != LibraryOperationKind.RebindSource) {
                supersededFavoriteTokens += activeFavoriteTokens
            }
            val token = token(kind)
            current = token
            _state.value = LibraryOperationState.Running(token)
            LibraryOperationAdmission.Admitted(token)
        }
    }

    suspend fun complete(token: LibraryOperationToken) {
        mutex.withLock {
            if (token.kind == LibraryOperationKind.SetTrackFavorite) {
                supersededFavoriteTokens.remove(token)
                // Completing the same token twice must not over-release the
                // permit; only a registered token owns one.
                if (activeFavoriteTokens.remove(token)) favoriteSlot.release()
                return@withLock
            }
            if (current == token) {
                current = null
                _state.value = LibraryOperationState.Idle
            }
        }
    }

    suspend fun <T> publishIfCurrent(
        token: LibraryOperationToken,
        publication: suspend () -> T,
    ): T? {
        // The suspending body runs outside the admission lock. Favorite tokens
        // can be superseded while it waits, so final state writes must recheck
        // with commitIfCurrent after any dispatcher hop.
        val allowed = mutex.withLock { isCurrentLocked(token) }
        return if (allowed) publication() else null
    }

    /** Revalidates a token while committing a short, non-suspending state write. */
    suspend fun commitIfCurrent(
        token: LibraryOperationToken,
        commit: () -> Unit,
    ): Boolean = mutex.withLock {
        if (!isCurrentLocked(token)) return@withLock false
        commit()
        true
    }

    private fun isCurrentLocked(token: LibraryOperationToken): Boolean =
        current == token ||
            (token in activeFavoriteTokens &&
                token !in supersededFavoriteTokens)

    private fun token(kind: LibraryOperationKind) =
        LibraryOperationToken(++nextOperationId, kind)
}

/**
 * Serializes scanner callbacks so a terminal publication is observed last.
 *
 * [offer] runs inline on the scan coroutine: `LibraryScanner.scan` is a
 * non-suspending call that reports progress synchronously from one thread, and
 * each scan owns its own instance. The chain therefore needs no lock; the
 * only cross-thread hop is inside the published job.
 */
internal class OrderedScanProgressCallbacks(
    private val scope: CoroutineScope,
    private val publish: suspend (ScanProgress) -> Unit,
) {
    private var tail: Job? = null

    fun offer(progress: ScanProgress) {
        val previous = tail
        tail = scope.launch {
            previous?.join()
            publish(progress)
        }
    }

    suspend fun awaitPublished() {
        tail?.join()
    }
}

internal enum class LibraryOperationKind {
    Scan,
    AddSource,
    RebindSource,
    SetTrackFavorite,
    RemoveMissingTracks,
    RemoveSource,
    Clear,
}

internal data class LibraryOperationToken(
    val id: Long,
    val kind: LibraryOperationKind,
)

internal sealed interface LibraryOperationAdmission {
    data class Admitted(val token: LibraryOperationToken) :
        LibraryOperationAdmission

    data object Rejected : LibraryOperationAdmission
}

internal sealed interface LibraryOperationState {
    data object Idle : LibraryOperationState

    data class Running(val token: LibraryOperationToken) : LibraryOperationState

    data class Cancelling(val token: LibraryOperationToken) :
        LibraryOperationState
}
