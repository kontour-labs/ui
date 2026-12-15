package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.selection.Scrubber
import io.kontour.ui.components.selection.ScrubberSegment
import io.kontour.ui.theme.KontourTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What a [Scrubber] does that the contract suite can't know: where a press
 * puts the playhead, which way a scrolling track moves under a drag, and what
 * a screen reader is told and can do.
 */
@OptIn(ExperimentalTestApi::class)
class ScrubberTest {

    private val segments = listOf(
        ScrubberSegment(10f, 30f, label = "Run 1"),
        ScrubberSegment(32f, 50f, Color(0xFF8A8F98), label = "Lift"),
        ScrubberSegment(52f, 80f, label = "Run 2"),
    )

    /** A scrubber [widthDp] wide over 0..100, in a scene; [value] is what it was last set to. */
    private class Harness(val scene: Scene, private val read: () -> Float) {
        val value get() = read()
    }

    private fun harness(
        start: Float,
        visibleSpan: Float? = null,
        steps: Int = 0,
        direction: LayoutDirection = LayoutDirection.Ltr,
        shot: String? = null,
        block: Harness.() -> Unit,
    ) {
        var value by mutableStateOf(start)
        Scene(width = WidthDp * D, height = 120 * D, density = D.toFloat()) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Box(Modifier.fillMaxSize().padding(horizontal = PadDp.dp, vertical = 30.dp)) {
                    Scrubber(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..100f,
                        segments = segments,
                        ticks = listOf(25f, 50f, 75f),
                        visibleSpan = visibleSpan,
                        steps = steps,
                    )
                }
            }
        }.use { scene ->
            val image = scene.frames(4)
            if (shot != null) {
                System.getenv("KONTOUR_SHEET_CONTROLS_SHOTS")?.let { dir ->
                    File(dir).mkdirs()
                    ImageIO.write(image, "png", File(dir, "$shot.png"))
                }
            }
            Harness(scene) { value }.block()
        }
    }

    /** The centre line of the band, [fraction] of the way across the fitted track. */
    private fun along(fraction: Float): Offset {
        val inset = (PadDp + 6) * D
        val track = WidthDp * D - inset * 2
        return Offset(inset + track * fraction, (30 + 22) * D.toFloat())
    }

    @Test
    fun aPressPutsTheFittedPlayheadThere() = harness(start = 0f, shot = "scrubber-fit") {
        scene.tap(along(0.6f))
        scene.frames(2)
        assertEquals(60f, value, 1f, "a press at 60% of a fitted scrubber put it at $value")
    }

    @Test
    fun rightToLeftTheTimelineRunsFromTheRight() = harness(start = 0f, direction = LayoutDirection.Rtl) {
        scene.tap(along(0.6f))
        scene.frames(2)
        assertEquals(40f, value, 1f, "right to left, a press 60% from the left is 40% of the way along")
    }

    /** A scrolling track moves under a still playhead, so a drag left goes later. */
    @Test
    fun draggingAScrollingTrackLeftGoesLater() = harness(start = 50f, visibleSpan = 20f, shot = "scrubber-scroll") {
        val centre = Offset(WidthDp * D / 2f, (30 + 22) * D.toFloat())
        // A quarter of the width is a quarter of the 20 the width shows: 5.
        val quarter = (WidthDp - PadDp * 2) * D / 4f
        scene.drag(centre, centre - Offset(quarter, 0f), steps = 10)
        scene.frames(2)
        assertTrue(value > 53f && value < 58f, "dragged a quarter of the width left, it went from 50 to $value")
    }

    /** And a tap on it goes to what was tapped, not nowhere. */
    @Test
    fun tappingAScrollingTrackGoesToWhatWasTapped() = harness(start = 50f, visibleSpan = 20f) {
        val quarter = (WidthDp - PadDp * 2) * D / 4f
        scene.tap(Offset(WidthDp * D / 2f + quarter, (30 + 22) * D.toFloat()))
        // It travels there, on the slider's spring.
        scene.frames(40)
        assertEquals(55f, value, 0.5f, "tapped a quarter to the right of the playhead")
    }

    /**
     * Thrown, a scrolling timeline carries on after the finger lifts and slows
     * as a list does. It used to stop almost where it was let go: its own
     * decay, not the platform's fling.
     */
    @Test
    fun aThrownTimelineCarriesOnAfterTheFingerLifts() = harness(start = 20f, visibleSpan = 20f) {
        val centre = Offset(WidthDp * D / 2f, (30 + 22) * D.toFloat())
        scene.drag(centre, centre - Offset(80f * D, 0f), steps = 4)
        val letGo = value
        scene.frames(60)
        assertTrue(value > letGo + 2f, "a throw stopped where it was let go: $letGo, then $value")
        assertFalse(scene.stillAnimating(), "a throw was still going after a second")
    }

    /** Stepped, a throw comes to rest on a step, as a wheel picker's lands on a row. */
    @Test
    fun aSteppedThrowLandsOnAStep() = harness(start = 20f, visibleSpan = 20f, steps = 19) {
        val centre = Offset(WidthDp * D / 2f, (30 + 22) * D.toFloat())
        scene.drag(centre, centre - Offset(70f * D, 0f), steps = 4)
        scene.frames(90)
        assertTrue(value > 25f, "the throw didn't carry: $value")
        assertEquals(0f, value % 5f, 0.001f, "a throw over steps of 5 came to rest between two: $value")
    }

    /**
     * Fitted and stepped, the playhead is carried freely and let go settles
     * onto the step under it over several frames, on the slider's spring: not
     * a jump, and not a playhead that won't follow the finger.
     */
    @Test
    fun aSteppedPlayheadSettlesOntoItsStepWhenLetGo() = harness(start = 0f, steps = 9) {
        val row = (30 + 22) * D
        fun playhead(image: java.awt.image.BufferedImage): Float {
            // On the band: the scene's page round it is dark too.
            val dark = ((PadDp + 7) * D until (WidthDp - PadDp - 7) * D).filter { x ->
                val c = image.getRGB(x, row)
                (c shr 16 and 0xFF) < 70 && (c shr 8 and 0xFF) < 70 && (c and 0xFF) < 70
            }
            return if (dark.isEmpty()) Float.NaN else dark.average().toFloat()
        }
        scene.press(along(0.05f))
        scene.frames(20)
        scene.move(along(0.25f))
        scene.frame()
        scene.move(along(0.43f))
        val held = playhead(scene.frame())
        assertEquals(40f, value, 0.001f, "the value under a playhead at 43% isn't its step")
        assertEquals(along(0.43f).x, held, 4f * D, "the playhead didn't follow the finger between steps")
        scene.release(along(0.43f))
        val path = (0 until 30).map { playhead(scene.frame()) }
        assertEquals(along(0.4f).x, path.last(), 2f * D, "let go, it didn't settle on its step")
        val between = path.filter { kotlin.math.abs(it - path.last()) > 1f && kotlin.math.abs(it - held) > 1f }
        assertTrue(between.size >= 3, "it jumped onto the step rather than settling: $held then $path")
        assertEquals(40f, value, 0.001f)
    }

    /**
     * Where the timeline goes on past an edge it fades into it, as a list does,
     * rather than being cut there: a segment cut by the edge looked squeezed
     * as it slid out.
     */
    @Test
    fun whatGoesOnPastAnEdgeFadesIntoIt() = harness(start = 64f, visibleSpan = 20f) {
        // 54..74 across the width: Run 2 (52..80) under all of it.
        val image = scene.frames(2)
        val row = (30 + 22) * D
        val ground = image.getRGB(WidthDp * D / 2 + 40 * D, 30 * D + 2)
        fun strength(x: Int): Int {
            val c = image.getRGB(x, row)
            return kotlin.math.abs((c shr 16 and 0xFF) - (ground shr 16 and 0xFF)) +
                kotlin.math.abs((c shr 8 and 0xFF) - (ground shr 8 and 0xFF)) +
                kotlin.math.abs((c and 0xFF) - (ground and 0xFF))
        }
        val inner = strength(WidthDp * D / 2 + 60 * D)
        val atEdge = strength((WidthDp - PadDp) * D - 2)
        assertTrue(atEdge < inner / 3, "the segment at the edge is drawn as strong as inside: $atEdge against $inner")
    }

    /** Without being told otherwise it scrolls: a quarter of the range across. */
    @Test
    fun byDefaultItScrolls() = runDesktopComposeUiTest(width = 400, height = 200) {
        var value by mutableStateOf(50f)
        setContent {
            KontourTheme {
                Box(Modifier.padding(20.dp)) {
                    Scrubber(value = value, onValueChange = { value = it }, valueRange = 0f..100f, contentDescription = "Replay")
                }
            }
        }
        // A tap left of the middle goes earlier by a quarter of the range across the width.
        val node = onNodeWithContentDescription("Replay")
        node.performTouchInput { click(Offset(centerX - width / 4f, centerY)) }
        waitForIdle()
        assertEquals(43.75f, value, 0.5f, "a tap a quarter of the width left of the middle went to $value")
    }

    @Test
    fun aScreenReaderHearsTheValueAndThePartAndCanGoBetweenParts() = runDesktopComposeUiTest(width = 400, height = 200) {
        var value by mutableStateOf(20f)
        setContent {
            KontourTheme {
                Scrubber(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0f..100f,
                    segments = segments,
                    contentDescription = "Replay",
                    stateDescription = { "${it.toInt()} min" },
                )
            }
        }
        val node = onNodeWithContentDescription("Replay")
        val said = node.fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("20 min. Run 1", said, "the playhead in a run says the value and the run")
        val actions = node.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        actions.first { it.label == "Next segment" }.action()
        waitForIdle()
        assertEquals(32f, value, "next segment from inside Run 1 goes to the Lift's start")
        actions.first { it.label == "Previous segment" }.action()
        waitForIdle()
        assertEquals(10f, value, "previous segment from the Lift's start goes to Run 1's")
        node.performSemanticsAction(SemanticsActions.SetProgress) { it(150f) }
        waitForIdle()
        assertEquals(100f, value, "setProgress past the end is held at the end")
    }

    @Test
    fun aDisabledScrubberCantBeMovedByAScreenReader() = runDesktopComposeUiTest(width = 400, height = 200) {
        setContent {
            KontourTheme {
                Scrubber(value = 20f, onValueChange = {}, valueRange = 0f..100f, segments = segments, enabled = false, contentDescription = "Replay")
            }
        }
        val config = onNodeWithContentDescription("Replay").fetchSemanticsNode().config
        assertFalse(SemanticsActions.SetProgress in config, "a disabled scrubber still offers setProgress")
        assertFalse(SemanticsActions.CustomActions in config, "a disabled scrubber still offers its segment actions")
        assertTrue(SemanticsProperties.Disabled in config)
    }

    private companion object {
        const val D = 2
        const val WidthDp = 360
        const val PadDp = 16
    }
}
