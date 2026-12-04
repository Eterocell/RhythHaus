package com.eterocell.rhythhaus

import platform.Foundation.NSRecursiveLock

/**
 * Apple actual: a Foundation [NSRecursiveLock] provides the blocking ownership
 * lock on iOS targets, where the common stdlib has no portable `synchronized`.
 *
 * A recursive lock is required for parity with the JVM/Android monitor actual:
 * the shared controller legitimately re-enters the selection gate from helper
 * functions, which would deadlock on a non-recursive
 * [platform.Foundation.NSLock].
 */
internal actual class OwnershipLock actual constructor() {
    private val lock = NSRecursiveLock()

    actual fun <T> withLock(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }
}
