package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.KeyEvent
import io.kontour.ui.motion.BackStyle
import kotlin.js.ExperimentalWasmJsInterop

/** No back gesture — the browser's button completes at once — so only push and pop show. */
internal actual val platformBackStyle: BackStyle = BackStyle.Predictive

/** No swipe: the browser's button completes at once. */
internal actual val libraryTracksBackSwipe: Boolean = false

internal actual val libraryRelaysSystemBack: Boolean = false

/** Compose's canvas turns an Escape nothing took into a back. */
internal actual val platformBackIncludesEscape: Boolean = true

/**
 * The browser's event being dispatched, when there is one: an Escape key is
 * one, and a `popstate` an app wired to its back is not. With none — Compose
 * handing the key on later than the browser's own dispatch — it can only be
 * Compose's Escape, since nothing else of the web's reaches the dispatcher by
 * itself.
 */
internal actual fun platformBackIsEscapeKey(): Boolean = currentEventIsEscapeOrNone()

@OptIn(ExperimentalWasmJsInterop::class)
private fun currentEventIsEscapeOrNone(): Boolean =
    js("(typeof window === 'undefined' || !window.event) || (window.event.type === 'keydown' && window.event.key === 'Escape')")

/** The browser goes back on these keys itself, through its history. */
internal actual fun isBackShortcut(event: KeyEvent): Boolean = false

/** The browser takes a mouse's back button for its history. */
internal actual val mouseBackButtonGoesBack: Boolean = false

/** The browser takes the keys for its history. */
@Composable
internal actual fun UnfocusedBackShortcut(onBack: () -> Boolean) = Unit

/** A phone's browser and system swipe from the edge themselves. */
internal actual val touchEdgeSwipeGoesBack: Boolean = false

/** Escape never becomes back here except through `RelayPlatformBack`, which sends it to the overlays. */
@Composable
internal actual fun UnhandledEscape(onEscape: () -> Unit) = Unit
