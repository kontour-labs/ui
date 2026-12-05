package io.kontour.ui.platform

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import io.kontour.ui.motion.BackStyle
import java.awt.EventQueue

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
    (EventQueue.getCurrentEvent() as? java.awt.event.KeyEvent)?.keyCode == java.awt.event.KeyEvent.VK_ESCAPE

private val IsMac = System.getProperty("os.name").orEmpty().startsWith("Mac")

/** ⌘[ on a Mac, as Finder and Safari go back; Alt+← elsewhere, as Explorer and browsers do. */
internal actual fun isBackShortcut(event: KeyEvent): Boolean = when {
    IsMac -> event.key == Key.LeftBracket && event.isMetaPressed &&
        !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed
    else -> event.key == Key.DirectionLeft && event.isAltPressed &&
        !event.isCtrlPressed && !event.isMetaPressed && !event.isShiftPressed
}

internal actual val mouseBackButtonGoesBack: Boolean = true
