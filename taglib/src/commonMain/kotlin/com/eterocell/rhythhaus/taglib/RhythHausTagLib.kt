package com.eterocell.rhythhaus.taglib

interface TagLibReader {
    fun readPath(path: String): TagReadResult

    fun readFd(fd: Int, displayName: String): TagReadResult =
        TagReadResult.Unsupported(
            "Native TagLib reader does not support file descriptors")

    fun readProperties(path: String): Map<String, String>
}

expect fun createTagLibReader(): TagLibReader

object RhythHausTagLib {
    fun readPath(
        path: String,
        reader: TagLibReader = defaultReader(),
    ): TagReadResult = reader.readPath(path)

    fun readFd(
        fd: Int,
        displayName: String,
        reader: TagLibReader = defaultReader(),
    ): TagReadResult = reader.readFd(fd, displayName)

    fun readProperties(
        path: String,
        reader: TagLibReader = defaultReader(),
    ): Map<String, String> = reader.readProperties(path)
}

// createTagLibReader() as a default argument allocated a new platform reader
// (and native bridge load) on every call; keep one per process instead.
private val sharedTagLibReader: TagLibReader by lazy { createTagLibReader() }

private fun defaultReader(): TagLibReader = sharedTagLibReader
