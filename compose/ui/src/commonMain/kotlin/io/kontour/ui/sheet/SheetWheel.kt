package io.kontour.ui.sheet

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import io.kontour.ui.input.isWheelOrPan
import io.kontour.ui.platform.platformPreciseScrollDp
import io.kontour.ui.platform.platformScrollDeltaInPixels
import kotlin.math.abs
import kotlin.math.round
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A wheel or a trackpad over a sheet moves the sheet first, a detent at a time,
 * and what is in it once the sheet is as far up as it goes. Up, from the top of
 * what is in it, lowers the sheet, never past its lowest detent that shows.
 *
 * **This has been the other way round.** Reported from a desktop, 2026-10-21:
 * *"if you have scrollable content in a sheet and the sheet is half-height …
 * scrolling on desktop will make the sheet full height. i don't want that, i
 * want it to just scroll"*. So from 0.5.0 a wheel scrolled the content at every
 * detent, and opened the sheet only at the content's end. Changed 2026-12-23 for
 * 0.6.0, asked for by the same owner after living with it: *"if there's
 * scrolling content within a sheet, it'll scroll that instead of expanding or
 * collapsing the sheet"*. What was wrong in October was less the rule than how
 * it was kept: every notch went to the sheet as a finger's drag would, which
 * left it between detents with nothing to settle it. Now a scroll moves it a
 * whole detent, once for each gesture: [SheetTurns] has what a gesture is. A
 * sheet with `scrollExpands` off is as it was on the way up: see [SheetWheel.turnedInPlace].
 *
 * ### Who has the scroll
 *
 * The sheet sees a scroll before its content does, and can't tell what is under
 * the pointer: a list, a map that zooms by the wheel, or nothing. So the first
 * of a gesture goes to the content, and what comes back says whose it is:
 *
 * - **Nothing took it.** Up, the content is at its top, and down, it is at its
 *   end or doesn't scroll. The sheet's.
 * - **Something took it, turned down, and a scroll of it reaches the sheet's
 *   nested-scroll connection** ([SheetWheel.offered]): a list, which gives way
 *   to the sheet. The connection takes that scroll whole, and the rest of the
 *   gesture is kept from the content.
 * - **Something took it, turned up:** a list with some way to go to its top. The
 *   content's, for the rest of the gesture, so that what is left of a flick to
 *   the top of a list doesn't lower the sheet.
 * - **Something took it and scrolled nothing:** a map. Its own.
 *
 * A [WheelPicker][io.kontour.ui.components.datetime.WheelPicker] and a text
 * field scroll as a list does and are not what the sheet holds but something in
 * it, so they say so: [ownsSheetWheel].
 *
 * **Content that fills the sheet and has never been scrolled opens it only if
 * it can scroll.** A list as tall as the sheet goes runs on below the screen at
 * `Half` however few rows it holds, and a turn of the wheel over three of them
 * opened the sheet onto nothing. Asked 2026-12-12 for 0.5.11, of the Anyways web
 * app: *"scrolling down in sheets (with a mouse) causes them to expand. is that
 * intentional?"* The sheet can't see where the rows in such content end: Compose
 * keeps the way through a layout's children to itself, and a list too short to
 * scroll tells the sheet nothing. What that gives up: a list that fits without
 * scrolling but whose last rows are under the screen at `Half` is opened by a
 * drag, not the wheel. Content shorter than the sheet's full height, a form, is
 * as tall as what it holds, and opens it whenever it is cut off.
 *
 * A trackpad on Android, and on an iPad since Compose 1.13, pans rather than
 * scrolls — `PanStart`, `PanMove`, `PanEnd`, with no press — and is heard here
 * as a scroll is. (A Mac's trackpad on the desktop scrolls.)
 *
 * Not a drag, so no haptic ticks and nothing [SheetState.draggedByHand] says;
 * a move the hand asked for by turning a wheel is an `animateTo`, as a tap on a
 * button that opens the sheet is.
 */
internal fun Modifier.sheetWheel(state: SheetState): Modifier = pointerInput(state) {
    coroutineScope {
        val wheel = state.wheel
        wheel.scope = this
        try {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (!event.isWheelOrPan) continue
                    state.finger.wheel()
                    with(wheel) { if (state.scrollExpands || !event.goesDownTheContent) turned(event) else turnedInPlace(event) }
                }
            }
        } finally {
            wheel.detached()
        }
    }
}

/**
 * Says that what this is on has a use of its own for a wheel, so that the sheet
 * it is in, if it is in one, leaves it what it takes.
 *
 * Told as the event comes down, after the sheet has seen it and before the sheet
 * is asked for the scroll it makes.
 */
@Composable
internal fun Modifier.ownsSheetWheel(): Modifier {
    val sheet = LocalSheetState.current ?: return this
    return pointerInput(sheet) {
        awaitPointerEventScope {
            while (true) if (awaitPointerEvent(PointerEventPass.Initial).isWheelOrPan) sheet.wheel.owned = true
        }
    }
}

/** Whether this scrolls what is in the sheet towards its end. */
private val PointerEvent.goesDownTheContent: Boolean
    get() = changes.firstOrNull()?.let { if (type == PointerEventType.Scroll) it.scrollDelta.y else if (type == PointerEventType.PanMove) it.panOffset.y else 0f }?.let { it > 0f } == true

/** What a wheel is doing to [state]'s sheet: see [sheetWheel]. */
internal class SheetWheel(private val state: SheetState) {
    private val turns = SheetTurns()
    internal var scope: CoroutineScope? = null

    /** Set on the way down by something under the pointer with a use of its own for the wheel. */
    internal var owned = false

    /** Something in the sheet has the first of this gesture, and a scroll from it will say that it is a list. */
    private var asked = false

    /** Whether a trackpad's fractions have been heard in this gesture, so a whole number is no notch. */
    private var precise = false
    private var last = 0L
    private var wentUp = false

    /**
     * Whether the scroll now arriving from the content is one the sheet took.
     * The first of a gesture has set the content scrolling before the sheet has
     * it, and a list plays a notch over several frames.
     */
    var holds: Boolean = false
        private set
    private var letGo: Job? = null

    suspend fun AwaitPointerEventScope.turned(event: PointerEvent) {
        owned = false
        val change = event.changes.firstOrNull() ?: return
        if (event.type == PointerEventType.PanStart || event.type == PointerEventType.PanEnd) {
            turns.end()
            return
        }
        val delta = if (event.type == PointerEventType.Scroll) change.scrollDelta else change.panOffset
        // Across, a carousel's, whether or not it wants it; and a zoom.
        if (delta.y == 0f || abs(delta.y) < abs(delta.x) || change.isConsumed) return
        if (event.keyboardModifiers.run { isCtrlPressed || isMetaPressed || isShiftPressed }) return
        // With one detent there is nothing for a wheel to do with it.
        if (!state.restsAtSeveral) return
        val at = change.uptimeMillis
        val up = delta.y > 0f
        heard(at, up)
        val to = if (up) state.detentAbove().takeIf { state.cutOff() } else state.detentBelow()
        when (turns.turn(at, dp(event, delta), busy = state.isMoving || state.finger.pressed, canStep = to != null, landing = up && state.landsAtItsTop())) {
            SheetTurn.Content -> holds = false
            SheetTurn.Hold -> hold(event)
            SheetTurn.Step -> {
                hold(event)
                step(up)
            }
            SheetTurn.Ask -> {
                val takenBefore = asked
                holds = false
                // From here: a trackpad's scroll reaches the connection while
                // the list is still being handed the event.
                asked = up
                // The same event, once everything inside the sheet has had it.
                val after = awaitPointerEvent(PointerEventPass.Main)
                when {
                    // A list's, and so the sheet's already: see [offered].
                    holds -> after.changes.forEach { it.consume() }
                    after.changes.any { it.isConsumed } -> if (!up || owned) leave()
                    // Up, nothing in the sheet took it: the content is at its
                    // top, whatever was counted on the way there.
                    !up -> {
                        state.contentScrolled = 0f
                        mine(after, up = false)
                    }
                    // Had by something that is at the end of what it does with it.
                    takenBefore -> leave()
                    // Content filling the sheet, never scrolled: its box is not
                    // where its rows end. See [sheetWheel].
                    state.fillsTheSheet && state.contentScrolled < 0.5f -> leave()
                    else -> mine(after, up = true)
                }
            }
        }
    }

    /**
     * With `scrollExpands` off, down the content: a wheel scrolls what is in the
     * sheet where it is, and only at the end of that opens the sheet a detent,
     * while what it holds runs on below the screen. What every sheet did until
     * 0.6.0.
     *
     * Up is [turned]'s, where the content has always gone first, and the next
     * gesture at its top lowers the sheet. That did nothing here until 0.6.3, so a
     * mouse could open such a sheet and not lower it again but by its handle.
     *
     * A sheet's content is as tall as the window at every detent and the sheet
     * slides it down, so at `Half` the last of a list is under the screen's edge,
     * unless it was given its padding, and nothing else would ever show it.
     */
    suspend fun AwaitPointerEventScope.turnedInPlace(event: PointerEvent) {
        val change = event.changes.firstOrNull() ?: return
        val delta = if (event.type == PointerEventType.Scroll) change.scrollDelta else change.panOffset
        // Down the screen, and mostly so: a carousel's sideways scroll
        // is the carousel's, consumed or not.
        if (abs(delta.y) < abs(delta.x) || change.isConsumed) return
        heard(change.uptimeMillis, up = true)
        val canStep = state.detentAbove() != null && state.cutOff()
        val turn = turns.turn(change.uptimeMillis, dp(event, delta), busy = state.isMoving, canStep = canStep, landing = state.landsAtItsTop())
        // The same event, once everything inside the sheet has had it.
        val after = awaitPointerEvent(PointerEventPass.Main)
        if (after.changes.any { it.isConsumed } || !state.cutOff()) return
        // Content filling the sheet, never scrolled: its box is not
        // where its rows end. See [sheetWheel].
        if (state.fillsTheSheet && state.contentScrolled < 0.5f) return
        if (turn == SheetTurn.Content) return
        after.changes.forEach { it.consume() }
        if (turn == SheetTurn.Step || turn == SheetTurn.Ask && turns.claim()) step(up = true)
    }

    private fun heard(at: Long, up: Boolean) {
        val another = at - last > QuietMillis
        if (another) precise = false
        if (another || up != wentUp) asked = false
        last = at
        wentUp = up
    }

    private fun leave() {
        asked = false
        turns.leave()
    }

    /**
     * A scroll of the content's, [dy] pixels, before it has it: how much of it
     * the sheet takes, which is all or nothing.
     */
    fun offered(dy: Float): Float {
        if (asked && !owned && dy < 0f) {
            // A list, so the gesture is the sheet's after all.
            asked = false
            holding()
            if (turns.claim()) step(up = true)
        }
        return if (holds) dy else 0f
    }

    fun detached() {
        scope = null
        asked = false
        holds = false
    }

    private fun mine(event: PointerEvent, up: Boolean) {
        hold(event)
        if (turns.claim()) step(up)
    }

    private fun hold(event: PointerEvent) {
        event.changes.forEach { it.consume() }
        asked = false
        holding()
    }

    /**
     * For as long as it keeps coming, and a little more for what a list has
     * left to play of a notch. Not for good: a scroll that no wheel made, as
     * when the keyboard's focus goes to a row out of sight, comes the same way.
     */
    private fun holding() {
        holds = true
        letGo?.cancel()
        letGo = scope?.launch {
            delay(HoldMillis)
            holds = false
        }
    }

    private fun step(up: Boolean) {
        val to = (if (up) state.detentAbove() else state.detentBelow()) ?: return
        scope?.launch { state.animateTo(to) }
    }

    /**
     * How far a turn is, in dp: a trackpad's pan in pixels, a browser's scroll
     * in its own, a Mac's trackpad in fractions of a notch, and otherwise a
     * wheel's notches.
     */
    private fun AwaitPointerEventScope.dp(event: PointerEvent, delta: Offset): Float = when {
        event.type != PointerEventType.Scroll -> delta.y.toDp().value
        platformScrollDeltaInPixels -> delta.y
        else -> {
            if (platformPreciseScrollDp > 0f && delta.y != round(delta.y)) precise = true
            delta.y * if (precise) platformPreciseScrollDp else NotchDp
        }
    }

    private companion object {
        /** About what a notch scrolls a list. */
        const val NotchDp = 64f

        /** This long without a scroll, and the next is a new gesture, as [SheetTurns] has it. */
        const val QuietMillis = 150L
        const val HoldMillis = 400L
    }
}
