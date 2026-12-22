package io.kontour.ui.platform

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalView
import io.kontour.ui.motion.BackStyle
import android.view.KeyEvent as AndroidKeyEvent

/** The predictive back gesture: the page scales and follows the finger, and the one beneath is revealed. */
internal actual val platformBackStyle: BackStyle = BackStyle.Predictive

/** The system's predictive back. */
internal actual val libraryTracksBackSwipe: Boolean = false

internal actual val libraryRelaysSystemBack: Boolean = true

/** Android's own back is the system's; an Escape reaches it as a key, which [UnhandledEscape] keeps from becoming back. */
internal actual val platformBackIncludesEscape: Boolean = false

internal actual fun platformBackIsEscapeKey(): Boolean = false

/** The system turns a keyboard's back keys into back itself. */
internal actual fun isBackShortcut(event: KeyEvent): Boolean = false

/** The system turns a mouse's back button into back itself. */
internal actual val mouseBackButtonGoesBack: Boolean = false

/** The system turns the keys into back itself. */
@Composable
internal actual fun UnfocusedBackShortcut(onBack: () -> Boolean) = Unit

/** The system has the back gesture. */
internal actual val touchEdgeSwipeGoesBack: Boolean = false

/**
 * Compose's view hears every key the window left unhandled, focused or not,
 * before Android makes a fallback of it: a listener that says it took the key
 * means no back is made.
 */
@Composable
internal actual fun UnhandledEscape(onEscape: () -> Unit) {
    val view = LocalView.current
    val latest by rememberUpdatedState(onEscape)
    DisposableEffect(view) {
        val listener = View.OnUnhandledKeyEventListener { _, event ->
            if (event.keyCode != AndroidKeyEvent.KEYCODE_ESCAPE || !event.hasNoModifiers()) return@OnUnhandledKeyEventListener false
            // The press dismisses; its repeats and its release are taken too,
            // since Android would make a back of each.
            if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) latest()
            true
        }
        view.addOnUnhandledKeyEventListener(listener)
        onDispose { view.removeOnUnhandledKeyEventListener(listener) }
    }
}
