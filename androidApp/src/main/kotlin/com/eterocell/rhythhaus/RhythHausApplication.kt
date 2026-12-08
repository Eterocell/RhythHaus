package com.eterocell.rhythhaus

import android.app.Application
import com.eterocell.rhythhaus.di.startRhythHausKoin
import com.eterocell.rhythhaus.library.LibraryDatabaseContext
import com.eterocell.rhythhaus.platform.PlatformAndroidContext

class RhythHausApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        PlatformAndroidContext.applicationContext = this
        LibraryDatabaseContext.applicationContext = this
        setRhythHausAndroidContext(this)
        startRhythHausKoin()
    }
}
