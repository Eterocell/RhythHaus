package com.eterocell.rhythhaus.library.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.KeyEvent

/** Receives only key events left unhandled by the active window's controls. */
public class DesktopWindowKeys {
    internal var handler: ((KeyEvent) -> Boolean)? = null

    /** Returns whether the current shell handled [event]. */
    public fun dispatch(event: KeyEvent): Boolean = handler?.invoke(event) ?: false
}

/** Window-local command sink. Hosts without desktop key dispatch leave it absent. */
public val LocalDesktopWindowKeys = staticCompositionLocalOf<DesktopWindowKeys?> { null }
