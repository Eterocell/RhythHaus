package com.eterocell.rhythhaus

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File
import kotlinx.coroutines.channels.Channel

/**
 * An accepted drop must survive until the consumer drains it. Reject overflow.
 */
internal fun desktopDropQueue(): Channel<List<String>> = Channel(capacity = 1)

/**
 * Resolves the absolute paths carried by a Java file-list transferable, or
 * `null` when the drag does not carry files. The transferable's data lookup can
 * throw (`UnsupportedFlavorException`, `IOException`), so the read is guarded
 * here rather than at each call site.
 */
internal fun desktopDroppedFilePaths(
    transferable: Transferable
): List<String>? {
    val flavor = DataFlavor.javaFileListFlavor
    if (!runCatching { transferable.isDataFlavorSupported(flavor) }
        .getOrDefault(false)) {
        return null
    }
    val data =
        runCatching { transferable.getTransferData(flavor) }.getOrNull()
            as? List<*> ?: return null
    if (data.any { it !is File }) return null
    return data.map { (it as File).path }
}

/** True when [transferable] carries a file list this host can accept. */
internal fun desktopDropCanStart(
    transferable: Transferable,
    isAvailable: Boolean,
): Boolean =
    isAvailable &&
        runCatching {
                transferable.isDataFlavorSupported(
                    DataFlavor.javaFileListFlavor)
            }
            .getOrDefault(false)

/**
 * Admits one drop: resolves the paths, hands them to [onFilesDropped], and
 * reports whether the drop was accepted. Any failure while reading the
 * transferable or delivering the paths rejects the drop instead of escaping
 * into the AWT event thread.
 */
internal fun admitDesktopDrop(
    transferable: Transferable,
    isAvailable: Boolean,
    onFilesDropped: (List<String>) -> Boolean,
): Boolean {
    if (!isAvailable) return false
    val paths = desktopDroppedFilePaths(transferable) ?: return false
    return runCatching { onFilesDropped(paths) }.getOrDefault(false)
}
