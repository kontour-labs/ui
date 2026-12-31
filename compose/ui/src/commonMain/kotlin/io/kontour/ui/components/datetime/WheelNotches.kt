package io.kontour.ui.components.datetime

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Which row a drum comes to rest on when it was a mouse's wheel that turned it.
 *
 * A finger lets go of a drum on the row it wants, so the nearest is the one. A wheel
 * can't be let go of: it turns by notches, and on a Mac or Linux a notch is a quarter of
 * a row or less. Turned one at a time each went back to where it began, and the drum
 * could not be turned at all. So a turn of the wheel that stops short of a row goes on to
 * the next, the way it was turned. Found 2026-12-31 for 0.6.5, from a test that failed
 * when the machine was slow enough to part its notches.
 */
internal class WheelNotches {
    private var from: Int? = null
    private var turned = 0f

    /** The row it is on its way to for a notch, which the next notch counts from. */
    private var aim: Int? = null

    /** A turn of the wheel by [delta], forwards if more than 0. [row] is the nearest, and [moving] whether the drum is turning already. */
    fun turned(delta: Float, row: Int, moving: Boolean) {
        if (!moving) forget()
        if (from == null) {
            from = aim ?: row
            turned = 0f
        }
        turned += delta
    }

    /** Where to rest, for a drum that would stop at [row]: that, or a row on from where the wheel found it. */
    fun rest(row: Int): Int {
        val start = from ?: return row
        val to = if (turned > 0f) maxOf(row, start + 1) else if (turned < 0f) minOf(row, start - 1) else row
        from = null
        aim = to
        return to
    }

    /** Something else has the drum. */
    fun forget() {
        from = null
        aim = null
    }
}

/** Tells [notches] of each turn of a wheel over this, before what it turns has it. */
internal fun Modifier.hearsNotches(notches: WheelNotches, row: () -> Int, moving: () -> Boolean): Modifier = pointerInput(notches) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: continue
            val delta = when (event.type) {
                PointerEventType.Scroll -> change.scrollDelta
                PointerEventType.PanMove -> change.panOffset
                PointerEventType.Press -> {
                    notches.forget()
                    continue
                }
                else -> continue
            }
            if (change.isConsumed || delta.y == 0f || abs(delta.y) < abs(delta.x)) continue
            if (event.keyboardModifiers.run { isCtrlPressed || isMetaPressed || isShiftPressed }) continue
            notches.turned(delta.y, row(), moving())
        }
    }
}
