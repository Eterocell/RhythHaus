import UIKit

/// Process-wide holder for the Compose host controller installed by
/// `ComposeView`.
///
/// Invariant: every read and write happens on the main queue — the value is a
/// UIKit controller and the only writer is `ComposeView.makeUIViewController`.
/// The target builds with `SWIFT_VERSION = 5.0`, where a `@MainActor`
/// annotation on a global mutable slot would force every provider closure to
/// become main-actor-isolated too; the assertion below documents and checks the
/// same invariant at runtime instead.
enum RhythHausViewControllerRegistry {
    weak static var presenter: UIViewController? {
        willSet { assert(Thread.isMainThread, "presenter must be set on the main thread") }
    }

    /// The topmost controller able to present a modal from the app root, or
    /// `nil` when the root is not yet in a window.
    ///
    /// Callers must present on this rather than the raw root: presenting on a
    /// controller that is already presenting another modal (or is off-window)
    /// silently does nothing on iOS 13+, which would leave a single-flight
    /// operation claimed forever.
    static func resolvedPresenter() -> UIViewController? {
        assert(Thread.isMainThread, "presenter resolution must run on the main thread")
        guard var candidate = presenter,
              candidate.viewIfLoaded?.window != nil
        else { return nil }
        while let presented = candidate.presentedViewController {
            candidate = presented
        }
        return candidate
    }
}
