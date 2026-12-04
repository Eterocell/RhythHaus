package com.eterocell.rhythhaus.taglib

actual fun createTagLibReader(): TagLibReader = AndroidNativeTagLibReader()

private class AndroidNativeTagLibReader : TagLibReader {
    override fun readPath(path: String): TagReadResult = nativeRead {
        readPathNative(path)
    }

    override fun readFd(fd: Int, displayName: String): TagReadResult =
        nativeRead {
            readFdNative(fd, displayName)
        }

    override fun readProperties(path: String): Map<String, String> =
        try {
            nativeBridge().readPropertiesNative(path).orEmpty()
        } catch (error: NativeTagLibUnavailableException) {
            emptyMap()
        } catch (error: UnsatisfiedLinkError) {
            emptyMap()
        } catch (error: Exception) {
            emptyMap()
        }

    // System.loadLibrary can also throw SecurityException and the JNI glue can
    // raise any RuntimeException; neither may escape the TagLibReader contract.
    private inline fun nativeRead(
        call: NativeTagLibBridge.() -> NativeTagLibReadResult
    ): TagReadResult =
        try {
            nativeBridge().call().toTagReadResult()
        } catch (error: NativeTagLibUnavailableException) {
            TagReadResult.Unsupported(
                error.message ?: ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE)
        } catch (error: UnsatisfiedLinkError) {
            TagReadResult.Unsupported(
                "$ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE (${error.message ?: "unknown linker error"})")
        } catch (error: Exception) {
            TagReadResult.Failed(
                "Native TagLib reader failed: ${error.message ?: error::class.simpleName}")
        }
}

private class NativeTagLibBridge {
    init {
        NativeTagLibLibrary.load()
    }

    external fun readPathNative(path: String): NativeTagLibReadResult

    external fun readFdNative(
        fd: Int,
        displayName: String
    ): NativeTagLibReadResult

    external fun readPropertiesNative(path: String): Map<String, String>?
}

// Loaded once per process: re-creating the bridge per call re-ran the library
// lookup for every file.
private val sharedNativeTagLibBridge: NativeTagLibBridge by lazy {
    NativeTagLibBridge()
}

private fun nativeBridge(): NativeTagLibBridge = sharedNativeTagLibBridge

internal data class NativeTagLibReadResult(
    val status: Int,
    val errorMessage: String?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val genre: String?,
    val comment: String?,
    val year: Int,
    val track: Int,
    val trackTotal: Int,
    val discNumber: Int,
    val discTotal: Int,
    val durationSeconds: Int,
    val bitrate: Int,
    val sampleRate: Int,
    val channels: Int,
    val artworkMimeType: String?,
    val artworkBytes: ByteArray?,
    val replayGainTrackGain: String? = null,
    val replayGainTrackPeak: String? = null,
    val replayGainAlbumGain: String? = null,
    val replayGainAlbumPeak: String? = null,
    val lyrics: String? = null,
) {
    fun toTagReadResult(): TagReadResult =
        when (status) {
            STATUS_FOUND ->
                TagReadResult.Found(
                    TagMetadata(
                        title = title,
                        artist = artist,
                        album = album,
                        albumArtist = albumArtist,
                        genre = genre,
                        comment = comment,
                        lyrics = lyrics,
                        year = year.positiveOrNull(),
                        trackNumber = track.positiveOrNull(),
                        trackTotal = trackTotal.positiveOrNull(),
                        discNumber = discNumber.positiveOrNull(),
                        discTotal = discTotal.positiveOrNull(),
                        durationMillis =
                            durationSeconds.positiveOrNull()?.times(1_000L),
                        bitrate = bitrate.positiveOrNull(),
                        sampleRate = sampleRate.positiveOrNull(),
                        channels = channels.positiveOrNull(),
                        artwork =
                            if (artworkBytes != null &&
                                artworkBytes.isNotEmpty()) {
                                EmbeddedArtwork(artworkMimeType, artworkBytes)
                            } else {
                                null
                            },
                        replayGainTrackGain = replayGainTrackGain,
                        replayGainTrackPeak = replayGainTrackPeak,
                        replayGainAlbumGain = replayGainAlbumGain,
                        replayGainAlbumPeak = replayGainAlbumPeak,
                    ),
                )

            STATUS_UNSUPPORTED ->
                TagReadResult.Unsupported(
                    errorMessage
                        ?: "Native TagLib reader does not support this Android path")

            STATUS_FAILED ->
                TagReadResult.Failed(
                    errorMessage ?: "Native TagLib reader failed on Android")

            else ->
                TagReadResult.Failed(
                    "Native TagLib reader returned unknown Android status: $status")
        }

    private fun Int.positiveOrNull(): Int? = takeIf { it > 0 }

    private companion object {
        const val STATUS_FOUND = 0
        const val STATUS_UNSUPPORTED = 1
        const val STATUS_FAILED = 2
    }
}

internal object NativeTagLibLibrary {
    private var loaded = false

    @Synchronized
    fun load() {
        if (loaded) return

        try {
            System.loadLibrary("rhythhaus_taglib")
            loaded = true
        } catch (error: UnsatisfiedLinkError) {
            throw NativeTagLibUnavailableException(
                "$ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE (${error.message ?: "unknown linker error"})")
        }
    }
}

internal const val ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE =
    "Native TagLib Android binding is scaffolded, but no Android TagLib source/prebuilt library is packaged yet; " +
        "add the Android TagLib build or ABI prebuilts before enabling metadata reads"

internal class NativeTagLibUnavailableException(message: String) :
    RuntimeException(message)
