package com.eterocell.rhythhaus.platform

import android.content.Context

/**
 * Retains the process-wide Android application context for platform services.
 */
public object PlatformAndroidContext {
    @Volatile private lateinit var storedApplicationContext: Context

    /** Application context initialized at process startup. */
    public var applicationContext: Context
        get() = storedApplicationContext
        set(value) {
            storedApplicationContext = value.applicationContext
        }

    /** Returns true once [applicationContext] has been initialized. */
    public fun isInitialized(): Boolean =
        ::storedApplicationContext.isInitialized
}
