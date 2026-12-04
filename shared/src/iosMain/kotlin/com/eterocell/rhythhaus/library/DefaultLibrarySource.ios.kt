package com.eterocell.rhythhaus.library

/** Creates and exposes RhythHaus's Files-visible Documents directory. */
internal actual fun defaultPlatformLibrarySource(): LibrarySource? =
    runCatching {
        val folder = ensureAppLocalMusicFolder()
        LibrarySource(
            id = "ios-app-local",
            platformKind = LibraryPlatformKind.IosAppLocal,
            displayName = "RhythHaus",
            handle = folder,
            createdAtEpochMillis = currentTimeMillis(),
        )
    }
    .getOrNull()
