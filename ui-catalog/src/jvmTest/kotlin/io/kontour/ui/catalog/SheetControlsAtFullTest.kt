package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.FloatingControlPlacement
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetHeader
import io.kontour.ui.sheet.SheetPresentation
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.rememberSheetState
import io.kontour.ui.theme.Theme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Where a sheet's floating controls go at full height, `atFullHeight`, for
 * 0.5.14: into the top of the sheet, to its foot, or beside it.
 *
 * Asked for with a whiteboard: a phone's sheet pulled to the top takes its
 * row of controls off the top of the screen, and a status in it wants to stay
 * in the sheet's top while the buttons want to stay at hand at its foot. On a
 * tablet the web app already stood them down the sheet's side.
 *
 * The status bar and the gesture bar are passed in, as `SheetSafeAreaTest`
 * explains: an `ImageComposeScene` has neither.
 */
class SheetControlsAtFullTest {

    private class Bounds {
        var status = Rect.Zero
        var buttons = Rect.Zero
        var header = Rect.Zero
        val taps = mutableListOf<String>()
    }

    private fun Modifier.into(set: (Rect) -> Unit) = onGloballyPositioned { set(it.boundsInRoot()) }

    /**
     * One sheet with a status at the start of its row and two buttons at the
     * end, opened to [detent] in a window [widthDp] wide, rendered until it
     * has settled. [shot] names the picture written when
     * `KONTOUR_SHEET_CONTROLS_SHOTS` names a directory.
     */
    private fun settle(
        widthDp: Int,
        detent: SheetDetent,
        status: FloatingControlPlacement,
        buttons: FloatingControlPlacement,
        shot: String,
        presentation: SheetPresentation = SheetPresentation.Edge,
        alignment: OverlayAlignment = OverlayAlignment.Centre,
        reduceMotion: Boolean = true,
        then: (Scene, Bounds) -> Unit = { _, _ -> },
    ): Bounds {
        val bounds = Bounds()
        val scene = Scene(width = widthDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = reduceMotion) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.height("near", NearDp.dp), SheetDetent.Full),
                    initialDetent = SheetDetent.Hidden,
                )
                LaunchedEffect(Unit) { state.animateTo(detent) }
                Sheet(state, status, buttons, bounds, presentation, alignment)
            }
        }
        val image = scene.use {
            val settled = it.frames(90)
            then(it, bounds)
            settled
        }
        System.getenv("KONTOUR_SHEET_CONTROLS_SHOTS")?.let { dir ->
            File(dir).mkdirs()
            ImageIO.write(image, "png", File(dir, "$shot.png"))
        }
        return bounds
    }

    @Composable
    private fun Sheet(
        state: SheetState,
        status: FloatingControlPlacement,
        buttons: FloatingControlPlacement,
        bounds: Bounds,
        presentation: SheetPresentation,
        alignment: OverlayAlignment,
    ) {
        BottomSheet(
            state = state,
            presentation = presentation,
            alignment = alignment,
            windowInsets = WindowInsets(top = StatusDp.dp, bottom = GestureDp.dp),
            floatingControls = {
                Box(
                    Modifier.size(96.dp, 40.dp).atFullHeight(status).into { bounds.status = it }
                        .clickable { bounds.taps += "status" }.probeColour()
                )
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.atFullHeight(buttons).into { bounds.buttons = it },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(40.dp).clickable { bounds.taps += "first" }.probeColour())
                    Box(Modifier.size(40.dp).clickable { bounds.taps += "second" }.probeColour())
                }
            },
        ) { padding ->
            LazyColumn(state = rememberLazyListState(), contentPadding = PaddingValues(bottom = padding.calculateBottomPadding())) {
                item {
                    SheetHeader(Modifier.into { bounds.header = it }) { +"Perth Underground" }
                }
                items(40) { ListItem { +"Departure ${it + 1}" } }
            }
        }
    }

    @Composable
    private fun Modifier.probeColour(): Modifier =
        this.then(Modifier.background(Theme.colours.primary, Theme.shapes.control))

    @Test
    fun belowTheTopTheyRideTheSheetWhereverTheyAreToGo() {
        val b = settle(PhoneDp, SheetDetent.Half, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, "phone-half")
        // Both ride the sheet's top edge, at the same height.
        assertEquals(b.status.bottom, b.buttons.bottom, "the row's controls ride together below the top")
        assertTrue(b.status.bottom < b.header.top, "the row rides above the sheet")
    }

    @Test
    fun atFullHeightTopGoesIntoTheSheetAboveItsHeader() {
        val b = settle(PhoneDp, SheetDetent.Full, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, "phone-full")
        val status = StatusDp * D
        assertTrue(b.status.top >= status, "the status went under the status bar: ${b.status}")
        assertTrue(b.status.bottom <= b.header.top, "the sheet made no room for the status above its header: ${b.status} over ${b.header}")
        // And Bottom stands at the foot, above the gesture bar.
        val foot = HeightDp * D - GestureDp * D
        assertTrue(b.buttons.bottom <= foot, "the buttons went under the gesture bar: ${b.buttons}")
        assertTrue(b.buttons.bottom >= foot - 40 * D, "the buttons are not at the foot: ${b.buttons}")
    }

    /** A floating sheet becomes an edge sheet at the top, and its controls do the same as an edge sheet's. */
    @Test
    fun aFloatingSheetsControlsGoWhereAnEdgeSheetsDo() {
        val edge = settle(PhoneDp, SheetDetent.Full, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, "phone-full")
        val floating = settle(
            PhoneDp, SheetDetent.Full, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, "phone-full-floating",
            presentation = SheetPresentation.Floating,
        )
        assertEquals(edge.status, floating.status, "a floating sheet's status went somewhere else")
        assertEquals(edge.buttons, floating.buttons, "a floating sheet's buttons went somewhere else")
    }

    /** Beside, with motion: it travels there rather than fading, and ends in the same place. */
    @Test
    fun besideWithMotionEndsWhereItFadesTo() {
        val faded = settle(
            TabletDp, SheetDetent.Full, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), "tablet-full",
            alignment = OverlayAlignment.End,
        )
        val moved = settle(
            TabletDp, SheetDetent.Full, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), "tablet-full-moving",
            alignment = OverlayAlignment.End, reduceMotion = false,
        )
        assertEquals(faded.status, moved.status)
        assertEquals(faded.buttons, moved.buttons)
    }

    /** A sheet resting with the row only part-way off the top still sends its controls all the way. */
    @Test
    fun partWayOffTheTopTheyStillGoAllTheWay() {
        val near = settle(PhoneDp, SheetDetent.height("near", NearDp.dp), FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, "phone-near")
        assertTrue(near.status.bottom <= near.header.top, "the status stopped part-way: ${near.status} over ${near.header}")
        val foot = HeightDp * D - GestureDp * D
        assertTrue(near.buttons.bottom >= foot - 40 * D, "the buttons stopped part-way: ${near.buttons}")
    }

    /**
     * The move is timed, not read off the sheet: a sheet that reaches the top
     * at once, as a fling nearly does, still has its buttons travel up from
     * the foot over many frames, where they used to jump there in one. And the
     * room the sheet makes only ever grows on the way, so its header goes one
     * way, down, and never shakes.
     */
    @Test
    fun aSheetThatArrivesAtOnceStillMovesItsControlsOverTime() {
        val b = Bounds()
        val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                    initialDetent = SheetDetent.Half,
                )
                LaunchedEffect(Unit) { state.snapTo(SheetDetent.Full) }
                Sheet(state, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, b, SheetPresentation.Edge, OverlayAlignment.Centre)
            }
        }
        val buttons = mutableListOf<Float>()
        val headers = mutableListOf<Float>()
        scene.use {
            repeat(60) { _ ->
                it.frame()
                buttons += b.buttons.top
                headers += b.header.top
            }
        }
        val first = buttons.first()
        val last = buttons.last()
        val between = buttons.filter { it != first && it != last }.distinct()
        assertTrue(between.size >= 8, "the buttons got to the foot in ${between.size + 1} frames: $buttons")
        val start = headers.indexOfFirst { it != headers.first() }.coerceAtLeast(1)
        val steps = headers.drop(start - 1).zipWithNext { a, c -> c - a }
        assertTrue(steps.all { it >= -0.5f }, "the header went back up as the controls came in: $headers")
    }

    /**
     * A sheet sized to its content that lands near the top, as the demo's stop
     * board does, lands once and then makes the room: its content comes down
     * and never goes back up. The room is part of the sheet's height, so it
     * moves where the sheet rests; made while the sheet was still landing, it
     * restarted the landing every frame and the sheet bounced at the top, and
     * on the first frame of the move the sheet was placed where it rested
     * before, a jump down and back.
     */
    @Test
    fun aSheetSizedToItsContentLandsOnceAndThenMakesRoom() {
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            for (contentDp in listOf(780, 790, 800)) {
                var top = Float.NaN
                var sheet: SheetState? = null
                val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
                    OverlayHost(Modifier.fillMaxSize()) {
                        val state = rememberSheetState(
                            detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Half, SheetDetent.Expanded),
                            initialDetent = SheetDetent.Hidden,
                        )
                        sheet = state
                        LaunchedEffect(Unit) { state.animateTo(SheetDetent.Expanded) }
                        BottomSheet(
                            state = state,
                            presentation = presentation,
                            windowInsets = WindowInsets(0.dp),
                            floatingControls = {
                                Box(Modifier.size(96.dp, 40.dp).atFullHeight(FloatingControlPlacement.Top).probeColour())
                                Spacer(Modifier.weight(1f))
                                Box(Modifier.size(88.dp, 40.dp).atFullHeight(FloatingControlPlacement.Top).probeColour())
                            },
                        ) { _ ->
                            Box(Modifier.size(PhoneDp.dp, contentDp.dp).into { top = it.top })
                        }
                    }
                }
                val tops = mutableListOf<Float>()
                // Where the content starts against where the sheet does: the
                // handle, and then whatever room the controls have made. An edge
                // sheet's only: a floating one's top is not its offset until
                // it has become an edge sheet at the top.
                val roomWhileLanding = mutableListOf<Float>()
                var handle = Float.NaN
                scene.use {
                    repeat(120) { _ ->
                        it.frame()
                        tops += top
                        val s = sheet!!
                        val below = top - s.offset
                        if (presentation == SheetPresentation.Edge && s.isMoving && top > 0f) {
                            if (handle.isNaN()) handle = below
                            roomWhileLanding += below - handle
                        }
                    }
                }
                assertTrue(
                    roomWhileLanding.all { kotlin.math.abs(it) < 1f },
                    "$presentation, ${contentDp}dp: the room was made while the sheet was still landing: $roomWhileLanding",
                )
                // The landing's lowest point, from the frames that placed it: a
                // floating sheet's first frame reads nothing yet.
                val placed = tops.map { if (it > 0f) it else Float.MAX_VALUE }
                val landed = placed.indexOf(placed.min())
                val after = tops.drop(landed)
                val back = after.zipWithNext().firstOrNull { (a, b) -> b < a - 0.5f }
                assertTrue(
                    back == null,
                    "$presentation, ${contentDp}dp: the content went back up after the sheet landed, $back, in $tops",
                )
                assertTrue(after.last() > after.first(), "$presentation, ${contentDp}dp: no room was made: $tops")
            }
        }
    }

    @Test
    fun besideGoesOutOfTheSideOfANarrowSheet() {
        val b = settle(
            TabletDp, SheetDetent.Full, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), "tablet-full",
            alignment = OverlayAlignment.End,
        )
        // An end-aligned sheet leaves the page on its left: the controls stand there.
        assertTrue(b.buttons.right < b.header.left, "the buttons aren't beside the sheet: ${b.buttons}, sheet from ${b.header.left}")
        assertTrue(b.status.right < b.header.left, "the status isn't beside the sheet: ${b.status}")
    }

    @Test
    fun besideOnAPhoneIsItsOtherwise() {
        val b = settle(PhoneDp, SheetDetent.Full, FloatingControlPlacement.beside(FloatingControlPlacement.Top), FloatingControlPlacement.beside(), "phone-beside")
        assertTrue(b.status.bottom <= b.header.top, "beside(otherwise = Top) on a phone didn't go into the top: ${b.status}")
        val foot = HeightDp * D - GestureDp * D
        assertTrue(b.buttons.bottom >= foot - 40 * D, "beside() on a phone didn't go to the foot: ${b.buttons}")
    }

    /**
     * A control is moved, not drawn again, so it is tapped where it is drawn:
     * into the top of the sheet and at its foot, well outside the row that
     * laid it out, and beside the sheet. The copy drawn as one leaves the top
     * is only a picture, so a tap there does nothing.
     */
    @Test
    fun aMovedControlIsTappedWhereItIsDrawn() {
        settle(PhoneDp, SheetDetent.Full, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, "phone-tap") { scene, b ->
            scene.tap(b.status.center)
            scene.frames(4)
            scene.tap(b.buttons.centerRight - androidx.compose.ui.geometry.Offset(20f * D, 0f))
            scene.frames(4)
            assertEquals(listOf("status", "second"), b.taps, "the moved controls didn't answer a tap where they're drawn")
        }
        settle(
            TabletDp, SheetDetent.Full, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), "tablet-tap",
            alignment = OverlayAlignment.End,
        ) { scene, b ->
            scene.tap(b.status.center)
            scene.frames(4)
            assertEquals(listOf("status"), b.taps, "a control beside the sheet didn't answer a tap")
        }
    }

    private companion object {
        const val D = 2
        const val PhoneDp = 390
        const val TabletDp = 1024
        const val HeightDp = 844
        const val StatusDp = 40
        const val GestureDp = 24
        // The sheet's top a little under the status bar: the row part-way off.
        const val NearDp = HeightDp - StatusDp - 30
    }
}
