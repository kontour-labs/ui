package io.kontour.ui.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import io.kontour.ui.components.datetime.WheelPicker
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A mouse's wheel turned a notch at a time turns a drum a row at a time. A notch is a
 * quarter of a row on a Mac and on Linux, and each went back to where it began.
 */
class WheelNotchTest {
    private fun drum(infinite: Boolean, reduceMotion: Boolean = false, from: Int = 3, test: Scene.(chosen: () -> Int) -> Unit) {
        var chosen = from
        Scene(width = 400, height = 600, reduceMotion = reduceMotion) {
            var index by remember { mutableStateOf(from) }
            WheelPicker(List(12) { "Platform $it" }, index, { index = it; chosen = it }, { it }, infinite = infinite)
        }.use {
            it.frames(5)
            it.test { chosen }
        }
    }

    /** One notch, and the pause after it. Compose waits 50ms by the clock on the wall to say that a wheel has stopped. */
    private fun Scene.notch(down: Boolean) {
        scroll(Offset(100f, 200f), Offset(0f, if (down) 1f else -1f))
        repeat(20) {
            frames(4)
            Thread.sleep(10)
        }
    }

    @Test
    fun eachNotchIsARow() {
        for (infinite in listOf(false, true)) for (reduceMotion in listOf(false, true)) drum(infinite, reduceMotion) { chosen ->
            val seen = listOf(true, true, false, false, false).map { down ->
                notch(down)
                chosen()
            }
            assertEquals(listOf(4, 5, 4, 3, 2), seen, "infinite $infinite, reduced motion $reduceMotion")
        }
    }

    @Test
    fun theLastRowIsTheEndAndTheWayBackIsStillARow() {
        drum(infinite = false, from = 10) { chosen ->
            assertEquals(listOf(11, 11, 10), listOf(true, true, false).map { notch(it); chosen() })
        }
    }

    /** What a finger lets go of goes to the nearest, as it did. */
    @Test
    fun aFingerStillLetsGoOnTheNearestRow() {
        for (infinite in listOf(false, true)) drum(infinite) { chosen ->
            notch(down = true)
            drag(Offset(100f, 260f), Offset(100f, 225f), steps = 30, release = false)
            frames(10)
            release(Offset(100f, 225f))
            frames(60)
            assertEquals(4, chosen(), "infinite $infinite")
        }
    }
}
