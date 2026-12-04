package com.eterocell.rhythhaus.di

import com.eterocell.rhythhaus.library.LibraryDatabase
import com.eterocell.rhythhaus.library.LibraryRepository
import com.eterocell.rhythhaus.library.PlaylistRepository
import com.eterocell.rhythhaus.library.playlistsImplementationModule
import com.eterocell.rhythhaus.library.ui.PlaylistStateOwner
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class RhythHausDiFactoryJvmTest {
    @Test
    fun playlistFactoryOwnsPlaylistRepositoryWithoutLoadingLibraryFactory() {
        val databaseFile = Files.createTempFile("rhythhaus-di", ".db").toFile()
        val database = LibraryDatabase(databaseFile)
        val application =
            koinApplication {
                modules(
                    module { single<LibraryDatabase> { database } },
                    playlistsImplementationModule(),
                )
            }

        try {
            val koin = application.koin
            assertTrue(koin.get<PlaylistRepository>().playlists().isEmpty())
            assertSame(
                koin.get<PlaylistRepository>(), koin.get<PlaylistRepository>())
            assertSame(
                koin.get<PlaylistStateOwner>(), koin.get<PlaylistStateOwner>())
            assertNull(koin.getOrNull<LibraryRepository>())
        } finally {
            application.close()
            database.driver.close()
            databaseFile.delete()
        }
    }
}
