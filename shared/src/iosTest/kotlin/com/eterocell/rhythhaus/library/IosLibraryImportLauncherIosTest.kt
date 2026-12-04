package com.eterocell.rhythhaus.library

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

class IosLibraryImportLauncherIosTest {
    private var previousProvider: IOSLibraryImportProvider? = null

    @BeforeTest
    fun isolateProvider() {
        previousProvider = IOSLibraryImportBridge.provider
        IOSLibraryImportBridge.provider = null
    }

    @AfterTest
    fun restoreProvider() {
        IOSLibraryImportBridge.provider = previousProvider
        previousProvider = null
    }

    @Test
    fun secondLaunchRejectedUntilFirstTerminalCompletion() {
        val results = mutableListOf<PlatformFolderPickResult>()
        val provider = RecordingProvider()
        IOSLibraryImportBridge.provider = provider
        val launcher =
            IosLibraryImportLauncher(
                { "prepare failed" },
                { results += it },
            )

        launcher.launch()
        launcher.launch()

        assertEquals(1, provider.calls.size)
        assertTrue(launcher.isImportActive)
        provider.calls
            .single()
            .completion
            .complete(
                status = IOSLibraryImportStatus.CANCELLED,
                imported = 0,
                duplicates = 0,
                unsupported = 0,
                failed = 0,
                message = null,
            )
        assertFalse(launcher.isImportActive)
        assertEquals(
            listOf<PlatformFolderPickResult>(
                PlatformFolderPickResult.Cancelled),
            results,
        )

        // The terminal completion must release the guard: a further launch has
        // to reach the provider again.
        launcher.launch()
        assertEquals(2, provider.calls.size)
        assertTrue(launcher.isImportActive)
    }

    @Test
    fun defaultSourceExposesTheExistingIosManagedDocumentsDirectory() {
        val source = assertNotNull(defaultPlatformLibrarySource())
        val results = mutableListOf<PlatformFolderPickResult>()
        IOSLibraryImportBridge.provider = RecordingProvider()
        val launcher =
            IosLibraryImportLauncher({ "prepare failed" }, results::add)

        launcher.launch()

        assertEquals("ios-app-local", source.id)
        assertEquals(LibraryPlatformKind.IosAppLocal, source.platformKind)
        assertEquals("RhythHaus", source.displayName)
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(source.handle))
        assertEquals(
            source.handle,
            (IOSLibraryImportBridge.provider as RecordingProvider)
                .calls
                .single()
                .destinationPath,
            "imports must target the managed Documents/RhythHaus folder",
        )
    }

    @OptIn(ExperimentalForeignApi::class)
    @Test
    fun managedFolderMustBeADirectory() {
        val manager = NSFileManager.defaultManager
        val path = NSTemporaryDirectory() + NSUUID().UUIDString
        try {
            assertTrue(
                manager.createFileAtPath(
                    path, contents = null, attributes = null))
            assertFailsWith<IllegalStateException> {
                ensureAppLocalMusicFolder(path)
            }
        } finally {
            manager.removeItemAtPath(path, error = null)
        }
    }

    @Test
    fun unavailableMessageUsesCurrentLocalization() {
        var message = "old message"
        val results = mutableListOf<PlatformFolderPickResult>()
        val launcher = IosLibraryImportLauncher({ message }, results::add)
        message = "new message"

        launcher.launch()

        assertEquals(
            PlatformFolderPickResult.Unavailable("new message"),
            results.single())
    }

    private class RecordingProvider : IOSLibraryImportProvider {
        data class Call(
            val destinationPath: String,
            val completion: IOSLibraryImportCompletion
        )

        val calls = mutableListOf<Call>()

        override fun importAudio(
            destinationPath: String,
            completion: IOSLibraryImportCompletion,
        ) {
            calls += Call(destinationPath, completion)
        }
    }
}
