package com.eterocell.rhythhaus

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal fun iosPreferencePath(
    fileName: String,
    applicationSupport: Path = iosApplicationSupportPath(),
): Path = memScoped {
    val folder = applicationSupport / "RhythHaus"
    val failure = alloc<ObjCObjectVar<NSError?>> { value = null }
    val created =
        NSFileManager.defaultManager.createDirectoryAtPath(
            folder.toString(),
            withIntermediateDirectories = true,
            attributes = null,
            error = failure.ptr,
        )
    if (!created) {
        throw IOException(
            "Could not create RhythHaus preference directory $folder: " +
                failure.value?.localizedDescription.orEmpty())
    }
    folder / fileName
}

@OptIn(ExperimentalForeignApi::class)
private fun iosApplicationSupportPath(): Path = memScoped {
    val failure = alloc<ObjCObjectVar<NSError?>> { value = null }
    val path =
        NSFileManager.defaultManager
            .URLForDirectory(
                directory = NSApplicationSupportDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = true,
                error = failure.ptr,
            )
            ?.path
            ?: throw IOException(
                "Could not resolve iOS Application Support directory: " +
                    failure.value?.localizedDescription.orEmpty())
    path.toPath()
}
