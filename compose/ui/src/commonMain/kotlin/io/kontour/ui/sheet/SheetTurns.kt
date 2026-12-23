package io.kontour.ui.sheet

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/** Whose a turn of the wheel is, as [SheetTurns] has it. */
internal enum class SheetTurn {
    /** What is in the sheet scrolls. */
    Content,

    /** Nobody can say yet but whoever knows what is under the pointer: answer with [SheetTurns.claim] or [SheetTurns.leave]. */
    Ask,

    /** The sheet's, which stays where it is, and nothing scrolls. */
    Hold,

    /** The sheet goes on to its next detent. */
    Step,
}

/**
 * Tells the turns of a wheel, or of two fingers on a trackpad, that move a sheet
 * from the ones that scroll what is in it.
 *
 * A Mac's trackpad says nothing of the fingers leaving it: it goes on sending
 * scrolls, each a little smaller, for a second or more. One flick would open a
 * sheet, and open it again, and then scroll its list. So a gesture that has
 * moved the sheet goes on being the sheet's until it is quiet, or until it is
 * clearly being made still: it has stopped shrinking, or its turns are as far
 * apart as a wheel's notches.
 *
 * It keeps no time of its own, so a test can give it any. The Svelte library's
 * is `WheelTurns`, and `design/fixtures/sheet-wheel.json` is run by both.
 */
internal class SheetTurns {
    private enum class Stage { Asking, Resting, Content }

    /** One turn: how far, and the time it covers. */
    private class Turned(val from: Long, val at: Long, val size: Float)

    private var stage = Stage.Asking

    /** Whether the sheet has had this gesture from what is in it. */
    private var claimed = false
    private var way = 0f
    private var last = Never
    private var gap = Long.MAX_VALUE
    private var travel = 0f
    private var steppedAt = Never
    private val run = ArrayDeque<Turned>()

    /**
     * A turn at [at] milliseconds, by [by] dp, down the content being positive.
     * [busy] is whether the sheet is on its way somewhere, and [canStep] whether
     * it has anywhere to go that way.
     */
    fun turn(at: Long, by: Float, busy: Boolean, canStep: Boolean): SheetTurn {
        val way = sign(by)
        val size = abs(by)
        val gapBefore = gap
        gap = at - last
        if (gap > Quiet || way != this.way) {
            // A wheel turned slowly is a gesture a notch, and it still adds up.
            if (stage != Stage.Asking || way != this.way || gap > SlowestNotch) travel = 0f
            stage = Stage.Asking
            claimed = false
            run.clear()
        }
        while (run.isNotEmpty() && run.first().at <= at - 4 * Stretch) run.removeFirst()
        run.addLast(Turned(if (gap > Quiet) at - 1 else last, at, size))
        this.way = way
        last = at

        if (stage == Stage.Content) return SheetTurn.Content
        if (busy) {
            stage = Stage.Resting
            return SheetTurn.Hold
        }
        if (stage == Stage.Resting) {
            if (!stillPushed(at, size, min(gap, gapBefore))) return SheetTurn.Hold
            stage = Stage.Asking
            travel = 0f
        }
        if (!canStep) {
            stage = Stage.Content
            return SheetTurn.Content
        }
        travel += if (travel > 0f && gap >= NotchGap && size >= Few) Enough else size
        if (!claimed) return SheetTurn.Ask
        return if (stepIfEnough()) SheetTurn.Step else SheetTurn.Hold
    }

    /** The sheet's, after [SheetTurn.Ask]. Answers whether it goes on to its next detent now. */
    fun claim(): Boolean {
        claimed = true
        return stepIfEnough()
    }

    /** What is in the sheet has it, after [SheetTurn.Ask], until the gesture is over. */
    fun leave() {
        stage = Stage.Content
    }

    /** The gesture is over, for a trackpad that says so: whatever comes next is another. */
    fun end() {
        last = Never
        if (stage == Stage.Asking) travel = 0f
    }

    private fun stepIfEnough(): Boolean {
        if (stage != Stage.Asking || travel < Enough) return false
        stage = Stage.Resting
        travel = 0f
        steppedAt = last
        return true
    }

    private fun stillPushed(at: Long, size: Float, gap: Long): Boolean {
        if (at - steppedAt < Settling || size < Few) return false
        // A slow frame hears a tail this far apart too, but every one of it is less than the third before it.
        if (gap >= NotchGap) return size >= (run.getOrNull(run.size - 4)?.size ?: 0f) * Shrunk
        if (run.first().at > at - 2 * Stretch) return false
        return over(at - Stretch, at) >= over(at - 2 * Stretch, at - Stretch) * Shrunk
    }

    /**
     * How far it was turned between two times. Each turn is spread over the time
     * since the one before, since an app that loses a few frames hears them all
     * as one.
     */
    private fun over(from: Long, to: Long): Float {
        var sum = 0f
        for (each in run) {
            val within = max(0L, min(to, each.at) - max(from, each.from))
            sum += each.size * within / max(1L, each.at - each.from)
        }
        return sum
    }

    private companion object {
        /** Long enough ago for anything, and far enough from the ends to subtract. */
        const val Never = -1_000_000_000L

        /** This long without a turn, in milliseconds, and the next is a new gesture. */
        const val Quiet = 150L

        /** Further apart than this, turns are the notches of a wheel. A trackpad's are a frame apart. */
        const val NotchGap = 40L

        /** A notch slower than this after the last has nothing to do with it. */
        const val SlowestNotch = 1000L

        /** How far it is turned, in dp, before the sheet moves. A small notch is less, and two of those will do. */
        const val Enough = 30f

        /** Less than this at once is a trackpad coming to a stop, or a finger resting on it. */
        const val Few = 4f

        /** How long the sheet has to itself once it has set off, for one that is there at once under reduced motion. */
        const val Settling = 350L

        /** Two of these are compared to tell a push from the tail of one. A tail loses a fifth or more from one to the next. */
        const val Stretch = 120L
        const val Shrunk = 0.95f
    }
}
