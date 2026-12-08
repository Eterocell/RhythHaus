package com.eterocell.rhythhaus.library

/**
 * ABI-stable integer terminal statuses supplied by the iOS Files import
 * provider and consumed by [iosLibraryImportPickResult].
 *
 * This object lives in the Shared facade (not the library feature) so the
 * generated framework exports it to Swift; the numeric values are part of the
 * Swift/Kotlin ABI and must not change. Swift reports them through
 * `IOSLibraryImportCompletion.complete`.
 */
public object IOSLibraryImportStatus {
    /** Supported audio was imported or already present in managed storage. */
    public const val SUCCESS: Int = 0

    /** The user cancelled the Files picker; no error occurred. */
    public const val CANCELLED: Int = 1

    /** The picker or import provider is unavailable. */
    public const val UNAVAILABLE: Int = 2

    /** Another import operation was already active. */
    public const val OVERLAP: Int = 3

    /** The picker or a copy failed. */
    public const val FAILURE: Int = 4

    /**
     * The selected item is already inside RhythHaus's managed Documents
     * directory.
     */
    public const val ALREADY_MANAGED: Int = 5
}

/**
 * Maps an iOS import completion onto the common folder-picker seam result.
 *
 * Success requires at least one imported or duplicate file so an empty or
 * unsupported-only selection never publishes a source; the failure default
 * distinguishes files that failed to copy from files that were unsupported.
 * Cancellation is a distinct no-error terminal outcome and maps to
 * [PlatformFolderPickResult.Cancelled]: no source and no message to surface.
 * Unavailable, overlap, and failure map to recoverable picker results carrying
 * the provider message or a stable default.
 *
 * @param destinationFolderPath the managed app-local folder the provider copied
 *   into; becomes the returned source handle on success.
 * @param status the terminal [IOSLibraryImportStatus] reported by the provider.
 * @param imported the number of supported files copied.
 * @param duplicates the number of byte-identical files already managed.
 * @param unsupported the number of selected files with unsupported types.
 * @param failed the number of files that could not be copied.
 * @param message an optional provider message for error statuses.
 */
internal fun iosLibraryImportPickResult(
    destinationFolderPath: String,
    status: Int,
    imported: Int,
    duplicates: Int,
    unsupported: Int,
    failed: Int,
    message: String?,
): PlatformFolderPickResult =
    when (status) {
        IOSLibraryImportStatus.SUCCESS ->
            if (imported > 0 || duplicates > 0) {
                PlatformFolderPickResult.Success(
                    iosAppLocalImportSource(destinationFolderPath),
                    importSummary =
                        LibraryImportSummary(
                            imported = imported,
                            duplicates = duplicates,
                            unsupported = unsupported,
                            failed = failed,
                        ),
                )
            } else if (failed > 0) {
                // Nothing was imported or already present because every copy
                // failed; do not claim the selection was unsupported.
                PlatformFolderPickResult.Failure(
                    message ?: "Selected audio files could not be copied",
                )
            } else {
                PlatformFolderPickResult.Failure(
                    message ?: "No supported audio files were imported",
                )
            }

        IOSLibraryImportStatus.CANCELLED -> PlatformFolderPickResult.Cancelled

        IOSLibraryImportStatus.UNAVAILABLE ->
            PlatformFolderPickResult.Unavailable(
                message ?: "iOS import provider is unavailable",
            )

        IOSLibraryImportStatus.OVERLAP ->
            PlatformFolderPickResult.Failure(
                message ?: "Another import is already active",
            )

        IOSLibraryImportStatus.ALREADY_MANAGED ->
            PlatformFolderPickResult.Success(
                iosAppLocalImportSource(destinationFolderPath),
            )

        IOSLibraryImportStatus.FAILURE ->
            PlatformFolderPickResult.Failure(
                message ?: "Could not import audio from Files",
            )

        else ->
            PlatformFolderPickResult.Failure(
                message ?: "Unknown iOS import status: $status",
            )
    }

/**
 * Formats a terminal iOS import summary into the transient import message using
 * the localized resource format supplied by the Shared composition root.
 *
 * @param summary the aggregate counts reported by the import completion.
 */
internal fun iosImportSummaryMessage(
    summary: LibraryImportSummary,
    summaryFormat: String =
        "Imported %1\$d, duplicates %2\$d, unsupported %3\$d, failed %4\$d",
): String =
    summaryFormat
        .replace("%1\$d", summary.imported.toString())
        .replace("%2\$d", summary.duplicates.toString())
        .replace("%3\$d", summary.unsupported.toString())
        .replace("%4\$d", summary.failed.toString())

/**
 * Builds the managed iOS app-local source for a successful import.
 *
 * @param managedFolderPath the managed folder the provider copied into.
 */
private fun iosAppLocalImportSource(managedFolderPath: String): LibrarySource =
    LibrarySource(
        id = "ios-app-local",
        platformKind = LibraryPlatformKind.IosAppLocal,
        displayName = "RhythHaus",
        handle = managedFolderPath,
        createdAtEpochMillis = 0L,
    )
