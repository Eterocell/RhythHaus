package com.eterocell.rhythhaus

import java.io.File

/**
 * Resolves the user home directory or fails with a clear message. A null
 * `user.home` would otherwise make `File(parent, child)` silently resolve to a
 * path relative to the process working directory, hiding the misconfiguration.
 */
internal fun jvmUserHome(): String =
    System.getProperty("user.home")
        ?: error(
            "Cannot resolve the user home directory (user.home is not set)")

/**
 * Builds a preferences file under the user home and ensures its parent
 * directory exists, failing loudly when the directory cannot be created.
 */
internal fun jvmAppDataFile(relativePath: String): File {
    val file = File(jvmUserHome(), relativePath)
    val parent = file.parentFile
    check(
        parent == null ||
            parent.isDirectory ||
            parent.mkdirs() ||
            parent.isDirectory) {
            "Could not create preferences directory: $parent"
        }
    return file
}
