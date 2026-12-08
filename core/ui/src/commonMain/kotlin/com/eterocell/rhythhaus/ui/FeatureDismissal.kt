package com.eterocell.rhythhaus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

/**
 * Shared-owned route identity supplied to a feature presentation; value
 * equality uses [value].
 */
public data class FeatureDestination(
    /** Stable destination identifier. */
    public val value: String,
)

/**
 * Stable identity for one visible dismissal presentation; value equality uses
 * [value].
 */
public data class DismissalAppearance(
    /** Stable presentation identifier. */
    public val value: String,
)

/**
 * A foreground feature dismissal target with a route and stable presentation
 * identity.
 */
public sealed interface FeatureDismissal {
    /** Route receiving this target. */
    public val destination: FeatureDestination

    /** Stable representation identity for this target. */
    public val appearance: DismissalAppearance

    /**
     * A modal presentation that the host may dismiss only while this exact
     * appearance is active.
     */
    public data class Modal(
        override val destination: FeatureDestination,
        override val appearance: DismissalAppearance,
    ) : FeatureDismissal

    /**
     * An edit presentation that the host may dismiss only while this exact
     * appearance is active.
     */
    public data class Edit(
        override val destination: FeatureDestination,
        override val appearance: DismissalAppearance,
    ) : FeatureDismissal
}

/**
 * Result of asking the host to dispatch a feature dismissal for the registered
 * target.
 */
public enum class FeatureDismissalDispatch {
    Started,
    Rejected,
}

/**
 * Registers one current feature dismissal with the host and returns its
 * exact-registration disposer.
 */
public interface FeatureDismissalPublisher {
    /** Publishes [dismissal] and dispatches only the registered identity. */
    public fun publish(
        dismissal: FeatureDismissal?,
        dispatch: (FeatureDismissal) -> FeatureDismissalDispatch,
    ): () -> Unit
}

/**
 * Allocates stable dismissal identities for one host-owned destination
 * lifetime.
 */
public class FeatureAppearanceSource
internal constructor(
    private val destination: FeatureDestination,
) {
    private var nextToken = 0L

    /** Allocates the next monotonic dismissal appearance for [identity]. */
    public fun next(identity: String): DismissalAppearance {
        check(nextToken != Long.MAX_VALUE) {
            "Feature dismissal appearance token overflow"
        }
        return DismissalAppearance(
            "$identity-${destination.value}-${nextToken++}")
    }
}

/** Remembers the one appearance source retained for an active [destination]. */
@Composable
public fun rememberFeatureAppearanceSource(
    destination: FeatureDestination,
): FeatureAppearanceSource =
    remember(destination) { FeatureAppearanceSource(destination) }

/** Publishes [dismissal] to [publisher] while this composition is active. */
@Composable
public fun PublishFeatureDismissal(
    destination: FeatureDestination,
    publisher: FeatureDismissalPublisher,
    dismissal: FeatureDismissal?,
    onStarted: (FeatureDismissal) -> Unit,
) {
    DisposableEffect(destination, dismissal?.appearance) {
        var disposed = false
        val dispose =
            publisher.publish(dismissal) { target ->
                if (!disposed && target == dismissal) {
                    onStarted(target)
                    FeatureDismissalDispatch.Started
                } else FeatureDismissalDispatch.Rejected
            }
        onDispose {
            disposed = true
            dispose()
        }
    }
}
