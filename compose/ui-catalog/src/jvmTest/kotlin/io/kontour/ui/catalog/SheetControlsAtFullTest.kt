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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import io.kontour.ui.sheet.ControlGroup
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
        var first = Rect.Zero
        var second = Rect.Zero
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
        windowInsets: WindowInsets = WindowInsets(top = StatusDp.dp, bottom = GestureDp.dp),
        group: Boolean = false,
    ) {
        BottomSheet(
            state = state,
            presentation = presentation,
            alignment = alignment,
            windowInsets = windowInsets,
            floatingControls = {
                Box(
                    Modifier.size(96.dp, 40.dp).atFullHeight(status).into { bounds.status = it }
                        .clickable { bounds.taps += "status" }.probeColour()
                )
                Spacer(Modifier.weight(1f))
                if (group) {
                    // Each button with its own placement.
                    ControlGroup(
                        Modifier.into { bounds.buttons = it },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier.size(40.dp).atFullHeight(buttons).into { bounds.first = it }
                                .clickable { bounds.taps += "first" }.probeColour()
                        )
                        Box(
                            Modifier.size(40.dp).atFullHeight(buttons).into { bounds.second = it }
                                .clickable { bounds.taps += "second" }.probeColour()
                        )
                    }
                } else {
                    Row(
                        Modifier.atFullHeight(buttons).into { bounds.buttons = it },
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(40.dp).into { bounds.first = it }.clickable { bounds.taps += "first" }.probeColour())
                        Box(Modifier.size(40.dp).into { bounds.second = it }.clickable { bounds.taps += "second" }.probeColour())
                    }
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
     * The controls move with the sheet and stop when it does. Timed for most
     * of 0.5.14, they went on moving after the sheet had stopped, which read
     * on a phone as the controls arriving late. Over the last of the sheet's
     * way they go with its curve, a frame at a time rather than at once, and
     * the header goes up with the sheet and then down by the status bar's
     * inset only, once, without shaking. The status heads for where its place
     * will be when the sheet stops, so it never dips below it on the way.
     */
    @Test
    fun theControlsMoveWithTheSheetAndStopWhenItDoes() {
        // With a status bar, whose inset pushes the status's place down as the
        // sheet rises, and without one, as in a card, where nothing does.
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            for (status in listOf(StatusDp, 0)) {
                controlsMoveWithTheSheet(presentation, WindowInsets(top = status.dp, bottom = GestureDp.dp), "$presentation, ${status}dp status bar")
            }
        }
    }

    private fun controlsMoveWithTheSheet(presentation: SheetPresentation, insets: WindowInsets, case: String) {
        val b = Bounds()
        var sheet: SheetState? = null
        val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                    initialDetent = SheetDetent.Half,
                )
                sheet = state
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300)
                    state.animateTo(SheetDetent.Full)
                }
                Sheet(state, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, b, presentation, OverlayAlignment.Centre, insets)
            }
        }
        val offsets = mutableListOf<Float>()
        val buttons = mutableListOf<Float>()
        val statuses = mutableListOf<Float>()
        val headers = mutableListOf<Float>()
        scene.use {
            it.frames(10)
            repeat(90) { _ ->
                it.frame()
                offsets += sheet!!.offset
                buttons += b.buttons.top
                statuses += b.status.top
                headers += b.header.top
            }
        }
        val stopped = offsets.indexOfLast { o -> kotlin.math.abs(o - offsets.last()) >= 0.5f } + 1
        assertTrue(stopped in 1 until 80, "$case: the sheet never got to the top and stopped: $offsets")
        for ((name, seen) in listOf("buttons" to buttons, "status" to statuses, "header" to headers)) {
            assertTrue(seen.drop(stopped).distinct().size == 1, "$case: the $name went on moving after the sheet stopped at frame $stopped: $seen")
        }
        // From the top of the window, the status only goes down into its
        // place, never past it: it went below its place while the sheet was
        // still rising, heading for under the sheet's top as it was then.
        val fromTop = statuses.drop(statuses.indexOf(statuses.min()))
        assertTrue(
            fromTop.zipWithNext().all { (x, y) -> y >= x - 0.5f } && fromTop.all { it <= statuses.last() + 0.5f },
            "$case: the status went below its place and came back up: $statuses",
        )
        val between = buttons.filter { it != buttons.first() && it != buttons.last() }.distinct()
        assertTrue(between.size >= 2, "$case: the buttons jumped to the foot rather than moving with the sheet: $buttons")
        val ways = headers.zipWithNext { x, y -> y - x }.filter { d -> kotlin.math.abs(d) >= 0.5f }.map { it > 0f }
        assertTrue(ways.zipWithNext().count { (x, y) -> x != y } <= 1, "$case: the header shook as the sheet rose: $headers")
    }

    /**
     * A sheet sized to its content that lands near the top, as the demo's stop
     * board does, lands and makes the room in one movement: its content only
     * goes up, and the room is there when it stops. The room is part of the
     * sheet's height; counted in its detents as it grew, it moved where the
     * sheet was landing, and an animation follows a moved detent a frame late:
     * the content jumped down and back as the sheet landed, which on a phone
     * read as a bounce. The detents count all of it from the start. See
     * `SheetState.measured`.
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
     * A finger holding the sheet just short of its top holds it there, and
     * everything on it: the controls are part-way in, as far as the sheet is.
     * A room made on a timer under the finger carried the sheet the last
     * stretch up on its own, a snap. Let go, the sheet settles, the room comes
     * as it does, and the content stops when the sheet does.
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
                val offsets = mutableListOf<Float>()
                val tops = mutableListOf<Float>()
                repeat(120) { _ -> it.frame(); offsets += state.offset; tops += top }
                val stopped = offsets.indexOfLast { o -> kotlin.math.abs(o - offsets.last()) >= 0.5f } + 1
                assertTrue(offsets.last() < 1f, "$presentation: the sheet didn't settle at its top: $offsets")
                assertTrue(tops.drop(stopped).distinct().size == 1, "$presentation: the content went on moving after the sheet stopped at frame $stopped: $tops")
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
     * grows and shrinks with the sheet; over the row's height the room takes
     * up what the sheet's edge moves, so the content stands still there while
     * the edge follows the finger. Before the room followed the sheet, it threw
     * the content back up by the whole room as the finger went down, and a
     * finger resting near that point saw the sheet bounce.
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
                // Two frames a step, slowly through the stretch above the top
                // and the room's span, and on far enough to see it follow.
                fun slowly(step: Float, way: String) {
                    val seen = mutableListOf(top)
                    repeat(180) { _ -> y += step; it.move(Offset(x, y)); it.frame(); it.frame(); seen += top }
                    assertTrue(against(seen, down = step > 0f) <= Drift, "$presentation: the content went against a finger going $way: $seen")
                    assertTrue(kotlin.math.abs(seen.last() - seen.first()) > 200f, "$presentation: the content didn't follow the finger $way: $seen")
                }
                slowly(3f, "down")
                slowly(-3f, "up")
                it.release(Offset(x, y))
            }
        }
    }

    @Test
    fun aSheetSizedToItsContentLandsInOneMovement() {
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            for (contentDp in listOf(780, 790, 800)) {
                var top = Float.NaN
                var status = Rect.Zero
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
                                Box(Modifier.size(96.dp, 40.dp).atFullHeight(FloatingControlPlacement.Top).into { status = it }.probeColour())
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
                // Only up. A frame placed late is a step down and back.
                val placed = tops.filter { it > 0f }
                assertTrue(against(placed, down = false) <= Drift, "$presentation, ${contentDp}dp: the content went back down as the sheet landed: $placed")
                assertTrue(status.bottom <= top, "$presentation, ${contentDp}dp: no room was made: $status over the content at $top")
            }
        }
    }

    /**
     * Down the side as a belt leaves them: the one nearest the side goes
     * first and ends at the foot, so the one furthest from it is on top. To
     * the sheet's right that is the row's start on top, and to its left the
     * row's end. In the row's reading order on both sides until late in
     * 0.5.14, which a belt round the corner can't keep on the left.
     */
    @Test
    fun besideStacksTheFurthestFromTheSideOnTop() {
        for (alignment in listOf(OverlayAlignment.Start, OverlayAlignment.End)) {
            val b = settle(
                TabletDp, SheetDetent.Full, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), "tablet-order-$alignment",
                alignment = alignment,
            )
            val (upper, lower) = if (alignment == OverlayAlignment.Start) b.status to b.buttons else b.buttons to b.status
            assertTrue(upper.bottom <= lower.top, "$alignment: the one furthest from the side isn't at the top of the stack: $upper over $lower")
        }
    }

    /**
     * A sheet that gets to the top at once, as a quick throw nearly does,
     * leaves its `beside` controls at the top of the safe area while they go
     * to the side: never above it. They rode the sheet's edge off the screen
     * until their timed move began, and came back in from above.
     */
    @Test
    fun besideNeverGoesAboveTheSafeArea() {
        val b = Bounds()
        val scene = Scene(width = TabletDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                    initialDetent = SheetDetent.Half,
                )
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300)
                    state.snapTo(SheetDetent.Full)
                }
                Sheet(
                    state, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), b,
                    SheetPresentation.Edge, OverlayAlignment.End,
                )
            }
        }
        val tops = mutableListOf<Float>()
        scene.use {
            it.frames(10)
            repeat(60) { _ -> it.frame(); tops += minOf(b.status.top, b.buttons.top) }
        }
        // And a little short of it, so it doesn't touch the edge as it turns.
        val safe = (StatusDp + 4) * D
        assertTrue(tops.all { it >= safe - 0.5f }, "a control beside the sheet went above the safe area and its gap: $tops")
    }

    /**
     * Split, the status into the top and the buttons beside: the two land
     * together, because both go with the sheet. `beside` was timed and
     * started as the row left the top, so the status had landed before the
     * buttons had got going.
     */
    @Test
    fun besideLandsWithATopControlBesideIt() {
        val b = Bounds()
        val scene = Scene(width = TabletDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                    initialDetent = SheetDetent.Half,
                )
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(300)
                    state.animateTo(SheetDetent.Full)
                }
                Sheet(
                    state, FloatingControlPlacement.Top, FloatingControlPlacement.beside(), b,
                    SheetPresentation.Edge, OverlayAlignment.End,
                )
            }
        }
        val status = mutableListOf<Rect>()
        val buttons = mutableListOf<Rect>()
        scene.use {
            it.frames(10)
            repeat(120) { _ -> it.frame(); status += b.status; buttons += b.buttons }
        }
        fun landed(seen: List<Rect>) = seen.indexOfLast { it != seen.last() } + 1
        val statusLanded = landed(status)
        val buttonsLanded = landed(buttons)
        assertTrue(statusLanded > 0 && buttonsLanded > 0, "nothing moved: status $statusLanded, buttons $buttonsLanded")
        assertTrue(
            kotlin.math.abs(statusLanded - buttonsLanded) <= 2,
            "the status landed at frame $statusLanded and the buttons beside it at $buttonsLanded",
        )
    }

    /**
     * Every control going beside starts at once and goes as a belt: along
     * the row's line, round the corner and down the sheet's edge, and none is
     * ever over another, a `ControlGroup`'s buttons each on their own
     * included. Across together and then down together until late in 0.5.14,
     * they piled up in the corner on the way; before that, one after another
     * the wrong way round, they crossed; and for a day they cut the corner.
     */
    @Test
    fun besideGoesAsABeltWithoutOverlapping() {
        for (group in listOf(false, true)) for (alignment in listOf(OverlayAlignment.Start, OverlayAlignment.End)) {
            val case = "$alignment${if (group) ", grouped" else ""}"
            val b = Bounds()
            val scene = Scene(width = TabletDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    val state = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                        initialDetent = SheetDetent.Half,
                    )
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(300)
                        state.animateTo(SheetDetent.Full)
                    }
                    Sheet(
                        state, FloatingControlPlacement.beside(), FloatingControlPlacement.beside(), b,
                        SheetPresentation.Edge, alignment, group = group,
                    )
                }
            }
            val seen = mapOf("status" to mutableListOf<Rect>(), "first" to mutableListOf(), "second" to mutableListOf())
            scene.use {
                it.frames(10)
                repeat(120) { _ ->
                    it.frame()
                    seen.getValue("status") += b.status
                    seen.getValue("first") += b.first
                    seen.getValue("second") += b.second
                }
            }
            val names = seen.keys.toList()
            // Never one over another, by more than a rounding.
            for (f in 0 until 120) for (i in names.indices) for (j in i + 1 until names.size) {
                val a = seen.getValue(names[i])[f].deflate(0.5f)
                val c = seen.getValue(names[j])[f].deflate(0.5f)
                assertTrue(!a.overlaps(c), "$case: the ${names[i]} and the ${names[j]} overlap at frame $f: $a and $c")
            }
            // All at once.
            val starts = names.map { n -> seen.getValue(n).let { r -> r.indexOfFirst { kotlin.math.abs(it.left - r.first().left) > 0.5f } } }
            assertTrue(starts.all { it > 0 }, "$case: something didn't move: $starts")
            assertTrue(starts.max() - starts.min() <= 1, "$case: they didn't start together: ${names.zip(starts)}")
            // Each on an L: none of the way down before all of the way across.
            for (n in names) {
                val r = seen.getValue(n)
                val from = r.indexOfFirst { kotlin.math.abs(it.left - r.first().left) > 0.5f } - 1
                val start = r[from]
                val end = r.last()
                for (f in from until r.size) {
                    val across = kotlin.math.abs(r[f].left - end.left) <= 0.5f
                    val down = kotlin.math.abs(r[f].top - start.top) > 0.5f
                    assertTrue(across || !down, "$case: the $n went down before it was across, at frame $f: ${r[f]}, from $start to $end")
                }
            }
            if (group) {
                assertTrue(
                    seen.getValue("first").last().bottom <= seen.getValue("second").last().top ||
                        seen.getValue("second").last().bottom <= seen.getValue("first").last().top,
                    "$case: a group's buttons don't stand one under another: ${seen.getValue("first").last()} and ${seen.getValue("second").last()}",
                )
            }
        }
    }

    /**
     * A `ControlGroup`'s buttons, each given `Bottom`, go to the foot side by
     * side, just as the `Row` they would otherwise be in does.
     */
    @Test
    fun aGroupsButtonsGoTogetherAtTheFoot() {
        val b = Bounds()
        val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat(), reduceMotion = true) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                    initialDetent = SheetDetent.Hidden,
                )
                LaunchedEffect(Unit) { state.animateTo(SheetDetent.Full) }
                Sheet(
                    state, FloatingControlPlacement.Top, FloatingControlPlacement.Bottom, b,
                    SheetPresentation.Edge, OverlayAlignment.Centre, group = true,
                )
            }
        }
        scene.use { it.frames(90) }
        assertEquals(b.first.top, b.second.top, "the group's buttons aren't side by side: ${b.first} and ${b.second}")
        assertEquals(8f * D, b.second.left - b.first.right, 0.5f, "the group's buttons aren't their gap apart: ${b.first} and ${b.second}")
        val foot = HeightDp * D - GestureDp * D
        assertTrue(b.first.bottom >= foot - 40 * D, "the group's buttons didn't go to the foot: ${b.first}")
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

    /**
     * A row that is empty as the sheet opens, filled while it rests at Half,
     * and only then raised: the content still moves down by the room, and a
     * finger drawing it down from the top moves it the way the finger goes.
     *
     * The order Anyways' trip sheet does it in: its status and actions arrive
     * with the page, after the sheet is up. On a Pixel, about one open in two,
     * the spacer under the handle was measured only as the sheet opened and
     * never again. The status went into the top of the sheet and sat over the
     * header, and a drag down from the top was thrown back to it on every
     * other frame. It never failed here, where the room's reads are always
     * noticed. The room now has each layout that takes it measured again as
     * it moves (`FloatingControlsRoom.keepFollowersCurrent`), and this holds
     * the case in place. Reported for 0.5.15.
     */
    @Test
    fun aRowFilledWhileTheSheetRestsStillMakesItsRoom() {
        val b = Bounds()
        var shown by mutableStateOf(false)
        var up by mutableStateOf(false)
        var sheet: SheetState? = null
        val scene = Scene(width = PhoneDp * D, height = HeightDp * D, density = D.toFloat()) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Hidden, SheetDetent.peek(96.dp), SheetDetent.Half, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Hidden,
                )
                sheet = state
                LaunchedEffect(state) { state.animateTo(SheetDetent.Half) }
                LaunchedEffect(up) { if (up) state.animateTo(SheetDetent.Expanded) }
                BottomSheet(
                    state = state,
                    windowInsets = WindowInsets(top = StatusDp.dp, bottom = GestureDp.dp),
                    floatingControls = {
                        Row(Modifier.weight(1f).atFullHeight(FloatingControlPlacement.Top)) {
                            if (shown) Box(Modifier.size(140.dp, 28.dp).probeColour().into { b.status = it })
                        }
                    },
                ) { _ ->
                    LazyColumn(state = rememberLazyListState()) {
                        item { Box(Modifier.size(PhoneDp.dp, 64.dp).sheetPeekAnchor().into { b.header = it }) }
                        items(40) { ListItem { +"Stop ${it + 1}" } }
                    }
                }
            }
        }
        scene.use {
            it.frames(60)
            shown = true
            it.frames(30)
            up = true
            it.frames(90)
            val state = sheet!!
            assertTrue(state.offset < 1f, "the sheet didn't reach its top: ${state.offset}")
            assertTrue(
                b.status.bottom <= b.header.top,
                "the content didn't move down for the status that came while the sheet rested: status ${b.status}, header ${b.header}",
            )
            // Drawn down from the header, slowly, and held.
            val x = PhoneDp * D / 2f
            var y = b.header.center.y
            it.press(Offset(x, y))
            it.frame()
            val seen = mutableListOf<Float>()
            repeat(75) { _ ->
                y += 4f
                it.move(Offset(x, y))
                it.frame()
                seen += state.offset
            }
            it.frames(10)
            assertTrue(state.offset > 150f, "the sheet didn't follow the finger down: ${state.offset}")
            assertTrue(against(seen, down = true) <= Drift, "the sheet was thrown back up as the finger drew it down: $seen")
            it.release(Offset(x, y))
        }
    }

    /** How far [seen] went the other way from [down], in all. */
    private fun against(seen: List<Float>, down: Boolean): Float =
        seen.zipWithNext { a, b -> b - a }.filter { d -> if (down) d < 0f else d > 0f }.sumOf { d -> kotlin.math.abs(d).toDouble() }.toFloat()

    private companion object {
        /**
         * What the content may give back to a floating sheet: its margin goes
         * as it nears the top, which moves where it is drawn a little against
         * the offset the controls' room follows. Two or three pixels, in all.
         */
        const val Drift = 4f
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
