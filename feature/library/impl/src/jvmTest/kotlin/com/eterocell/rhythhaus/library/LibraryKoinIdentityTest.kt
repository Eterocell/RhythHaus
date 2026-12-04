package com.eterocell.rhythhaus.library

import com.eterocell.rhythhaus.library.impl.JvmFolderSourceAccess
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class LibraryKoinIdentityTest {
    @Test
    fun productionModuleResolvesLibrarySingletonsToStableIdentities() {
        val directory = Files.createTempDirectory("library-koin-test").toFile()
        val database = LibraryDatabase(directory.resolve("library.db"))
        val application = koinApplication {
            allowOverride(true)
            modules(
                libraryImplementationModule(), module { single { database } })
        }
        try {
            val koin = application.koin
            val repository = koin.get<LibraryRepository>()
            assertIs<SqlDelightLibraryRepository>(repository)
            assertSame(repository, koin.get<LibraryRepository>())

            val scanner = koin.get<LibraryScanner>()
            assertIs<LibraryScanner>(scanner)
            assertSame(scanner, koin.get<LibraryScanner>())

            val sourceAccess = koin.get<PlatformSourceAccess>()
            assertIs<JvmFolderSourceAccess>(sourceAccess)
            assertSame(sourceAccess, koin.get<PlatformSourceAccess>())

            assertSame(database, koin.get<LibraryDatabase>())
        } finally {
            application.close()
            database.driver.close()
            directory.deleteRecursively()
        }
    }
}
