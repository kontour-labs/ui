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
        scene.frames(2)
        assertEquals(55f, value, 0.5f, "tapped a quarter to the right of the playhead")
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
