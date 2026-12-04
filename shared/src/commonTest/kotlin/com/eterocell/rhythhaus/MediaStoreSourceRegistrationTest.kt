package com.eterocell.rhythhaus

import com.eterocell.rhythhaus.library.InMemoryLibraryRepository
import com.eterocell.rhythhaus.library.LibraryPlatformKind
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.LibrarySourceAccessStatus
import com.eterocell.rhythhaus.library.androidMediaStoreAudioSource
import com.eterocell.rhythhaus.mediastore.MediaStoreAudioPermissionState
import com.eterocell.rhythhaus.mediastore.registerMediaStoreAudioSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MediaStoreSourceRegistrationTest {
    @Test
    fun deniedOrUnavailableAccessNeverCreatesSourceOrChangesSaf() {
        val saf =
            LibrarySource(
                id = "saf",
                platformKind = LibraryPlatformKind.AndroidSafTree,
                displayName = "Folder",
                handle = "content://tree",
                createdAtEpochMillis = 10,
            )
        for (state in
            MediaStoreAudioPermissionState.entries.filter {
                it != MediaStoreAudioPermissionState.Granted
            }) {
            val repository =
                InMemoryLibraryRepository().apply { upsertSource(saf) }
            assertNull(registerMediaStoreAudioSource(repository, state, 20))
            assertEquals(listOf(saf), repository.sources())
        }
    }

    @Test
    fun reAddingAfterLostAccessRestoresAccessAndKeepsHistory() {
        val repository = InMemoryLibraryRepository()
        val lost =
            androidMediaStoreAudioSource(20)
                .copy(
                    accessStatus = LibrarySourceAccessStatus.LostAccess,
                    lastScanAtEpochMillis = 30,
                )
        repository.upsertSource(lost)

        val repaired =
            registerMediaStoreAudioSource(
                repository, MediaStoreAudioPermissionState.Granted, 40)

        assertEquals(
            lost.copy(accessStatus = LibrarySourceAccessStatus.Available),
            repaired,
        )
        assertEquals(listOf(repaired), repository.sources())
    }

    @Test
    fun explicitAddIsIdempotentAndRetainsExistingSourceHistory() {
        val repository = InMemoryLibraryRepository()
        val created =
            assertNotNull(
                registerMediaStoreAudioSource(
                    repository, MediaStoreAudioPermissionState.Granted, 20),
            )
        // The first registration must persist the source itself; a later
        // upsert must not be what makes the assertion below pass.
        assertEquals(
            listOf(androidMediaStoreAudioSource(20)),
            repository.sources(),
        )
        val scanned = created.copy(lastScanAtEpochMillis = 30)
        repository.upsertSource(scanned)
        assertEquals(
            scanned,
            registerMediaStoreAudioSource(
                repository, MediaStoreAudioPermissionState.Granted, 40))
        assertEquals(listOf(scanned), repository.sources())
    }
}
