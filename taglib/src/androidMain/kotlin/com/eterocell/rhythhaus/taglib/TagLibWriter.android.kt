package com.eterocell.rhythhaus.taglib

actual fun createTagLibWriter(): TagLibWriter = AndroidNativeTagLibWriter()

private class AndroidNativeTagLibWriter : TagLibWriter {
    override fun writePath(path: String, meta: WriteMeta): WriteResult =
        try {
            val bridge = nativeWriteBridge()
            val status = bridge.writePathNative(path, meta)
            when (status) {
                STATUS_SUCCESS -> WriteResult.Success
                STATUS_UNSUPPORTED ->
                    WriteResult.Unsupported(
                        bridge.lastError ?: ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE)
                STATUS_FAILED ->
                    WriteResult.Failed(
                        bridge.lastError ?: ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE)
                else ->
                    WriteResult.Failed(
                        "$ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE (unknown status $status)")
            }
        } catch (error: NativeTagLibUnavailableException) {
            WriteResult.Unsupported(
                error.message ?: ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE)
        } catch (error: UnsatisfiedLinkError) {
            WriteResult.Unsupported(
                "$ANDROID_TAGLIB_NOT_PACKAGED_MESSAGE (${error.message ?: "unknown linker error"})")
        } catch (error: Exception) {
            WriteResult.Failed(
                "Native TagLib writer failed: ${error.message ?: error::class.simpleName}")
        }
}

private class NativeWriteBridge {
    var lastError: String? = null
        private set

    init {
        NativeTagLibLibrary.load()
    }

    external fun writePathNative(path: String, meta: WriteMeta): Int
}

private val sharedNativeWriteBridge: NativeWriteBridge by lazy {
    NativeWriteBridge()
}

private fun nativeWriteBridge(): NativeWriteBridge = sharedNativeWriteBridge

private const val STATUS_SUCCESS = 0
private const val STATUS_UNSUPPORTED = 1
private const val STATUS_FAILED = 2
