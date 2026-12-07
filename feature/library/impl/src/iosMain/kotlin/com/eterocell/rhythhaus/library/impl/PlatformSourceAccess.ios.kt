package com.eterocell.rhythhaus.library.impl

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibrarySourceAccessStatus
import com.eterocell.rhythhaus.library.PlatformSourceAccess
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.value
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.timeIntervalSince1970
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread

/** iOS app-local folder [PlatformSourceAccess] for library sources. */
class IOSAppLocalSourceAccess : PlatformSourceAccess {
    /**
     * Returns the access status for the given source.
     *
     * @param source the library source to inspect.
     */
    override fun accessStatus(
        source: LibrarySource
    ): LibrarySourceAccessStatus {
        if (source.platformKind != LibraryPlatformKind.IosAppLocal)
            return LibrarySourceAccessStatus.LostAccess
        return if (NSFileManager.defaultManager.fileExistsAtPath(
            source.handle)) {
            LibrarySourceAccessStatus.Available
        } else {
            LibrarySourceAccessStatus.LostAccess
        }
    }

    /**
     * Scans the given app-local folder source.
     *
     * @param source the library source to scan.
     */
    override fun scan(source: LibrarySource): Sequence<PlatformScanEvent> =
        sequence {
            require(source.platformKind == LibraryPlatformKind.IosAppLocal) {
                "IOSAppLocalSourceAccess can only scan IosAppLocal sources"
            }
            require(
                NSFileManager.defaultManager.fileExistsAtPath(source.handle)) {
                    "Cannot read app-local music folder: ${source.handle}"
                }
            yieldAll(scanIosFolder(source, source.handle, emptyList()))
        }
}

@OptIn(ExperimentalForeignApi::class)
private fun scanIosFolder(
    source: LibrarySource,
    folderPath: String,
    pathSegments: List<String>,
): Sequence<PlatformScanEvent> = sequence {
    val displayPath =
        pathSegments.joinToString("/").ifBlank { source.displayName }
    yield(PlatformScanEvent.FolderVisited(displayPath))
    val children =
        listIosDirectory(folderPath, displayPath).filterIsInstance<String>()
    val sidecarsByStem = buildMap {
        // Keep the first match in the original directory listing order.
        for (name in children) {
            if (name.isLrcFileName()) getOrPut(name.lrcStemKey()) { name }
        }
    }
    children
        .sortedBy { it.lowercase() }
        .forEach { name ->
            if (name.startsWith('.')) return@forEach
            val path = "$folderPath/$name"
            if (isDirectory(path)) {
                yieldAll(scanIosFolder(source, path, pathSegments + name))
            } else if (name.isLrcFileName()) {
                return@forEach
            } else {
                val relativeSegments = pathSegments + name
                val relativePath = relativeSegments.sourceLocalKey()
                val facts = fileFacts(path)
                val sidecar =
                    if (sidecarsByStem.isEmpty()) null
                    else sidecarsByStem[name.lrcStemKey()]
                yield(
                    audioCandidateForSourceFile(
                        source = source,
                        sourceLocalKey = relativePath,
                        displayPath = relativePath,
                        displayName = name,
                        audioSource =
                            AudioSource.FilePath(
                                relativeSegments.joinToString("/")),
                        metadataAudioSource = AudioSource.FilePath(path),
                        sizeBytes = facts.sizeBytes,
                        modifiedAtEpochMillis = facts.modifiedAtEpochMillis,
                        sidecarLyrics =
                            sidecar?.let { readLrc("$folderPath/$it") },
                    ),
                )
            }
        }
}

@OptIn(ExperimentalForeignApi::class)
private fun listIosDirectory(path: String, displayPath: String): List<*> =
    memScoped {
        val failure = alloc<ObjCObjectVar<NSError?>> { value = null }
        NSFileManager.defaultManager.contentsOfDirectoryAtPath(
            path, error = failure.ptr)
            ?: error(
                "Cannot read folder: $displayPath" +
                    (failure.value?.localizedDescription?.let { ": $it" }
                        ?: ""),
            )
    }

private fun String.isLrcFileName(): Boolean =
    endsWith(".lrc", ignoreCase = true)

private fun String.lrcStemKey(): String {
    val end = lastIndexOf('.').let { if (it < 0) length else it }
    // Match Kotlin's equals(ignoreCase = true), including final Greek sigma.
    return buildString(end) {
        for (index in 0 until end) {
            append(this@lrcStemKey[index].uppercaseChar().lowercaseChar())
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun readLrc(path: String): String? {
    val size = fileSize(path) ?: return null
    if (size > MAX_LRC_BYTES) return null
    return memScoped {
        val file = fopen(path, "rb") ?: return null
        try {
            val buffer = allocArray<ByteVar>((MAX_LRC_BYTES + 1L).toInt())
            val total =
                fread(
                        buffer,
                        1u,
                        (MAX_LRC_BYTES + 1L).toULong(),
                        file,
                    )
                    .toInt()
            if (total > MAX_LRC_BYTES) null
            else buffer.readBytes(total).decodeToString()
        } finally {
            fclose(file)
        }
    }
}

private const val MAX_LRC_BYTES = 512 * 1024L

/** Returns the app-local music folder path. */
@OptIn(ExperimentalForeignApi::class)
fun appLocalMusicFolderPath(): String {
    val urls =
        NSFileManager.defaultManager.URLsForDirectory(
            directory = NSDocumentDirectory,
            inDomains = NSUserDomainMask,
        )
    val documentsUrl =
        urls.firstOrNull() as? NSURL
            ?: error("iOS documents directory is unavailable")
    return documentsUrl.path.orEmpty().trimEnd('/')
}

@OptIn(ExperimentalForeignApi::class)
private fun isDirectory(path: String): Boolean {
    val attributes =
        NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
            ?: return false
    return attributes[platform.Foundation.NSFileType] ==
        platform.Foundation.NSFileTypeDirectory
}

@OptIn(ExperimentalForeignApi::class)
private fun fileSize(path: String): Long? {
    return fileFacts(path).sizeBytes
}

private class IosFileFacts(
    val sizeBytes: Long?,
    val modifiedAtEpochMillis: Long?,
)

@OptIn(ExperimentalForeignApi::class)
private fun fileFacts(path: String): IosFileFacts {
    val attributes =
        NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
            ?: return IosFileFacts(null, null)
    val sizeBytes =
        (attributes[NSFileSize] as? NSNumber)?.longLongValue?.takeIf {
            it >= 0L
        }
    val modifiedAtEpochMillis =
        (attributes[NSFileModificationDate] as? platform.Foundation.NSDate)
            ?.timeIntervalSince1970
            ?.let { (it * 1000).toLong() }
    return IosFileFacts(sizeBytes, modifiedAtEpochMillis)
}

/** Creates the iOS app-local source access implementation. */
actual fun createPlatformSourceAccess(): PlatformSourceAccess =
    IOSAppLocalSourceAccess()
