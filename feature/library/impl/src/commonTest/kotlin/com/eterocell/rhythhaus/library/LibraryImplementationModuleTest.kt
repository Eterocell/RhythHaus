package com.eterocell.rhythhaus.library

import com.eterocell.rhythhaus.library.impl.AudioMetadataReader
import com.eterocell.rhythhaus.library.impl.PlatformScanEvent
import com.eterocell.rhythhaus.taglib.TagLibReader
import com.eterocell.rhythhaus.taglib.TagReadResult
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

class LibraryImplementationModuleTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun libraryModuleProvidesTagLibReaderAndAudioMetadataReader() {
        stopKoin()
        val application = startKoin { modules(libraryImplementationModule()) }
        val koin = application.koin

        assertNotNull(koin.get<TagLibReader>())
        assertNotNull(koin.get<AudioMetadataReader>())
    }

    @Test
    fun koinResolvesLibraryScannerFromTestSafeDependencies() {
        stopKoin()
        val koinApplication = startKoin {
            modules(
                module {
                    single<TagLibReader> { FakeTagLibReader }
                    single { AudioMetadataReader(tagLibReader = get()) }
                    single<LibraryRepository> { InMemoryLibraryRepository() }
                    single<PlatformSourceAccess> { FakePlatformSourceAccess }
                    single {
                        val platformAccess = get<PlatformSourceAccess>()
                        LibraryScanner(
                            repository = get(),
                            platformScanner = platformAccess,
                            metadataReader = get(),
                            now = { 100L },
                            idFactory = { prefix -> "$prefix-id" },
                        )
                    }
                },
            )
        }

        val scanner = koinApplication.koin.get<LibraryScanner>()
        val source =
            LibrarySource(
                id = "source-1",
                platformKind = LibraryPlatformKind.JvmFolder,
                displayName = "Music",
                handle = "/Music",
                createdAtEpochMillis = 1L,
            )

        val result = scanner.scan(source)

        assertEquals(ScanStatus.Completed, result.status)
        assertEquals(0, result.filesVisited)
    }
}

private object FakePlatformSourceAccess : PlatformSourceAccess {
    override fun scan(source: LibrarySource): Sequence<PlatformScanEvent> =
        emptySequence()
}

private object FakeTagLibReader : TagLibReader {
    override fun readPath(path: String): TagReadResult =
        TagReadResult.Unsupported("not used")

    override fun readProperties(path: String): Map<String, String> = emptyMap()
}
