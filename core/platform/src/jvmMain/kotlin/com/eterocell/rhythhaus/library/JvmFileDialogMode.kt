package com.eterocell.rhythhaus.library

import java.util.Properties
import java.util.concurrent.atomic.AtomicBoolean

private val dialogActive = AtomicBoolean(false)
private const val directoryProperty = "apple.awt.fileDialogForDirectories"

/**
 * Runs one native file dialog at a time without blocking AWT's nested event
 * loop.
 */
public fun <T> withJvmFileDialogMode(
    directories: Boolean,
    properties: Properties = System.getProperties(),
    block: () -> T,
): T {
    check(dialogActive.compareAndSet(false, true)) {
        "Another file dialog is already open"
    }
    try {
        val previous = properties.getProperty(directoryProperty)
        try {
            if (directories) properties.setProperty(directoryProperty, "true")
            else properties.remove(directoryProperty)
            return block()
        } finally {
            if (previous == null) properties.remove(directoryProperty)
            else properties.setProperty(directoryProperty, previous)
        }
    } finally {
        dialogActive.set(false)
    }
}
