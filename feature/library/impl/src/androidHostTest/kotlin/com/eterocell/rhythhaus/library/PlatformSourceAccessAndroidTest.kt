package com.eterocell.rhythhaus.library

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import android.content.ContextWrapper
import com.eterocell.rhythhaus.library.impl.AndroidSafSourceAccess
import com.eterocell.rhythhaus.library.impl.createPlatformSourceAccess
import com.eterocell.rhythhaus.library.impl.safTreeAccessStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs
import kotlin.test.assertSame

class PlatformSourceAccessAndroidTest {
    @Test
    fun aReadableTreeWithoutAPersistedGrantStillNeedsRecovery() {
        assertEquals(
            LibrarySourceAccessStatus.LostAccess,
            safTreeAccessStatus(hasPersistedReadPermission = false) { true },
        )
    }

    @Test
    fun aPersistedGrantDoesNotKeepAnUnreadableTreeAvailable() {
        assertEquals(
            LibrarySourceAccessStatus.LostAccess,
            safTreeAccessStatus(hasPersistedReadPermission = true) { false },
        )
        assertEquals(
            LibrarySourceAccessStatus.Available,
            safTreeAccessStatus(hasPersistedReadPermission = true) { true },
        )
    }

    @Test
    fun factoryWiresTheApplicationContextIntoTheSafAccess() {
        val application = Application()
        LibraryDatabaseContext.applicationContext =
            ApplicationContextWrapper(application)

        val access = createPlatformSourceAccess()

        assertIs<AndroidSafSourceAccess>(access)
        val contextField =
            AndroidSafSourceAccess::class.java.getDeclaredField("context")
        contextField.isAccessible = true
        assertSame(application, contextField.get(access))
    }

    @Test
    fun nonSafSourcesReportLostAccessAndGuardScanAndRelease() {
        val application = Application()
        val context = ResolverCountingContext(application)
        val access = AndroidSafSourceAccess(context)
        val foreign =
            LibrarySource(
                id = "jvm",
                platformKind = LibraryPlatformKind.JvmFolder,
                displayName = "Music",
                handle = "/tmp/music",
                createdAtEpochMillis = 1,
            )

        assertEquals(
            LibrarySourceAccessStatus.LostAccess,
            access.accessStatus(foreign),
        )
        assertFails { access.scan(foreign).toList() }
        access.releaseAccess(foreign)
        assertEquals(0, context.resolverAccesses)
    }
}

private class ResolverCountingContext(base: Context) : ContextWrapper(base) {
    var resolverAccesses = 0
        private set

    override fun getContentResolver(): ContentResolver {
        resolverAccesses++
        return super.getContentResolver()
    }
}

private class ApplicationContextWrapper(
    private val application: Context,
) : ContextWrapper(application) {
    override fun getApplicationContext(): Context = application
}
