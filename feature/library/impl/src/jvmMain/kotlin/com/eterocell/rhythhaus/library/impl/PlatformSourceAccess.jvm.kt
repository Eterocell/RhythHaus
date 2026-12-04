package com.eterocell.rhythhaus.library.impl

import com.eterocell.rhythhaus.AudioSource
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibrarySourceAccessStatus
import com.eterocell.rhythhaus.library.PlatformSourceAccess
import com.eterocell.rhythhaus.library.droppedFilesFromSource
import com.eterocell.rhythhaus.library.isJvmDroppedFilesSource
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.util.TreeMap

/**
 * JVM filesystem [PlatformSourceAccess] for folders and dropped audio files.
 */
class JvmFolderSourceAccess : PlatformSourceAccess {
    /**
     * Returns the access status for the given source.
     *
     * @param source the library source to inspect.
     */
    override fun accessStatus(
        source: LibrarySource
    ): LibrarySourceAccessStatus {
        if (isJvmDroppedFilesSource(source)) {
            val hasReadableFile = runCatching {
                droppedFilesFromSource(source)
            }
                .getOrDefault(emptyList())
                .any { file -> file.isFile && file.canRead() }
            return if (hasReadableFile) {
                LibrarySourceAccessStatus.Available
            } else {
                LibrarySourceAccessStatus.LostAccess
            }
        }
        val folder = File(source.handle)
        return if (source.platformKind == LibraryPlatformKind.JvmFolder &&
            folder.isDirectory &&
            folder.canRead()) {
            LibrarySourceAccessStatus.Available
        } else {
            LibrarySourceAccessStatus.LostAccess
        }
    }

    /**
     * Scans the given JVM folder source.
     *
     * @param source the library source to scan.
     */
    override fun scan(source: LibrarySource): Sequence<PlatformScanEvent> =
        if (isJvmDroppedFilesSource(source)) {
            scanJvmDroppedFilesSource(source)
        } else {
            scanJvmFolderSource(source)
        }
}

/**
 * Scans a JVM folder source into scan events.
 *
 * @param source the JVM folder library source to scan.
 */
fun scanJvmFolderSource(source: LibrarySource): Sequence<PlatformScanEvent> =
    sequence {
        require(source.platformKind == LibraryPlatformKind.JvmFolder) {
            "JvmFolderSourceAccess can only scan JvmFolder sources"
        }
        val root = File(source.handle)
        require(root.isDirectory && root.canRead()) {
            "Cannot read folder: ${source.handle}"
        }
        yieldAll(scanFolder(source, root, root, mutableSetOf()))
    }

/** Scans the fixed original file paths of a desktop dropped-files source. */
fun scanJvmDroppedFilesSource(
    source: LibrarySource,
): Sequence<PlatformScanEvent> = sequence {
    val sidecarsByFolder = mutableMapOf<File, Map<String, File>>()
    droppedFilesFromSource(source).forEach { file ->
        if (!file.isFile || !file.canRead()) {
            val path = file.path
            yield(
                PlatformScanEvent.Skipped(
                    sourceLocalKey = path.normalizedSourceLocalKey(),
                    displayPath = path,
                    reason = "Cannot read dropped audio file",
                    recoverable = true,
                    identityObserved =
                        !Files.notExists(
                            file.toPath(), LinkOption.NOFOLLOW_LINKS),
                ),
            )
        } else {
            yield(
                audioCandidateForSourceFile(
                    source = source,
                    sourceLocalKey = file.path,
                    displayPath = file.path,
                    displayName = file.name,
                    audioSource = AudioSource.FilePath(file.path),
                    sizeBytes = file.length(),
                    modifiedAtEpochMillis =
                        file.lastModified().takeIf { it > 0L },
                    sidecarLyrics =
                        file.readAdjacentLrc(
                            file.parentFile
                                ?.let { parent ->
                                    sidecarsByFolder.getOrPut(parent) {
                                        runCatching {
                                                parent
                                                    .listFiles()
                                                    ?.sidecarsByStem()
                                                    .orEmpty()
                                            }
                                            .getOrDefault(emptyMap())
                                    }
                                }
                                .orEmpty()),
                ),
            )
        }
    }
}

private fun scanFolder(
    source: LibrarySource,
    root: File,
    folder: File,
    ancestors: MutableSet<Path>,
): Sequence<PlatformScanEvent> = sequence {
    val realPath = folder.toPath().toRealPath()
    check(ancestors.add(realPath)) { "Directory cycle: ${folder.path}" }
    try {
        yield(
            PlatformScanEvent.FolderVisited(
                folder.displayPath(root, source.displayName)))
        val children = folder.listFiles()
        if (children == null) {
            // An unlistable folder must not look empty: its tracks would be
            // treated as missing and deleted by the caller.
            throw IllegalStateException("Cannot read folder: ${folder.path}")
        }
        val sidecars by lazy {
            runCatching { children.sidecarsByStem() }.getOrDefault(emptyMap())
        }
        children
            .sortedWith(
                compareBy<File> { !it.isDirectory }
                    .thenBy { it.name.lowercase() })
            .forEach { child ->
                when {
                    child.isDirectory ->
                        yieldAll(scanFolder(source, root, child, ancestors))
                    child.isFile &&
                        child.extension.equals("lrc", ignoreCase = true) -> Unit
                    child.isFile ->
                        yield(child.toScanEvent(source, root, sidecars))
                }
            }
    } finally {
        ancestors.remove(realPath)
    }
}

private fun File.toScanEvent(
    source: LibrarySource,
    root: File,
    sidecars: Map<String, File>,
): PlatformScanEvent {
    val key = relativeTo(root).invariantSeparatorsPath
    return audioCandidateForSourceFile(
        source = source,
        sourceLocalKey = key,
        displayPath = key,
        displayName = name,
        audioSource = AudioSource.FilePath(absolutePath),
        sizeBytes = length(),
        modifiedAtEpochMillis = lastModified().takeIf { it > 0L },
        sidecarLyrics = readAdjacentLrc(sidecars),
    )
}

private fun Array<File>.sidecarsByStem(): Map<String, File> {
    val sidecars = TreeMap<String, File>(String.CASE_INSENSITIVE_ORDER)
    for (file in this) {
        if (file.extension.equals("lrc", ignoreCase = true) &&
            file.isFile &&
            file.length() <= MAX_LRC_BYTES) {
            sidecars.putIfAbsent(
                file.name.substringBeforeLast('.', file.name), file)
        }
    }
    return sidecars
}

private fun File.readAdjacentLrc(sidecars: Map<String, File>): String? =
    runCatching {
        sidecars[name.substringBeforeLast('.', name)]?.inputStream()?.use {
            input ->
            val bytes = input.readNBytes((MAX_LRC_BYTES + 1L).toInt())
            if (bytes.size.toLong() > MAX_LRC_BYTES) null
            else bytes.toString(Charsets.UTF_8)
        }
    }
    .getOrNull()

private const val MAX_LRC_BYTES = 512 * 1024L

private fun File.displayPath(root: File, fallback: String): String {
    if (this == root) return fallback
    return relativeTo(root).invariantSeparatorsPath.ifBlank { fallback }
}

/** Creates the JVM folder source access implementation. */
actual fun createPlatformSourceAccess(): PlatformSourceAccess =
    JvmFolderSourceAccess()
