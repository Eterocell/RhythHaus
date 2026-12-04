package com.eterocell.rhythhaus.taglib

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class RhythHausTagLibTest {
    @Test
    fun readPathDelegatesToReader() {
        val expected =
            TagReadResult.Found(
                TagMetadata(
                    title = "Maple Garden",
                    artist = "RhythHaus",
                    durationMillis = 123_000,
                    bitrate = 320,
                    sampleRate = 44_100,
                    channels = 2,
                ),
            )
        val reader = RecordingReader(expected)

        val result =
            RhythHausTagLib.readPath("/music/maple-garden.flac", reader)

        assertSame(expected, result)
        assertEquals(listOf("/music/maple-garden.flac"), reader.paths)
    }

    @Test
    fun defaultReadFdIsUnsupportedThroughTheReaderContract() {
        // Exercises the production default in TagLibReader rather than a
        // hand-built result literal.
        val reader = PlainReader()

        val result =
            assertIs<TagReadResult.Unsupported>(reader.readFd(7, "track.mp3"))

        assertEquals(
            "Native TagLib reader does not support file descriptors",
            result.reason,
        )
    }

    @Test
    fun readFdAndReadPropertiesDelegateToTheReader() {
        val expected = TagReadResult.Unsupported("no descriptors here")
        val reader = RecordingReader(expected)

        assertSame(expected, RhythHausTagLib.readFd(3, "track.flac", reader))
        assertEquals(3, reader.fileDescriptors.single())
        assertEquals("track.flac", reader.displayNames.single())
        assertEquals(
            mapOf("TITLE" to "Maple Garden"),
            RhythHausTagLib.readProperties("/music/a.flac", reader))
        assertEquals(listOf("/music/a.flac"), reader.paths)
    }

    private class RecordingReader(
        private val result: TagReadResult,
    ) : TagLibReader {
        val paths = mutableListOf<String>()
        val fileDescriptors = mutableListOf<Int>()
        val displayNames = mutableListOf<String>()

        override fun readPath(path: String): TagReadResult {
            paths += path
            return result
        }

        override fun readFd(fd: Int, displayName: String): TagReadResult {
            fileDescriptors += fd
            displayNames += displayName
            return result
        }

        override fun readProperties(path: String): Map<String, String> {
            paths += path
            return mapOf("TITLE" to "Maple Garden")
        }
    }

    private class PlainReader : TagLibReader {
        override fun readPath(path: String): TagReadResult =
            TagReadResult.Unsupported("unused")

        override fun readProperties(path: String): Map<String, String> =
            emptyMap()
    }
}
