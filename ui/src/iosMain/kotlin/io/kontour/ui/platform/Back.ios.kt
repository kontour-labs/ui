package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.uikit.LocalUIView
import io.kontour.ui.motion.BackStyle
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.Foundation.NSNumber
import platform.Foundation.NSSet
import platform.Foundation.allObjects
import platform.UIKit.UIGestureRecognizer
import platform.UIKit.UIKey
import platform.UIKit.UIKeyModifierAlternate
import platform.UIKit.UIKeyModifierCommand
import platform.UIKit.UIKeyModifierControl
import platform.UIKit.UIKeyModifierShift
import platform.UIKit.UIPress
import platform.UIKit.UIPressesEvent

/** UIKit's interactive pop: the page follows the finger from the leading edge, over the one beneath. */
internal actual val platformBackStyle: BackStyle = BackStyle.Swipe

/** Compose's UIKit edge pan stops for a frame at the release; the library's own carries on. */
internal actual val libraryTracksBackSwipe: Boolean = true

internal actual val libraryRelaysSystemBack: Boolean = false

/** The library's own edge pan is iOS's back; a keyboard's Escape reaches the host only as a key. */
internal actual val platformBackIncludesEscape: Boolean = false

internal actual fun platformBackIsEscapeKey(): Boolean = false

/**
 * ⌘[, as Safari and Files go back on an iPad with a keyboard — unless the
 * press recogniser took this press already (see [UnfocusedBackShortcut]),
 * which sees it before Compose does.
 */
internal actual fun isBackShortcut(event: KeyEvent): Boolean =
    event.key == Key.LeftBracket && event.isMetaPressed && !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
        !BackShortcutPress.taken

internal actual val mouseBackButtonGoesBack: Boolean = false

/**
 * ⌘[ by a press recogniser on Compose's view, which UIKit hands a key to
 * before the view, whether or not anything in Compose has focus.
 *
 * Without it ⌘[ went back only while something had focus: a key reaches the
 * tree through what is focused, and a tap on a row or a button takes no focus.
 * The desktop had the same gap, found by hand 2026-12-06. The recogniser takes
 * no touches, and it marks the press it went back on, so the host's own key
 * handler, which sees the same press next when something is focused, does not
 * go back a second time. **Untried on a device** when it was written.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun UnfocusedBackShortcut(onBack: () -> Boolean) {
    val view = LocalUIView.current
    val latest by rememberUpdatedState(onBack)
    DisposableEffect(view) {
        val recogniser = BackShortcutRecogniser { latest() }
        view.addGestureRecognizer(recogniser)
        onDispose {
            view.removeGestureRecognizer(recogniser)
            BackShortcutPress.taken = false
        }
    }
}

/** Whether the ⌘[ being pressed now was taken by the recogniser. */
private object BackShortcutPress {
    var taken = false
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class BackShortcutRecogniser(private val onBack: () -> Boolean) : UIGestureRecognizer(target = null, action = null) {
    init {
        allowedTouchTypes = emptyList<NSNumber>()
        cancelsTouchesInView = false
        delaysTouchesBegan = false
        delaysTouchesEnded = false
    }

    // UIKit's `pressesBegan:withEvent:` and the rest are declared in
    // UIGestureRecognizerSubclass.h, a category, which Kotlin/Native gives as
    // extensions that cannot be overridden. A method exported under the same
    // selector stands in for the override. No super call: an extension on
    // `this` would dispatch straight back here, and a recogniser that never
    // recognises has nothing for UIKit's to track.

    @ObjCAction
    fun pressesBegan(presses: NSSet, withEvent: UIPressesEvent?) {
        val key = presses.allObjects.firstNotNullOfOrNull { (it as? UIPress)?.key }
        if (key != null && key.isBackShortcut() && onBack()) BackShortcutPress.taken = true
    }

    @ObjCAction
    fun pressesEnded(presses: NSSet, withEvent: UIPressesEvent?) {
        BackShortcutPress.taken = false
    }

    @ObjCAction
    fun pressesCancelled(presses: NSSet, withEvent: UIPressesEvent?) {
        BackShortcutPress.taken = false
    }

    private fun UIKey.isBackShortcut(): Boolean {
        val held = modifierFlags and (UIKeyModifierCommand or UIKeyModifierShift or UIKeyModifierAlternate or UIKeyModifierControl)
        return charactersIgnoringModifiers == "[" && held == UIKeyModifierCommand
    }
}

/** The host tracks the edge swipe already. */
internal actual val touchEdgeSwipeGoesBack: Boolean = false

/** UIKit never makes an Escape a back. */
@Composable
internal actual fun UnhandledEscape(onEscape: () -> Unit) = Unit
