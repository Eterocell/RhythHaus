package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class OwnershipLockTest {
    @Test
    fun nestedOwnershipDoesNotDeadlock() = runBlocking {
        val lock = OwnershipLock()
        val completed = CompletableDeferred<List<String>>()
        // Keep the worker outside runBlocking so a non-recursive lock fails
        // the bounded await instead of hanging the simulator test process.
        CoroutineScope(Dispatchers.Default).launch {
            val events = mutableListOf<String>()
            lock.withLock {
                events += "outer claim"
                lock.withLock { events += "nested settlement" }
                events += "outer completion"
            }
            completed.complete(events)
        }

        assertEquals(
            listOf("outer claim", "nested settlement", "outer completion"),
            withTimeout(5_000) { completed.await() },
        )
    }
}
