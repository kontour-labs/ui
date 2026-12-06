package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.KeyEvent
import io.kontour.ui.motion.BackStyle

/** The predictive back gesture: the page scales and follows the finger, and the one beneath is revealed. */
internal actual val platformBackStyle: BackStyle = BackStyle.Predictive

/** The system's predictive back. */
internal actual val libraryTracksBackSwipe: Boolean = false

internal actual val libraryRelaysSystemBack: Boolean = true

/** Android's own back is the system's; an Escape reaches it only as a key. */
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
