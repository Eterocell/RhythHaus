package com.eterocell.rhythhaus.di

import android.app.Application
import android.content.Context
import com.eterocell.rhythhaus.library.setLibraryDatabaseAndroidContext
import java.io.File
import java.nio.file.Files

internal actual fun prepareDiTestPlatform() {
    setLibraryDatabaseAndroidContext(diApplication)
}

private val diApplication: Application by lazy {
    val files = Files.createTempDirectory("rhythhaus-di").toFile()
    files.deleteOnExit()
    object : Application() {
        override fun getApplicationContext(): Context = this

        override fun getFilesDir(): File = files
    }
}
