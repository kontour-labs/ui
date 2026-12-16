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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
import io.kontour.ui.sheet.sheetPeekAnchor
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
     * board does, lands and makes the room in one movement: its content goes
     * up, and then only down. The room is part of the sheet's height, so it
     * moves where the sheet is landing, and an animation follows a moved
     * detent a frame late: the content jumped down and back as the sheet
     * landed, which on a phone read as a bounce. See `SheetState.measured`.
     */
    /**
     * A control going round to the foot fades in as it comes up: drawn over
     * white, the blue it is drawn in is paler on the way than where it stops.
     * The fade was written for 0.5.14 and never drawn, because the control's
     * drawing was never done again after the first frame. See `FullHeightNode`.
     */
    @Test
    fun aControlGoingRoundToTheFootFadesIn() {
        val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                    initialDetent = SheetDetent.Half,
                )
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300)
                    state.animateTo(SheetDetent.Full)
                }
                BottomSheet(
                    state = state,
                    presentation = SheetPresentation.Edge,
                    windowInsets = WindowInsets(0.dp),
                    floatingControls = {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(88.dp, 40.dp).atFullHeight(FloatingControlPlacement.Bottom).background(Color.Blue))
                    },
                ) { _ -> Box(Modifier.fillMaxSize().background(Color.White)) }
            }
        }
        // How pale the control's middle is, in the lower half, frame by frame.
        val x = PhoneDp * D - 60
        val pale = mutableListOf<Int>()
        scene.use {
            it.frames(10)
            repeat(60) { _ ->
                val img = it.frame()
                val ys = (img.height / 2 until img.height).filter { y -> (img.getRGB(x, y) and 0xff) > 0xf0 && (img.getRGB(x, y) shr 16 and 0xff) < 0xf0 }
                if (ys.isNotEmpty()) pale += img.getRGB(x, (ys.first() + ys.last()) / 2) shr 16 and 0xff
            }
        }
        assertTrue(pale.isNotEmpty(), "the control never reached the foot")
        assertTrue(pale.last() < 0x10, "the control didn't end up solid: $pale")
        assertTrue(pale.max() > 0x40, "the control came up from the foot without fading in: $pale")
    }

    /**
     * A finger holding the sheet just short of its top holds it there: the
     * controls have reached the top of the window, but their room waits for
     * the finger to let go. Made under the finger, it carried the sheet the
     * last stretch up on its own, a snap. Let go, the sheet settles and the
     * room comes as it does.
     */
    @Test
    fun aSheetHeldShortOfItsTopStaysWhereTheFingerHasIt() {
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            var top = Float.NaN
            var sheet: SheetState? = null
            val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    val state = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Half, SheetDetent.Expanded),
                        initialDetent = SheetDetent.Half,
                    )
                    sheet = state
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
                        Box(Modifier.size(PhoneDp.dp, 790.dp).into { top = it.top })
                    }
                }
            }
            scene.use {
                it.frames(60)
                val state = sheet!!
                val x = PhoneDp * D / 2f
                var y = HeightDp * D / 2f + 100f
                it.press(Offset(x, y))
                it.frame()
                // Up until the sheet is a little short of where it stops.
                while (state.offset > 80f) { y -= 3f; it.move(Offset(x, y)); it.frame() }
                val held = top
                val seen = mutableListOf<Float>()
                repeat(40) { _ -> it.frame(); seen += top }
                assertTrue(seen.all { t -> kotlin.math.abs(t - held) < 0.5f }, "$presentation: the sheet moved under a still finger: $held, $seen")
                it.release(Offset(x, y))
                it.frames(120)
                // The sheet settles up to its top, so without the room the
                // content would end higher than it was held.
                assertTrue(top > held + 5f, "$presentation: no room was made once the sheet was let go: $held, $top")
            }
        }
    }

    /**
     * Let go short of its top, a sheet whose peek is its header settles up at
     * once while the controls' room comes in. The room pushed the header down
     * and moved the peek with it every frame, which rebuilt the anchors every
     * frame, and Foundation starts a running animation again on each new set:
     * the sheet stood where it was let go until the room was made, then went
     * up the rest of the way, taking the content back up after it had been
     * pushed down. See `SheetState.measuredTopRoom`.
     */
    @Test
    fun aSheetLetGoShortOfItsTopSettlesAsTheRoomComes() {
        var sheet: SheetState? = null
        val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Half, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Half,
                )
                sheet = state
                BottomSheet(
                    state = state,
                    windowInsets = WindowInsets(0.dp),
                    floatingControls = {
                        Box(Modifier.size(96.dp, 40.dp).atFullHeight(FloatingControlPlacement.Top).probeColour())
                        Spacer(Modifier.weight(1f))
                    },
                ) { _ ->
                    androidx.compose.foundation.layout.Column {
                        Box(Modifier.size(PhoneDp.dp, 64.dp).sheetPeekAnchor())
                        Box(Modifier.size(PhoneDp.dp, 1200.dp))
                    }
                }
            }
        }
        scene.use {
            it.frames(60)
            val state = sheet!!
            val x = PhoneDp * D / 2f
            var y = HeightDp * D / 2f + 100f
            it.press(Offset(x, y))
            it.frame()
            // Short of the top, past where the controls reach the window's.
            while (state.offset > 80f) { y -= 3f; it.move(Offset(x, y)); it.frame() }
            it.frames(20)
            val letGo = state.offset
            it.release(Offset(x, y))
            val after = (1..8).map { _ -> it.frame(); state.offset }
            assertTrue(after.last() < letGo - 20f, "the sheet waited for the room before settling: $letGo, $after")
            it.frames(120)
            assertTrue(state.offset < 1f, "the sheet didn't settle at its top: ${state.offset}")
        }
    }

    /**
     * A finger drawing the sheet slowly down from the top, and back up, keeps
     * hold of the content: it moves the way the finger does, never the other
     * way. The controls leave and come back as it goes, and the room they make
     * is part of the sheet; left to itself it threw the content back up by the
     * whole room as the finger went down, and on a phone a finger resting
     * near that point saw the sheet bounce. See `SheetState.measured`.
     */
    @Test
    fun aFingerKeepsHoldOfTheContentAsTheRoomComesAndGoes() {
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            var top = Float.NaN
            val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    val state = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Half, SheetDetent.Expanded),
                        initialDetent = SheetDetent.Half,
                    )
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
                        Box(Modifier.size(PhoneDp.dp, 790.dp).into { top = it.top })
                    }
                }
            }
            scene.use {
                it.frames(60)
                val x = PhoneDp * D / 2f
                var y = HeightDp * D / 2f + 100f
                it.press(Offset(x, y))
                it.frame()
                repeat(60) { _ -> y -= 18f; it.move(Offset(x, y)); it.frame() }
                it.frames(20)
                // Two frames a step, slow enough for the room to move under it.
                // Going up, the sheet reaches the top before the room is all
                // made, and what is left comes down into the content: one turn,
                // at the stop. Going down there is nothing to make.
                fun slowly(step: Float, way: String, turns: Int) {
                    val seen = mutableListOf(top)
                    repeat(120) { _ -> y += step; it.move(Offset(x, y)); it.frame(); it.frame(); seen += top }
                    val ways = seen.zipWithNext { a, b -> b - a }.filter { d -> kotlin.math.abs(d) >= 0.5f }.map { d -> d > 0f }
                    val turned = ways.zipWithNext().count { (a, b) -> a != b }
                    assertTrue(turned <= turns, "$presentation: the content went back and forth under a finger going $way: $seen")
                    assertTrue(kotlin.math.abs(seen.last() - seen.first()) > 200f, "$presentation: the content didn't follow the finger $way: $seen")
                }
                slowly(3f, "down", turns = 0)
                slowly(-3f, "up", turns = 1)
                it.release(Offset(x, y))
            }
        }
    }

    @Test
    fun aSheetSizedToItsContentLandsOnceAndThenMakesRoom() {
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            for (contentDp in listOf(780, 790, 800)) {
                var top = Float.NaN
                val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
                    OverlayHost(Modifier.fillMaxSize()) {
                        val state = rememberSheetState(
                            detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Half, SheetDetent.Expanded),
                            initialDetent = SheetDetent.Hidden,
                        )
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
                scene.use { repeat(120) { _ -> it.frame(); tops += top } }
                // Up as the sheet lands, then down as the room is made: one
                // turn. A frame placed late is a turn and a turn back.
                val placed = tops.filter { it > 0f }
                val ways = placed.zipWithNext { a, b -> b - a }.filter { kotlin.math.abs(it) >= 0.5f }.map { it > 0f }
                val turns = ways.zipWithNext().count { (a, b) -> a != b }
                assertTrue(turns <= 1, "$presentation, ${contentDp}dp: the content went back and forth as the sheet landed: $placed")
                val after = placed.drop(placed.indexOf(placed.min()))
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
