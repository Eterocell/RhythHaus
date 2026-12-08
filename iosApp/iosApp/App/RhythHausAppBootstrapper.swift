import Foundation
import Shared
import UIKit

/// One-time native iOS setup that must happen before the Compose/KMP UI starts.
@MainActor
enum RhythHausAppBootstrapper {
    static func configure(
        audioPlayerProvider: IOSAudioPlayerProvider,
        systemMediaPublisher: RhythHausSystemMediaPublisher,
        playlistBackupDocumentProvider: IOSPlaylistBackupDocumentProvider,
        libraryImportProvider: IOSLibraryImportProvider
    ) {
        ensureDocumentsContainerIsVisibleInFiles()
        configureRemoteControlEvents()
        registerKotlinBridges(
            audioPlayerProvider: audioPlayerProvider,
            systemMediaPublisher: systemMediaPublisher,
            playlistBackupDocumentProvider: playlistBackupDocumentProvider,
            libraryImportProvider: libraryImportProvider
        )
    }

    private static func ensureDocumentsContainerIsVisibleInFiles() {
        let urls = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)
        guard let documentsUrl = urls.first else { return }
        try? FileManager.default.createDirectory(at: documentsUrl, withIntermediateDirectories: true)

        // Write a visible file so iOS Files app recognizes the documents container.
        let marker = documentsUrl.appendingPathComponent("Put Music Files Here.txt")
        let content =
            LibraryImportMarkerPolicy.currentContent(
                localeIdentifier: Locale.current.identifier)
        if let existing = try? String(contentsOf: marker, encoding: .utf8) {
            if LibraryImportMarkerPolicy.shouldReplace(content: existing) {
                writeMarker(content, to: marker)
            }
        } else if !FileManager.default.fileExists(atPath: marker.path) {
            writeMarker(content, to: marker)
        }
    }

    /// The marker is what makes the Documents container visible in Files.app,
    /// so a failure is logged rather than silently discarded.
    private static func writeMarker(_ content: String, to marker: URL) {
        do {
            try content.write(to: marker, atomically: true, encoding: .utf8)
        } catch {
            NSLog("RhythHaus: could not write import marker at \(marker.path): \(error)")
        }
    }

    private static func configureRemoteControlEvents() {
        // Tell iOS this app wants to be a Now Playing app.
        UIApplication.shared.beginReceivingRemoteControlEvents()
    }

    private static func registerKotlinBridges(
        audioPlayerProvider: IOSAudioPlayerProvider,
        systemMediaPublisher: RhythHausSystemMediaPublisher,
        playlistBackupDocumentProvider: IOSPlaylistBackupDocumentProvider,
        libraryImportProvider: IOSLibraryImportProvider
    ) {
        // Register all Swift-native bridges in one explicit bootstrap call
        // before starting the shared Koin process.
        let bridges = IOSPlatformBridges(
            audioPlayerProvider: audioPlayerProvider,
            playlistBackupDocumentProvider: playlistBackupDocumentProvider,
            libraryImportProvider: libraryImportProvider
        )
        IOSPlatformBridgesKt.startSharedIOSApp(bridges: bridges)
        systemMediaPublisher.start()
    }
}
