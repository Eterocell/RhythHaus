package com.eterocell.rhythhaus.library

/**
 * Returns the platform's built-in library source, if it has one.
 *
 * The iOS implementation exposes RhythHaus's Files-visible Documents directory
 * as one managed source. Other platforms leave their existing
 * user-selected-source lifecycle unchanged.
 */
internal expect fun defaultPlatformLibrarySource(): LibrarySource?

/**
 * Persists [defaultSource] when its source identity is absent, or rebinds an
 * existing identity whose handle no longer matches the platform location.
 *
 * Returning the inserted source gives the App owner the exact source to scan;
 * returning null keeps the existing source untouched and avoids a redundant
 * first-run scan after process restart.
 */
internal fun registerMissingDefaultLibrarySource(
    repository: LibraryRepository,
    defaultSource: LibrarySource,
): LibrarySource? {
    val existing =
        repository.sources().firstOrNull { it.id == defaultSource.id }
    if (existing != null) {
        // A stale handle (restored database, changed path resolution, older
        // app version) would scan a folder that no longer exists; rebind the
        // identity so the real location becomes readable again.
        if (existing.handle == defaultSource.handle &&
            existing.platformKind == defaultSource.platformKind) {
            return null
        }
        return when (val result = repository.rebindSource(
            existing.id, defaultSource)) {
            is SourceRebindResult.Rebound -> result.source
            else -> null
        }
    }
    repository.upsertSource(defaultSource)
    return defaultSource
}
