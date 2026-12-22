package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.rememberSheetState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.experimental.categories.Category

/**
 * A sheet can be flicked shut, and a slow drag of the same length cannot.
 *
 * Reported: a sheet with only two detents — full height and closed — could not
 * be closed by flicking however hard, and had to be hauled more than half way
 * down instead.
 *
 * ### Why the gesture is on the *content*
 *
 * Because that is where the defect was, and it is where every real flick starts.
 * A sheet with anything scrollable in it — a settings list, a form — hands its
 * gestures to `SheetState.nestedScrollConnection`, and that path threw the
 * velocity away twice over: `onPreFling` returned `Velocity.Zero` for anything
 * downward, and `onPostFling` then called the **positional** `settle`. So a
 * flick was finished as though the finger had stopped dead, and the only thing
 * that could close the sheet was crossing the 0.5 positional threshold.
 *
 * Dragging the sheet itself — its handle, its surface — goes through the
 * sheet's own snapping fling instead, which the last two tests here cover.
 *
 * ### Both halves, because one of them is the whole risk
 *
 * A change that closes the sheet on any downward velocity is not "where the
 * flick was aimed", it is a threshold, and it would snatch the sheet away from a
 * reader who was scrolling its content and stopped. So the same travel is
 * performed slowly and has to leave the sheet open.
 */
@Category(Slow::class)
class SheetFlickTest {

    @Test
    fun aHardFlickOnTheContentClosesTheSheet() {
        assertTrue(
            closedBy(pixelsPerFrame = FlickPerFrame),
            "flicking the sheet's content downward at about " +
                "${FlickPerFrame * FramesPerSecond}px/s left it open. A flick has " +
                "to be allowed to mean something a slow drag does not — the " +
                "alternative is that the only way to shut a sheet is to haul it " +
                "past the half-way mark, which is what was reported.",
        )
    }

    @Test
    fun aSlowDragOfTheSameLengthDoesNot() {
        assertTrue(
            !closedBy(pixelsPerFrame = CrawlPerFrame, steps = FlickSteps * CrawlRatio),
            "dragging the same distance slowly closed the sheet as well, so the " +
                "sheet is answering the distance and not the throw. A reader who " +
                "scrolls a sheet's content and stops has not asked for it to go " +
                "away.",
        )
    }

    /**
     * Drags the sheet's content down at a given pace and says whether it shut.
     *
     * The pace *is* the velocity: this scene advances its clock 16ms per frame,
     * so pixels-per-frame times sixty is pixels-per-second, and that is what
     * Compose's velocity tracker will read off the pointer events.
     */
    /**
     * A fling the list spent itself on does not close the sheet.
     *
     * The other half of the sensitivity report, and it has a mechanism rather than
     * a threshold behind it. A scrollable inside a sheet is a nested-scroll child:
     * Compose's fling behaviour cancels its decay on the first frame a delta is
     * not fully consumed and hands the *rest* of the velocity up, and this
     * connection declines anything that is not user input — so a list that runs
     * out of content mid-fling passes very nearly the whole throw to the sheet.
     * `WheelPicker`'s containment records the same leak and names the sheet as
     * where it went.
     *
     * So the list starts **scrolled down**. The same downward flick now scrolls
     * the list home first, reaches its top part way through, and hands the
     * remainder over — a remainder well above the flick floor, which is why a
     * velocity threshold alone does not cover this case. The reader was scrolling
     * a list; the sheet has to stay where it is.
     */
    @Test
    fun aFlingTheListSpentDoesNotCloseTheSheet() {
        assertTrue(
            !closedBy(pixelsPerFrame = FlickPerFrame, scrolledTo = ListStart),
            "a flick that scrolled the sheet's list home and then ran out of " +
                "content closed the sheet. The leftover velocity belongs to the " +
                "list — the reader was scrolling it, and what it could not spend " +
                "is not an instruction to take the sheet away.",
        )
    }

    /**
     * Scrolling a sheet's list up to its top and flicking on down leaves the
     * sheet where it is: the drag was the list's, and stops at its top.
     *
     * Until 0.5.7 it put the sheet away, the way a sheet on an iPhone is closed:
     * the list's part was over, and the finger went on moving the sheet. Reported
     * from Anyways as *"the user tries to scroll up a list, and it just drags
     * the sheet down"*, and decided 2026-12-04: a drag that scrolls the list home
     * stops there, and the next one, from the top, moves the sheet. See
     * `SheetListTopTest`.
     */
    @Test
    fun aFlickThatScrollsTheListHomeStopsThere() {
        assertTrue(
            !closedBy(pixelsPerFrame = FlickPerFrame, scrolledTo = ListNearTop),
            "scrolling the list to its top and flicking on down closed the sheet: the drag was the list's",
        )
    }

    /**
     * A flick from the content carries on at the finger's speed, as a throw of the
     * handle always did, rather than stopping dead where the finger let go.
     *
     * Measured before: the sheet stood still for three frames after the release
     * and then eased away from rest — Foundation's `animateTo` starts from the
     * last velocity the drag recorded, and a sheet moved by its content records
     * none. Reported from an iPhone, where a sheet is flicked by its content far
     * more than by its handle, as closing a sheet feeling "like such an effort".
     */
    @Test
    fun aFlickFromTheListCarriesItsSpeedIntoTheSheet() {
        val track = releaseTrack(scrolledTo = 0)
        // The release frame and the next: the settle starts on the second, and
        // should be going at most of the finger's pace when it does — it moved
        // 0px here before, and about 49 after.
        val travel = track[2] - track[0]
        assertTrue(
            travel >= FlickPerFrame / 2,
            "two frames after a ${FlickPerFrame}px-a-frame flick was let go, the sheet had moved ${travel}px: $track",
        )
    }

    /**
     * A sheet thrown away gives the page back as it is let go, not when it has
     * landed: a tap on the page two frames later is the page's.
     */
    @Test
    fun aSheetThrownAwayGivesThePageBackAtOnce() {
        var taps = 0
        val track = releaseTrack(scrolledTo = 0, page = { taps++ }) { scene, sheet ->
            scene.frames(2)
            val landed = sheet.currentDetent == SheetDetent.Hidden
            scene.tap(Offset(300f, 40f))
            assertTrue(!landed, "the sheet had already landed, so this says nothing about letting go early")
        }
        assertEquals(1, taps, "a tap on the page just after the sheet was thrown away went to its scrim: $track")
    }

    /**
     * A finger laid on the sheet, rested a moment, then flicked away closes it —
     * on the sheet itself and from its list.
     *
     * The most natural way to throw a sheet off an iPhone, and the one that did
     * nothing there. UIKit's velocity tracker in Compose resets to zero when a
     * gesture over 100ms long saw a gap of more than 40ms between touches within
     * 50ms of the lift — and it counts the rest after touch-down as that gap. So
     * a press, a pause and a 30ms flick reported no speed at all, and the sheet
     * settled by position and sprang back. The desktop's tracker loses the same
     * throw here, for its own reason: too few samples after the pause.
     */
    @Test
    fun aFingerThatRestsThenFlicksClosesTheSheet() {
        assertEquals(SheetDetent.Hidden, restedThenFlicked(onList = false), "a rest and a flick on the sheet left it open")
        assertEquals(SheetDetent.Hidden, restedThenFlicked(onList = true), "a rest and a flick on the sheet's list left it open")
    }

    /** And a finger that stops before it lifts has not thrown anything. */
    @Test
    fun aFingerThatStopsBeforeLiftingDoesNotCloseIt() {
        assertEquals(SheetDetent.Expanded, restedThenFlicked(onList = true, pauseBeforeLift = true))
        assertEquals(SheetDetent.Expanded, restedThenFlicked(onList = false, pauseBeforeLift = true))
    }

    private fun restedThenFlicked(onList: Boolean, pauseBeforeLift: Boolean = false): SheetDetent {
        var state: SheetState? = null
        var visible by mutableStateOf(true)
        var settled: SheetDetent? = null
        Scene(width = 600, height = 900) {
            OverlayHost(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.White))
                val sheet = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Expanded,
                )
                state = sheet
                ModalBottomSheet(visible = visible, onDismissRequest = { visible = false }, state = sheet) {
                    val body = Modifier.fillMaxWidth().height(300.dp)
                    if (onList) {
                        Box(body.verticalScroll(rememberScrollState())) {
                            Box(Modifier.fillMaxWidth().height(900.dp).background(Color.LightGray))
                        }
                    } else {
                        Box(body.background(Color.LightGray))
                    }
                }
            }
        }.use { scene ->
            scene.frames(80)
            val sheet = requireNotNull(state)
            val from = Offset(300f, 600f)
            scene.press(from)
            // Resting on it, as a thumb does before a flick.
            scene.frames(5)
            // Then two frames of throw, 60px a frame — 3600px/s.
            scene.move(Offset(from.x, from.y + 60f))
            scene.frame()
            scene.move(Offset(from.x, from.y + 120f))
            scene.frame()
            if (pauseBeforeLift) scene.frames(6)
            scene.release(Offset(from.x, from.y + 120f))
            repeat(12) {
                scene.frames(10)
                if (sheet.currentDetent == SheetDetent.Hidden || !visible) settled = SheetDetent.Hidden
            }
            if (settled == null) settled = sheet.currentDetent
        }
        return requireNotNull(settled)
    }

    /**
     * The sheet's offset each frame from the release of a flick of its list, the
     * release frame first. [afterRelease] runs straight after the release instead.
     */
    private fun releaseTrack(
        scrolledTo: Int,
        page: (() -> Unit)? = null,
        afterRelease: ((Scene, SheetState) -> Unit)? = null,
    ): List<Float> {
        var state: SheetState? = null
        var visible by mutableStateOf(true)
        val track = mutableListOf<Float>()
        Scene(width = 600, height = 900) {
            OverlayHost(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().background(Color.White)
                        .then(if (page != null) Modifier.clickable { page() } else Modifier)
                )
                val sheet = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Expanded,
                )
                state = sheet
                ModalBottomSheet(visible = visible, onDismissRequest = { visible = false }, state = sheet) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .verticalScroll(rememberScrollState(initial = scrolledTo))
                    ) {
                        Box(Modifier.fillMaxWidth().height(900.dp).background(Color.LightGray))
                    }
                }
            }
        }.use { scene ->
            scene.frames(80)
            val sheet = requireNotNull(state)
            val from = Offset(300f, 600f)
            scene.press(from)
            repeat(FlickSteps) { step ->
                scene.move(Offset(from.x, from.y + FlickPerFrame * (step + 1)))
                scene.frame()
            }
            scene.release(Offset(from.x, from.y + FlickPerFrame * FlickSteps))
            if (afterRelease != null) {
                afterRelease(scene, sheet)
            } else {
                repeat(6) {
                    track += sheet.offset
                    scene.frame()
                }
            }
        }
        return track
    }

    /**
     * One hard flick of the sheet itself closes it from full height, past a
     * middle detent — reported from a phone as taking "too much effort to flick
     * closed". It was Compose's own rule, one detent per flick however hard, so a
     * sheet with a half-way detent took two.
     *
     * Hard, not brisk: a brisk one, [FlickPerFrame], stops at the middle now.
     */
    @Test
    fun oneHardFlickOfTheSheetClosesItPastTheMiddle() {
        assertEquals(SheetDetent.Hidden, flungFromFull(pixelsPerFrame = HardFlickPerFrame))
    }

    /** And not one that may not be put away by hand, however hard it is thrown. */
    @Test
    fun aHardFlickDoesNotCloseASheetThatMustBeAnswered() {
        assertEquals(SheetDetent.Half, flungFromFull(pixelsPerFrame = HardFlickPerFrame, dismissible = false))
    }

    /**
     * An ordinary flick down from the top stops at the middle. Its projection
     * reaches past the middle, and it used to close the sheet: reported as
     * "really easy to flick a sheet past its middle detent".
     */
    @Test
    fun anOrdinaryFlickFromTheTopStopsAtTheMiddle() {
        assertEquals(SheetDetent.Half, flungFromFull(pixelsPerFrame = 25f))
        assertEquals(SheetDetent.Half, flungFromFull(pixelsPerFrame = FlickPerFrame))
    }

    /**
     * A flick that is not meant does not move the sheet, on a phone-sized
     * window: past the distance gate and over the speed floor, but thrown no
     * further than a finger does by accident — *"it has to feel intentional,
     * not just like you accidentally moved your finger and boom, flicked"*. Any
     * release over the floor used to move a whole detent.
     */
    @Test
    fun anAccidentalFlickDoesNotMoveIt() {
        for (initial in listOf(SheetDetent.Expanded, SheetDetent.Half)) {
            // 64dp at 480dp/s, and 80dp at 450dp/s.
            for ((pace, steps) in listOf(16f to 8, 15f to 11)) {
                assertEquals(
                    initial,
                    flungFromFull(pixelsPerFrame = pace, initial = initial, steps = steps, sceneHeight = PhoneHeight),
                    "${(pace * steps / 2).toInt()}dp flicked down at ${(pace * 30).toInt()}dp/s moved the sheet off $initial",
                )
            }
        }
    }

    /**
     * A flick that is meant moves the sheet a detent: 80dp at about 1600dp/s
     * takes a full-height sheet to the middle, and the middle one away.
     */
    @Test
    fun anIntentionalFlickMovesIt() {
        assertEquals(SheetDetent.Half, flungFromFull(pixelsPerFrame = 54f, steps = 3, sceneHeight = PhoneHeight))
        assertEquals(
            SheetDetent.Hidden,
            flungFromFull(pixelsPerFrame = 54f, initial = SheetDetent.Half, steps = 3, sceneHeight = PhoneHeight),
        )
    }

    /**
     * A short flick — up to about six millimetres on a phone, quick, past the
     * sheet's slop so it does move — leaves the sheet where it was, at full
     * height and at the middle. Reported from an Android phone as *"way too easy
     * to flick the sheet closed … I shouldn't be able to close it with such
     * little movement"*: the throw's minimum run was the drag's own slop, so any
     * drag that started at all could throw. Then, at 32dp, *"still a bit too
     * easy"*.
     */
    @Test
    fun aShortFlickLeavesTheSheetWhereItWas() {
        for (initial in listOf(SheetDetent.Expanded, SheetDetent.Half)) {
            for ((pace, steps) in listOf(10f to 4, 24f to 2, 18f to 4, 36f to 2, 20f to 4)) {
                assertEquals(
                    initial,
                    flungFromFull(pixelsPerFrame = pace, initial = initial, steps = steps),
                    "${(pace * steps / 2).toInt()}dp flicked down in $steps frames moved the sheet off $initial",
                )
            }
        }
    }

    /**
     * Where a sheet with a middle detent, at full height, settles after a flick
     * down its own surface — nothing scrollable in it, so the sheet's own drag
     * takes the gesture.
     */
    private fun flungFromFull(
        pixelsPerFrame: Float,
        dismissible: Boolean = true,
        initial: SheetDetent = SheetDetent.Expanded,
        steps: Int = FlickSteps,
        sceneHeight: Int = 900,
    ): SheetDetent {
        var state: SheetState? = null
        var settled: SheetDetent? = null
        var visible by mutableStateOf(true)
        var goTo by mutableStateOf<SheetDetent?>(null)
        Scene(width = 600, height = sceneHeight) {
            OverlayHost(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.White))
                val sheet = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Expanded,
                )
                state = sheet
                // A modal sheet opens at its top detent, so a flick from lower
                // down moves it there first.
                LaunchedEffect(goTo) { goTo?.let { sheet.animateTo(it) } }
                ModalBottomSheet(
                    visible = visible,
                    onDismissRequest = { visible = false },
                    state = sheet,
                    dismissible = dismissible,
                ) {
                    // As tall as the window on a phone, as a sheet of content usually is.
                    Box(Modifier.fillMaxWidth().height(if (sceneHeight >= PhoneHeight) 1000.dp else 600.dp).background(Color.LightGray))
                }
            }
        }.use { scene ->
            scene.frames(80)
            val sheet = requireNotNull(state)
            if (initial != SheetDetent.Expanded) {
                goTo = initial
                scene.frames(80)
            }
            assertEquals(initial, sheet.currentDetent, "the sheet did not start at $initial")
            val from = Offset(300f, sceneHeight - 400f)
            scene.press(from)
            repeat(steps) { step ->
                scene.move(Offset(from.x, from.y + pixelsPerFrame * (step + 1)))
                scene.frame()
            }
            scene.release(Offset(from.x, from.y + pixelsPerFrame * steps))
            repeat(12) {
                scene.frames(10)
                if (sheet.currentDetent == SheetDetent.Hidden || !visible) settled = SheetDetent.Hidden
            }
            if (settled == null) settled = sheet.currentDetent
        }
        return requireNotNull(settled)
    }

    private fun closedBy(
        pixelsPerFrame: Float,
        steps: Int = FlickSteps,
        scrolledTo: Int = 0,
    ): Boolean {
        var state: SheetState? = null
        var visible by mutableStateOf(true)
        var everHidden = false

        Scene(width = 600, height = 900) {
            OverlayHost(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.White))
                val sheet = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Expanded,
                )
                state = sheet
                ModalBottomSheet(
                    visible = visible,
                    onDismissRequest = { visible = false },
                    state = sheet,
                ) {
                    // Scrollable, which is what routes the gesture through the
                    // nested-scroll path rather than the sheet's own draggable.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .verticalScroll(rememberScrollState(initial = scrolledTo))
                    ) {
                        Box(Modifier.fillMaxWidth().height(900.dp).background(Color.LightGray))
                    }
                }
            }
        }.use { scene ->
            scene.frames(80)
            val sheet = requireNotNull(state)

            val from = Offset(300f, 600f)
            scene.press(from)
            repeat(steps) { step ->
                scene.move(Offset(from.x, from.y + pixelsPerFrame * (step + 1)))
                scene.frame()
                if (sheet.currentDetent == SheetDetent.Hidden) everHidden = true
            }
            scene.release(Offset(from.x, from.y + pixelsPerFrame * steps))

            repeat(12) {
                scene.frames(10)
                if (sheet.currentDetent == SheetDetent.Hidden) everHidden = true
            }
        }
        return everHidden
    }

    private companion object {
        /** This scene's clock, which is what turns a pace into a velocity. */
        const val FramesPerSecond = 60

        /** About 3600px/s — a brisk throw on a phone. */
        const val FlickPerFrame = 60f

        /**
         * A hard throw that carries the sheet past its middle on the way: from
         * full height, a flick past the next detent is a throw past the skip
         * speed or a drag past the detent, and this is the drag. 120px a frame
         * passed by a pixel and a half, and stopped passing when the sheet's
         * own drag began to wait a few dp longer for a carousel inside it.
         * The skip speed itself is `SheetSettleTest`'s.
         */
        const val HardFlickPerFrame = 140f

        /**
         * The same travel spread over enough frames to be a haul, not a throw.
         *
         * **Eight, which is 450px/s, and it is back to eight deliberately.** It
         * was raised to twenty — 180px/s — because 450 closed the sheet: the
         * projection had no floor, so once the finger had carried the sheet 40% of
         * the way a nudge was enough to finish it. Detuning the control around
         * that hid the defect the reader then reported from a phone.
         *
         * So the control is a real slow drag again, and it is now the assertion
         * that the sheet's flick floor is doing its job: 450px/s is 225dp/s
         * at this scene's density, under the 500dp/s floor, so it gets no opinion
         * from the projection and settles by position. Reverting the floor fails
         * this test, which is the point of it.
         */
        const val CrawlRatio = 8
        const val CrawlPerFrame = FlickPerFrame / CrawlRatio

        /** A phone's height at this density: 800dp, so its detents are as far apart as on one. */
        const val PhoneHeight = 1600

        /** Short, because a flick is short. The travel is the pace, not the count. */
        const val FlickSteps = 4

        /**
         * Far enough down the list that a downward flick has somewhere to go.
         *
         * The content is 900dp inside a 300dp viewport at 2x, so the scroll range
         * is 1200px. Starting at 300 leaves the list a few frames of travel — long
         * enough that the flick is unmistakably the list's, short enough that it
         * reaches the top well inside the fling and hands the remainder on, which
         * is the handoff under test.
         */
        const val ListStart = 300

        /** Close enough to the top that a flick scrolls the list home in its first frames and pulls the sheet with the rest. */
        const val ListNearTop = 100
    }
}
