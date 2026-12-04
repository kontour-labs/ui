package io.kontour.ui.motion

import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A value animated toward a target that moves on every frame follows it.
 *
 * Compose 1.13's `animateFloatAsState` restarts on each new target, and held a
 * target moving every frame at its start for as long as it moved: a stepped
 * slider's thumb stood still under a dragging finger. The library's own, in
 * `AnimateAsState.kt`, is 1.12's; this is what tells the two apart, and what
 * says when Compose's can be used again.
 */
class AnimateAsStateTest {

    @Test
    fun aTargetMovingEveryFrameIsFollowed() {
        var target by mutableFloatStateOf(0f)
        var seen = 0f
        val scene = ImageComposeScene(100, 100, Density(1f)) {
            val value by animateFloatAsState(target, spring(stiffness = 1500f), label = "following")
            seen = value
        }
        try {
            var nanos = 0L
            fun frame() {
                nanos += 16_000_000L
                scene.render(nanos)
            }
            repeat(3) { frame() }
            repeat(30) { step ->
                target = (step + 1) * 10f
                frame()
            }
            // 300 by the end, and a spring this stiff a few frames behind it.
            assertTrue(seen > 200f, "thirty frames of a target moving 10 a frame left the value at $seen")
        } finally {
            scene.close()
        }
    }
}
