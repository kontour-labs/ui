package io.kontour.ui.input

import kotlin.math.abs
import kotlin.math.sign

/**
 * Whether a trackpad's fingers have been lifted, by how its scroll dies away.
 *
 * A Mac's desktop and a browser do not say, and send the coasting on as more of the
 * same. That loses a little of its speed each frame, where fingers keep theirs up or
 * stop. Android and an iPad send a pan, which ends with an event of its own, and
 * need none of this.
 *
 * It is a guess: fingers slowing down look the same for a moment. So whatever is
 * done on the strength of it has to be undone by a scroll the other way, which
 * coasting never does.
 *
 * Written 2026-12-23 for 0.6.0, for the swipe that could not be taken back.
 */
internal class Coasting {
    private val sizes = ArrayDeque<Float>()

    /** Forgets what it has seen, for another gesture. */
    fun reset() = sizes.clear()

    /** Hears of a scroll by this much, and answers whether it is coasting. */
    fun hear(by: Float): Boolean {
        if (sizes.isNotEmpty() && sign(by) != sign(sizes.first())) reset()
        sizes.addLast(by)
        if (sizes.size > Events) sizes.removeFirst()
        if (sizes.size < Events) return false
        // Halves and not neighbours, since a busy page is given two frames' worth
        // at once.
        val first = sizes.take(Events / 2).sumOf { abs(it).toDouble() }
        val second = sizes.drop(Events / 2).sumOf { abs(it).toDouble() }
        return second / first in 0.5..0.95
    }

    private companion object {
        /** How many events it is judged on. An eighth of a second of them. */
        const val Events = 8
    }
}
