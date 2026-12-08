package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.di.startSharedAppProcess
import com.eterocell.rhythhaus.library.IOSLibraryImportBridge
import com.eterocell.rhythhaus.library.IOSLibraryImportProvider
import com.eterocell.rhythhaus.playlistbackup.IOSPlaylistBackupDocumentBridge
import com.eterocell.rhythhaus.playlistbackup.IOSPlaylistBackupDocumentProvider

/**
 * Explicit bundle of Swift-owned platform providers supplied once by the iOS
 * host at process bootstrap.
 */
public class IOSPlatformBridges(
    /** Native AVAudioPlayer provider. */
    public val audioPlayerProvider: IOSAudioPlayerProvider,
    /** Native Files.app playlist backup document provider. */
    public val playlistBackupDocumentProvider:
        IOSPlaylistBackupDocumentProvider,
    /** Native Files.app audio import provider. */
    public val libraryImportProvider: IOSLibraryImportProvider,
)

/**
 * Registers all Swift-owned platform bridges atomically and starts the shared
 * Koin-managed app process.
 */
public fun startSharedIOSApp(bridges: IOSPlatformBridges) {
    IOSAudioPlayerBridge.provider = bridges.audioPlayerProvider
    IOSPlaylistBackupDocumentBridge.provider =
        bridges.playlistBackupDocumentProvider
    IOSLibraryImportBridge.provider = bridges.libraryImportProvider
    startSharedAppProcess()
}
