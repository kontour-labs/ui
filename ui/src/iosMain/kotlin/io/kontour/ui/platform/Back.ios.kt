package io.kontour.ui.platform

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import io.kontour.ui.motion.BackStyle

/** UIKit's interactive pop: the page follows the finger from the leading edge, over the one beneath. */
internal actual val platformBackStyle: BackStyle = BackStyle.Swipe

/** Compose's UIKit edge pan stops for a frame at the release; the library's own carries on. */
internal actual val libraryTracksBackSwipe: Boolean = true

internal actual val libraryRelaysSystemBack: Boolean = false

/** The library's own edge pan is iOS's back; a keyboard's Escape reaches the host only as a key. */
internal actual val platformBackIncludesEscape: Boolean = false

internal actual fun platformBackIsEscapeKey(): Boolean = false

/** ⌘[, as Safari and Files go back on an iPad with a keyboard. */
internal actual fun isBackShortcut(event: KeyEvent): Boolean =
    event.key == Key.LeftBracket && event.isMetaPressed && !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed

internal actual val mouseBackButtonGoesBack: Boolean = false
