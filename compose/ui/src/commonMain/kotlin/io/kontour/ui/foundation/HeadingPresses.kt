package io.kontour.ui.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * What a bar and a header tell the sheet they are in about a press on them, which
 * the press alone doesn't say.
 *
 * A bar takes a press on nothing in it, so to the sheet it looks like a press on a
 * button, which a mouse doesn't drag a sheet by. And a header stuck to the top of
 * a list looks like the list. Raised from Anyways' web, 2026-12-30, for 0.6.3.
 *
 * What is inside hears a press before the sheet does, so it is written down by the
 * time the sheet asks. Each press is known by its time as well as its pointer,
 * since a mouse is the same pointer for every one.
 */
internal class HeadingPresses {
    private var kept: PointerInputChange? = null
    private var heading: PointerInputChange? = null

    fun keep(down: PointerInputChange) {
        kept = down
    }

    fun head(down: PointerInputChange) {
        heading = down
    }

    /** Whether [down] was consumed by a bar, and not by anything it is a click on. */
    fun wasKept(down: PointerInputChange): Boolean = kept.isPress(down)

    /** Whether [down] is on what heads the sheet. */
    fun isOnHeading(down: PointerInputChange): Boolean = heading.isPress(down)

    private fun PointerInputChange?.isPress(down: PointerInputChange): Boolean =
        this != null && id == down.id && uptimeMillis == down.uptimeMillis
}

/** Of the sheet this is in, or null where it is in none. */
internal val LocalHeadingPresses = staticCompositionLocalOf<HeadingPresses?> { null }

/** Marks what heads a sheet: a drag that begins on it is the sheet's, even stuck to the top of a list. */
@Composable
internal fun Modifier.headsSheet(): Modifier {
    val presses = LocalHeadingPresses.current ?: return this
    return pointerInput(presses) {
        awaitPointerEventScope {
            while (true) {
                for (change in awaitPointerEvent().changes) {
                    if (change.changedToDownIgnoreConsumed()) presses.head(change)
                }
            }
        }
    }
}
