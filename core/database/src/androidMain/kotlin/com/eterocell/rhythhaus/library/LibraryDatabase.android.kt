package com.eterocell.rhythhaus.library

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Sets the Android application context used by the default database factory.
 */
public fun setLibraryDatabaseAndroidContext(context: Context) {
    LibraryDatabaseContext.applicationContext = context
}

/** Android SQLDelight database backed by the supplied application context. */
public actual class LibraryDatabase(context: Context) {
    private val context: Context = context.applicationContext

    private val androidDriver: AndroidSqliteDriver by lazy {
        AndroidSqliteDriver(
            schema = RhythHausDatabase.Schema,
            context = context,
            name = LIBRARY_DATABASE_FILE_NAME,
            callback = libraryDatabaseCallback(),
        )
    }

    /** Android SQLite driver for this library database. */
    public actual val driver: SqlDriver
        get() = androidDriver

    /** Generated query facade backed by the Android SQLite driver. */
    public actual val database: RhythHausDatabase by lazy {
        RhythHausDatabase(driver)
    }
}

/** Creates the Android database using the initialized application context. */
public actual fun createLibraryDatabase(): LibraryDatabase =
    LibraryDatabase(LibraryDatabaseContext.applicationContext)

internal fun libraryDatabaseCallback() =
    object : AndroidSqliteDriver.Callback(RhythHausDatabase.Schema) {
        override fun onOpen(db: SupportSQLiteDatabase) {
            db.setForeignKeyConstraintsEnabled(true)
        }
    }

// Library extraction
