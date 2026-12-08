package com.eterocell.rhythhaus.platform

import java.io.File

/**
 * Resolves the user home directory or fails with a clear message when
 * `user.home` is unset.
 */
public fun jvmUserHome(): String =
    System.getProperty("user.home")
        ?: error(
            "Cannot resolve the user home directory (user.home is not set)")

/**
 * Builds a file under the user home directory and ensures its parent directory
 * exists, failing loudly when directory creation fails.
 */
public fun jvmAppDataFile(relativePath: String): File {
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
