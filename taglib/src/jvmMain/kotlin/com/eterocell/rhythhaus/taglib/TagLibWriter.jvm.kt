package com.eterocell.rhythhaus.taglib

actual fun createTagLibWriter(): TagLibWriter = JvmNativeTagLibWriter()

private class JvmNativeTagLibWriter : TagLibWriter {
    override fun writePath(path: String, meta: WriteMeta): WriteResult =
        try {
            val bridge = nativeWriteBridge()
            val status = bridge.writePathNative(path, meta)
            when (status) {
                STATUS_SUCCESS -> WriteResult.Success
                STATUS_UNSUPPORTED ->
                    WriteResult.Unsupported(
                        bridge.lastError ?: "Native write unsupported")
                STATUS_FAILED ->
                    WriteResult.Failed(
                        bridge.lastError ?: "Native write failed")
                else -> WriteResult.Failed("Unknown write status: $status")
            }
        } catch (error: NativeTagLibUnavailableException) {
            WriteResult.Unsupported(
                error.message ?: "Native TagLib writer not available")
        } catch (error: UnsatisfiedLinkError) {
            WriteResult.Unsupported(
                "Native TagLib writer not loaded: ${error.message ?: "unknown"}")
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
