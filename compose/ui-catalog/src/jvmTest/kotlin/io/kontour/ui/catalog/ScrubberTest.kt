package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.selection.Scrubber
import io.kontour.ui.components.selection.ScrubberSpeeds
import io.kontour.ui.components.selection.ScrubberSpeed
import io.kontour.ui.components.selection.ScrubberDefaults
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
    /**
     * And so does a mouse's drag. Foundation's scroller takes none from a
     * mouse, so on a desktop it moved only with the wheel.
     */
    @Test
    fun aMouseDragsAScrollingTrack() = harness(start = 50f, visibleSpan = 20f) {
        val centre = Offset(WidthDp * D / 2f, (30 + 22) * D.toFloat())
        val quarter = (WidthDp - PadDp * 2) * D / 4f
        scene.drag(centre, centre - Offset(quarter, 0f), steps = 10, pointer = androidx.compose.ui.input.pointer.PointerType.Mouse)
        scene.frames(2)
        assertTrue(value > 53f && value < 58f, "a mouse dragged it a quarter of the width left, from 50 to $value")
    }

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
        val _ = actions.first { it.label == "Next segment" }.action()
        waitForIdle()
        assertEquals(32f, value, "next segment from inside Run 1 goes to the Lift's start")
        val _ = actions.first { it.label == "Previous segment" }.action()
        waitForIdle()
        assertEquals(10f, value, "previous segment from the Lift's start goes to Run 1's")
        node.performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(150f) }
        waitForIdle()
        assertEquals(100f, value, "setProgress past the end is held at the end")
    }

    /**
     * Set by a screen reader while it is still travelling to a tap, it is drawn
     * at the value from then on. It stopped where it was and stayed there,
     * whatever the value did next.
     */
    @Test
    fun setWhileItTravelsItIsDrawnWhereItWasSet() {
        for (span in listOf(null, 40f)) runDesktopComposeUiTest(width = 400, height = 200) {
            var value by mutableStateOf(50f)
            var finished = 0
            setContent {
                KontourTheme {
                    Scrubber(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..100f,
                        visibleSpan = span,
                        segments = segments,
                        contentDescription = "Replay",
                        onValueChangeFinished = { finished++ },
                    )
                }
            }
            val node = onNodeWithContentDescription("Replay")
            mainClock.autoAdvance = false
            node.performTouchInput { click(Offset(centerX + width / 4f, centerY)) }
            mainClock.advanceTimeBy(48)
            // A tap on a fitted one has finished already, as the finger lifted.
            val before = finished
            node.performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(20f) }
            mainClock.autoAdvance = true
            waitForIdle()
            assertEquals(20f, value, "showing $span at once")
            assertEquals(before + 1, finished, "showing $span at once, it finished once")
            // The app moves it, and the drawing goes too.
            value = 80f
            waitForIdle()
            val moved = node.captureToImage().toPixelMap()
            value = 20f
            waitForIdle()
            val back = node.captureToImage().toPixelMap()
            val differs = (0 until moved.width).any { x -> moved[x, moved.height / 2] != back[x, back.height / 2] }
            assertTrue(differs, "showing $span at once, it is drawn the same at 80 as at 20")
        }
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

    /**
     * A scrubber at the foot of a tall scene, with room above it to pull a
     * finger up into: [block] is given its band's bounds.
     */
    /** The page [pulled] puts the scrubber in, when it does: how far it has scrolled. */
    private var page: androidx.compose.foundation.ScrollState? = null

    private fun pulled(
        start: Float,
        visibleSpan: Float?,
        inAScrollingPage: Boolean = false,
        speeds: (@Composable () -> ScrubberSpeeds)? = null,
        block: (Scene, androidx.compose.ui.geometry.Rect, () -> Float) -> Unit,
    ) {
        var value by mutableStateOf(start)
        var band = androidx.compose.ui.geometry.Rect.Zero
        Scene(width = WidthDp * D, height = 400 * D, density = D.toFloat()) {
            val scrubber = @Composable { modifier: Modifier ->
                Scrubber(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0f..100f,
                    visibleSpan = visibleSpan,
                    speeds = speeds?.invoke() ?: ScrubberDefaults.speeds(),
                    modifier = modifier.onGloballyPositioned { band = it.boundsInRoot() },
                )
            }
            if (inAScrollingPage) {
                // A page taller than the window with more of it below, as the
                // gallery's demo is on a phone: a finger going up scrolls it on.
                val scroll = androidx.compose.foundation.rememberScrollState()
                page = scroll
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize().verticalScroll(scroll)
                        .padding(horizontal = PadDp.dp),
                ) {
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 300.dp))
                    scrubber(Modifier)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 600.dp))
                }
            } else {
                Box(Modifier.fillMaxSize().padding(horizontal = PadDp.dp)) {
                    scrubber(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 30.dp))
                }
            }
        }.use { scene ->
            scene.frames(4)
            block(scene, band, { value })
        }
    }

    /**
     * **Pulled down, given faster speeds, a drag goes faster**: ten across
     * at the band, then the same pixels a hundred dp below it, at four times.
     */
    @Test
    fun givenFasterSpeedsPulledDownGoesAtFourTimes() = pulled(
        start = 20f,
        visibleSpan = 20f,
        speeds = { ScrubberDefaults.speeds(faster = ScrubberDefaults.faster()) },
    ) { scene, band, value ->
        val half = band.width / 2f
        // Up by a negative way is down; the finger going right takes the
        // timeline back.
        scene.acrossUpAcross(band.center, half / 4f, -(band.height / 2f + 100f * D))
        assertEquals(20f - 2.5f - 10f, value(), 0.6f, "at the band it went back 2.5, then pulled down four times 2.5: from 20 to ${value()}")
    }

    /** Without faster speeds, which is the default, pulled down it goes as it did. */
    @Test
    fun byDefaultPulledDownGoesAtFullSpeed() = pulled(start = 20f, visibleSpan = 20f) { scene, band, value ->
        val half = band.width / 2f
        scene.acrossUpAcross(band.center, half / 4f, -(band.height / 2f + 100f * D), holdBeforeLettingGo = true)
        assertEquals(15f, value(), 0.6f, "pulled down without faster speeds: from 20 to ${value()}")
    }

    /** An app's own speeds: a fifth from 30dp up. */
    @Test
    fun anAppsOwnSpeedsAreUsed() = pulled(
        start = 50f,
        visibleSpan = 20f,
        speeds = { ScrubberDefaults.speeds(slower = listOf(ScrubberSpeed(0.2f, 30.dp, "A fifth"))) },
    ) { scene, band, value ->
        scene.acrossUpAcross(band.center, -band.width / 2f, 60f * D)
        assertEquals(60f + 2f, value(), 0.6f, "10 at the band, then a fifth of 10: from 50 to ${value()}")
    }

    /** `ScrubberSpeeds.None`: one speed wherever the finger goes. */
    @Test
    fun noSpeedsIsOneSpeed() = pulled(start = 50f, visibleSpan = 20f, speeds = { ScrubberSpeeds.None }) { scene, band, value ->
        scene.acrossUpAcross(band.center, -band.width / 2f, 140f * D, holdBeforeLettingGo = true)
        assertEquals(70f, value(), 0.6f, "pulled up without speeds: from 50 to ${value()}")
    }

    /** Across, then up off the band, then across as far again: the second goes a quarter as far. */
    private fun Scene.acrossUpAcross(from: Offset, by: Float, up: Float, holdBeforeLettingGo: Boolean = false) {
        press(from)
        frame()
        var at = from
        repeat(10) { at += Offset(by / 10f, 0f); move(at); frame() }
        repeat(10) { at -= Offset(0f, up / 10f); move(at); frame() }
        // Held there while the timeline zooms in.
        frames(30)
        repeat(10) { at += Offset(by / 10f, 0f); move(at); frame() }
        // Still a moment first, where it would be thrown at full speed.
        if (holdBeforeLettingGo) frames(30)
        release(at)
        frames(60)
    }

    /**
     * **Pulled up, a drag slows**: ten points of the range across at the band,
     * then the same pixels again a hundred and forty dp up, at a quarter of the
     * speed. Let go there, it stops where it is rather than being thrown.
     */
    @Test
    fun aScrollingDragPulledUpGoesAtAQuarter() = pulled(start = 50f, visibleSpan = 20f) { scene, band, value ->
        val centre = band.center
        // Half the width is half the 20 it shows: 10.
        val half = band.width / 2f
        scene.acrossUpAcross(centre, -half, 140f * D)
        assertEquals(62.5f, value(), 0.6f, "at the band it went 10, then pulled up a quarter of that: from 50 to ${value()}")
    }

    @Test
    fun aFittedDragPulledUpGoesAtAQuarter() = pulled(start = 0f, visibleSpan = null) { scene, band, value ->
        // The press brings the playhead to the finger, at 40%.
        val inset = 6f * D
        val track = band.width - inset * 2
        val from = Offset(band.left + inset + track * 0.4f, band.center.y)
        scene.acrossUpAcross(from, track * 0.2f, 140f * D)
        assertEquals(65f, value(), 0.6f, "40, a fifth across at the band, then a fifth at a quarter: got ${value()}")
    }

    /**
     * In a page that scrolls, pulled up still slows rather than scrolling the
     * page: the drag is the scrubber's once it has started across.
     */
    @Test
    fun inAScrollingPagePulledUpStillSlows() = pulled(start = 50f, visibleSpan = 20f, inAScrollingPage = true) { scene, band, value ->
        val centre = band.center
        val half = band.width / 2f
        scene.acrossUpAcross(centre, -half, 140f * D)
        assertEquals(0, page!!.value, "the page scrolled under a pull up")
        assertEquals(62.5f, value(), 0.6f, "in a scrolling page, pulled up a quarter as far: from 50 to ${value()}")
    }

    /**
     * And pulled straight up first, before any of the way across: the page
     * took that and scrolled, so on a phone the pull up only worked after a
     * drag across, until late in 0.5.14.
     */
    @Test
    fun inAScrollingPageStraightUpFirstStillSlows() = pulled(start = 50f, visibleSpan = 20f, inAScrollingPage = true) { scene, band, value ->
        var at = band.center
        scene.press(at)
        scene.frame()
        repeat(10) { at -= Offset(0f, 14f * D); scene.move(at); scene.frame() }
        scene.frames(30)
        repeat(10) { at -= Offset(band.width / 20f, 0f); scene.move(at); scene.frame() }
        scene.release(at)
        scene.frames(60)
        assertEquals(0, page!!.value, "the page scrolled under a pull up")
        assertEquals(52.5f, value(), 0.6f, "straight up and then half the width across, a quarter of 10: from 50 to ${value()}")
    }

    /**
     * Given faster speeds, a finger put down on the band and drawn straight
     * down is the scrubber's, as one drawn straight up is: the page stays,
     * and across from there it goes at four times. Until late in 0.5.14 the
     * page took it, and pulling down only worked after a pull up.
     */
    @Test
    fun inAScrollingPageStraightDownFirstGoesFaster() = pulled(
        start = 50f,
        visibleSpan = 20f,
        inAScrollingPage = true,
        speeds = { ScrubberDefaults.speeds(faster = ScrubberDefaults.faster()) },
    ) { scene, band, value ->
        var at = band.center
        scene.press(at)
        scene.frame()
        repeat(10) { at += Offset(0f, 13f * D); scene.move(at); scene.frame() }
        scene.frames(30)
        repeat(10) { at -= Offset(band.width / 80f, 0f); scene.move(at); scene.frame() }
        scene.release(at)
        scene.frames(60)
        assertEquals(0, page!!.value, "the page scrolled under a pull down")
        assertEquals(60f, value(), 0.6f, "straight down and then an eighth of the width across, four times 2.5: from 50 to ${value()}")
    }

    /**
     * A finger put down on the scrubber and drawn downwards is still the
     * page's, without faster speeds: only a drag the scrubber has taken,
     * across or up, keeps every move from the page.
     */
    @Test
    fun inAScrollingPageDownwardsStillScrollsThePage() = pulled(start = 50f, visibleSpan = 20f, inAScrollingPage = true) { scene, band, value ->
        // Scrolled on a little first, so there is page above to come back to.
        scene.press(Offset(band.center.x, 380f * D))
        scene.frame()
        repeat(10) { scene.move(Offset(band.center.x, (380f - 10f * (it + 1)) * D)); scene.frame() }
        scene.release(Offset(band.center.x, 280f * D))
        scene.frames(60)
        val scrolled = page!!.value
        assertTrue(scrolled > 50 * D, "the page didn't scroll on from below the scrubber: $scrolled")
        var at = band.center - Offset(0f, scrolled.toFloat())
        scene.press(at)
        scene.frame()
        repeat(10) { at += Offset(0f, 8f * D); scene.move(at); scene.frame() }
        scene.release(at)
        scene.frames(60)
        assertTrue(page!!.value < scrolled - 40 * D, "drawn down from the scrubber, the page didn't scroll: $scrolled to ${page!!.value}")
        assertEquals(50f, value(), 0.6f, "drawn down from the scrubber, it moved: ${value()}")
    }

    /** Back down to the band, it is at full speed again. */
    @Test
    fun backDownItGoesAtFullSpeed() = pulled(start = 0f, visibleSpan = null) { scene, band, value ->
        val inset = 6f * D
        val track = band.width - inset * 2
        var at = Offset(band.left + inset + track * 0.4f, band.center.y)
        scene.press(at)
        scene.frame()
        repeat(10) { at -= Offset(0f, 14f * D); scene.move(at); scene.frame() }
        repeat(10) { at += Offset(0f, 14f * D); scene.move(at); scene.frame() }
        scene.frames(30)
        repeat(10) { at += Offset(track * 0.02f, 0f); scene.move(at); scene.frame() }
        scene.release(at)
        scene.frames(60)
        assertEquals(60f, value(), 0.6f, "up and back down, a fifth across should go a fifth: got ${value()}")
    }

    /**
     * A mouse pulled up and let go zooms back out, as a finger does: a tap
     * after it goes as far as it would have before. Only a throw zoomed it
     * out until late in 0.5.14, and a mouse doesn't throw, so it stayed in.
     */
    @Test
    fun aMouseLetGoPulledUpZoomsBackOut() = pulled(start = 50f, visibleSpan = 20f) { scene, band, value ->
        val mouse = androidx.compose.ui.input.pointer.PointerType.Mouse
        var at = band.center
        scene.press(at, mouse)
        scene.frame()
        repeat(10) { at -= Offset(0f, 16f * D); scene.move(at, mouse); scene.frame() }
        scene.frames(30)
        scene.release(at, mouse)
        scene.frames(60)
        // A quarter of the width is a quarter of the 20 it shows.
        val tap = band.center + Offset(band.width / 4f, 0f)
        scene.press(tap)
        scene.frame()
        scene.release(tap)
        scene.frames(60)
        assertEquals(55f, value(), 0.6f, "a tap a quarter of the width along after the mouse let go went from 50 to ${value()}")
    }

    private companion object {
        const val D = 2
        const val WidthDp = 360
        const val PadDp = 16
    }
}
