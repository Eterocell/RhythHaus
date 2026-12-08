package com.eterocell.rhythhaus.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * Resolves the iOS Application Support directory path for RhythHaus preference
 * storage and ensures the `RhythHaus` directory exists.
 */
@OptIn(ExperimentalForeignApi::class)
public fun iosPreferenceFilePath(
    fileName: String,
    applicationSupportPath: String? = null,
): String = memScoped {
    val base = applicationSupportPath ?: iosApplicationSupportPath()
    val folder = "${base.trimEnd('/')}/RhythHaus"
    val failure = alloc<ObjCObjectVar<NSError?>> { value = null }
    val created =
        NSFileManager.defaultManager.createDirectoryAtPath(
            folder,
            withIntermediateDirectories = true,
            attributes = null,
            error = failure.ptr,
        )
    if (!created) {
        throw IllegalStateException(
            "Could not create RhythHaus preference directory $folder: " +
                failure.value?.localizedDescription.orEmpty())
    }
    "$folder/$fileName"
}

@OptIn(ExperimentalForeignApi::class)
private fun iosApplicationSupportPath(): String = memScoped {
    val failure = alloc<ObjCObjectVar<NSError?>> { value = null }
    NSFileManager.defaultManager
        .URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = failure.ptr,
        )
        ?.path
        ?: throw IllegalStateException(
            "Could not resolve iOS Application Support directory: " +
                failure.value?.localizedDescription.orEmpty())
}
