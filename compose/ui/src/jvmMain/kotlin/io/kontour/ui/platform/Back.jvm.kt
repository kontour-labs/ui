package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.awt.LocalAwtWindow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import io.kontour.ui.motion.BackStyle
import java.awt.EventQueue
import java.awt.KeyEventPostProcessor
import java.awt.KeyboardFocusManager
import java.awt.event.InputEvent
import java.awt.event.KeyEvent as AwtKeyEvent
import javax.swing.SwingUtilities

/** No back gesture — ⌘[, Alt+← and a mouse's back button complete at once — so only push and pop show, as the shared axis. */
internal actual val platformBackStyle: BackStyle = BackStyle.Predictive

/** No swipe: the keys and a mouse's back button complete at once. */
internal actual val libraryTracksBackSwipe: Boolean = false

internal actual val libraryRelaysSystemBack: Boolean = false

/** Compose's desktop window turns an Escape nothing took into a back. */
internal actual val platformBackIncludesEscape: Boolean = true

/**
 * The AWT event being dispatched, which is the key itself when Compose's
 * window hands an Escape on as a back. Null off the event thread, as in a
 * test that plays the platform, so that is a back.
 */
internal actual fun platformBackIsEscapeKey(): Boolean =
    (EventQueue.getCurrentEvent() as? AwtKeyEvent)?.keyCode == AwtKeyEvent.VK_ESCAPE

private val IsMac = System.getProperty("os.name").orEmpty().startsWith("Mac")

/** ⌘[ on a Mac, as Finder and Safari go back; Alt+← elsewhere, as Explorer and browsers do. */
internal actual fun isBackShortcut(event: KeyEvent): Boolean = when {
    IsMac -> event.key == Key.LeftBracket && event.isMetaPressed &&
        !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed
    else -> event.key == Key.DirectionLeft && event.isAltPressed &&
        !event.isCtrlPressed && !event.isMetaPressed && !event.isShiftPressed
}

internal actual val mouseBackButtonGoesBack: Boolean = true

/**
 * After Compose has had the key: Compose's window consumes every AWT key event
 * its tree or its own back took, so one still unconsumed was wanted by
 * nothing in it. Only for this window's keys — the post-processor is the
 * whole app's.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun UnfocusedBackShortcut(onBack: () -> Boolean) {
    val window = LocalAwtWindow.current ?: return
    val latest by rememberUpdatedState(onBack)
    DisposableEffect(window) {
        val processor = KeyEventPostProcessor { event ->
            val ours = event.component === window || SwingUtilities.getWindowAncestor(event.component) === window
            if (event.isConsumed || event.id != AwtKeyEvent.KEY_PRESSED || !ours || !isBackShortcut(event)) {
                false
            } else if (latest()) {
                event.consume()
                true
            } else {
                false
            }
        }
        val focus = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        focus.addKeyEventPostProcessor(processor)
        onDispose { focus.removeKeyEventPostProcessor(processor) }
    }
}

private fun isBackShortcut(event: AwtKeyEvent): Boolean {
    val modifiers = event.modifiersEx and
        (InputEvent.META_DOWN_MASK or InputEvent.CTRL_DOWN_MASK or InputEvent.ALT_DOWN_MASK or InputEvent.SHIFT_DOWN_MASK)
    return if (IsMac) {
        event.keyCode == AwtKeyEvent.VK_OPEN_BRACKET && modifiers == InputEvent.META_DOWN_MASK
    } else {
        event.keyCode == AwtKeyEvent.VK_LEFT && modifiers == InputEvent.ALT_DOWN_MASK
    }
}

/** A finger from the leading edge, once Compose reports it as touch. */
internal actual val touchEdgeSwipeGoesBack: Boolean = true

/** Escape never becomes back here except through `RelayPlatformBack`, which sends it to the overlays. */
@Composable
internal actual fun UnhandledEscape(onEscape: () -> Unit) = Unit
