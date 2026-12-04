package com.eterocell.rhythhaus.library

import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformFolderPickerAndroidTest {
    @Test
    fun providerDocumentNameIsPreferred() {
        assertEquals(
            "Music",
            androidSafDisplayName(
                providerName = "Music",
                lastPathSegment = "primary:Other",
                stableUri = "content://tree/primary%3AOther",
            ),
        )
    }

    @Test
    fun blankProviderNameFallsBackToTreeDocumentId() {
        assertEquals(
            "Music",
            androidSafDisplayName(
                providerName = "   ",
                lastPathSegment = "primary:Music",
                stableUri = "content://tree/primary%3AMusic",
            ),
        )
    }

    @Test
    fun nestedTreeDocumentIdFallsBackToDeepestSegment() {
        assertEquals(
            "Albums",
            androidSafDisplayName(
                providerName = null,
                lastPathSegment = "primary:Music/Albums",
                stableUri = "content://tree/primary%3AMusic%2FAlbums",
            ),
        )
    }

    @Test
    fun missingOrBlankDocumentIdFallsBackToStableUri() {
        val uri = "content://tree/primary%3AMusic"
        assertEquals(
            uri,
            androidSafDisplayName(
                providerName = null,
                lastPathSegment = null,
                stableUri = uri,
            ),
        )
        assertEquals(
            uri,
            androidSafDisplayName(
                providerName = "",
                lastPathSegment = "primary:",
                stableUri = uri,
            ),
        )
    }
}
