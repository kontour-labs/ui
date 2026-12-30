package io.kontour.ui.catalog

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import io.kontour.ui.components.datetime.WheelPicker
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.components.text.TextField
import io.kontour.ui.input.InputModality
import io.kontour.ui.input.LocalInputModality
import io.kontour.ui.motion.LocalScrollFeel
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.motion.ScrollFeel
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.rememberSheetState
import java.awt.image.BufferedImage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A sheet on a desk: the wheel moves it a detent at a time and then scrolls what
 * is in it, and its scrollbar is the length of what the sheet shows.
 *
 * Reported from a desktop, verbatim: *"if you have scrollable content in a sheet
 * and the sheet is half-height, then 2 things happen: 1. scrolling on desktop
 * will make the sheet full height. i don't want that, i want it to just scroll
 * 2. the scrollbar just stays at full height for some reason"*.
 *
 * The first was how a wheel worked until 0.6.0, and still does with
 * `scrollExpands` off. The owner changed it, 2026-12-23: *"if there's scrolling
 * content within a sheet, it'll scroll that instead of expanding or collapsing
 * the sheet"*. See `sheetWheel`. The second is the content's own height: a sheet's content is measured as tall
 * as the window at every detent and the sheet slides it down, so at `Half` the
 * scroller's lower half hangs below the screen, and its bar with it. The thumb
 * was sized for a viewport twice what can be seen and ran off the bottom of the
 * screen half way down the list.
 *
 * A finger still opens the sheet first, as a phone's does, and a press on the
 * sheet's handle still moves it.
 */
class SheetWheelTest {

    private enum class Content { Lazy, Column }

    private class Run(
        val scene: Scene,
        val state: SheetState,
        val scroll: () -> Float,
        val list: () -> Rect,
        val dismissed: () -> Int,
        val toEnd: () -> Unit,
    )

    private fun sheet(
        content: Content = Content.Lazy,
        direction: LayoutDirection = LayoutDirection.Ltr,
        reduceMotion: Boolean = false,
        ownFling: Boolean = false,
        inPlace: Boolean = false,
        only: SheetDetent? = null,
        body: (@Composable () -> Unit)? = null,
        test: Run.() -> Unit,
    ) {
        lateinit var state: SheetState
        var lazy: LazyListState? = null
        var column: ScrollState? = null
        var list = Rect.Zero
        var dismissed = 0
        var visible by mutableStateOf(true)
        var end by mutableStateOf(false)
        Scene(width = Width, height = Height, density = 2f, reduceMotion = reduceMotion) {
            CompositionLocalProvider(
                LocalInputModality provides InputModality.Mouse,
                LocalLayoutDirection provides direction,
                // A fling of the library's own rather than Compose's, as iOS
                // has by default: see [aWheelThatStopsHandsTheSheetNoFling].
                LocalScrollFeel provides if (ownFling) ScrollFeel() else null,
            ) {
                OverlayHost(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color.White))
                    state = rememberSheetState(
                        detents = only?.let { listOf(SheetDetent.Hidden, it) }
                            ?: listOf(SheetDetent.Hidden, SheetDetent.peek(120.dp), SheetDetent.Half, SheetDetent.Expanded),
                        initialDetent = if (inPlace) SheetDetent.Half else SheetDetent.Hidden,
                    )
                    val held: @Composable () -> Unit = {
                        if (body != null) body() else when (content) {
                            Content.Lazy -> {
                                val scrolled = rememberLazyListState().also { lazy = it }
                                LaunchedEffect(end) { if (end) scrolled.scrollToItem(Rows - 1) }
                                LazyColumn(
                                    Modifier
                                        .fillMaxWidth()
                                        .reportBounds { list = it }
                                        .scrollbar(scrolled, colour = Thumb, alwaysVisible = true),
                                    state = scrolled,
                                    flingBehavior = ScrollDefaults.flingBehavior(),
                                ) {
                                    items(Rows) { Box(Modifier.fillMaxWidth().height(RowDp.dp)) }
                                }
                            }
                            Content.Column -> {
                                val scrolled = rememberScrollState().also { column = it }
                                LaunchedEffect(end) { if (end) scrolled.scrollTo(scrolled.maxValue) }
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .reportBounds { list = it }
                                        .scrollbar(scrolled, colour = Thumb, alwaysVisible = true)
                                        .verticalScroll(scrolled, flingBehavior = ScrollDefaults.flingBehavior()),
                                ) {
                                    repeat(Rows) { Box(Modifier.fillMaxWidth().height(RowDp.dp)) }
                                }
                            }
                        }
                    }
                    if (inPlace) {
                        BottomSheet(state, containerColour = Color.White, scrollExpands = false) { held() }
                    } else {
                        ModalBottomSheet(
                            visible = visible,
                            onDismissRequest = { dismissed++; visible = false },
                            state = state,
                            containerColour = Color.White,
                        ) { held() }
                    }
                }
            }
        }.use { scene ->
            scene.frames(90)
            assertEquals(only ?: SheetDetent.Half, state.currentDetent, "the sheet opened somewhere else, so this measured nothing")
            val scroll = {
                lazy?.let { (it.firstVisibleItemIndex * RowDp * 2 + it.firstVisibleItemScrollOffset).toFloat() }
                    ?: column!!.value.toFloat()
            }
            Run(scene, state, scroll, { list }, { dismissed }, { end = true }).test()
        }
    }

    /** Notches as far apart as a hand turns them, one gesture. */
    private fun Run.wheel(notches: Int, down: Boolean, at: Offset = Offset(Width / 2f, Height - 120f)) = repeat(notches) {
        scene.scroll(at, Offset(0f, if (down) 1f else -1f))
        scene.frames(4)
    }

    /** One notch, and long enough for whatever it did. */
    private fun Run.notch(down: Boolean, at: Offset = Offset(Width / 2f, Height - 60f)) {
        wheel(1, down, at)
        scene.frames(60)
    }

    @Test
    fun aWheelMovesTheSheetADetentAtATimeBeforeItsContent() {
        for (content in Content.entries) sheet(content) {
            notch(down = true)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: a notch down left the sheet at ${state.currentDetent}")
            assertEquals(0f, scroll(), "$content: the notch that opened the sheet scrolled the content too")
            notch(down = true)
            assertTrue(scroll() > 0f, "$content: open as far as it goes, a notch never scrolled the content")
            wheel(6, down = true)
            scene.frames(60)

            // Up, the content goes first, and what brought it to its top lowers nothing.
            wheel(20, down = false)
            scene.frames(60)
            assertEquals(0f, scroll(), "$content: the content never came back to its top")
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: scrolling to the top lowered the sheet to ${state.currentDetent}")
            notch(down = false)
            assertEquals(SheetDetent.Half, state.currentDetent, "$content: a notch up at the top left the sheet at ${state.currentDetent}")
            notch(down = false)
            val lowest = state.currentDetent
            assertTrue(lowest != SheetDetent.Half && lowest != SheetDetent.Hidden, "$content: a second notch up left the sheet at $lowest")
            // Its lowest is as far as a wheel takes it.
            repeat(3) { notch(down = false) }
            assertEquals(lowest, state.currentDetent, "$content: a wheel took the sheet past its lowest")
            assertEquals(0, dismissed(), "$content: a wheel closed the sheet")
        }
    }

    /** Turned without a stop it doesn't stick: open, and then its content. */
    @Test
    fun aWheelTurnedSteadilyOpensTheSheetAndGoesOnIntoItsContent() {
        for (content in Content.entries) sheet(content) {
            wheel(24, down = true)
            scene.frames(60)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: the wheel left the sheet at ${state.currentDetent}")
            assertTrue(scroll() > 0f, "$content: the wheel stuck once the sheet was open")
        }
    }

    /**
     * A trackpad on Android or an iPad pans rather than scrolls, and a pan moves
     * the sheet first as the wheel does.
     *
     * Found in the 0.5.0 review, 2026-10-21: [sheetWheel] listened for scroll
     * events only, and `PanStart`, `PanMove` and `PanEnd` reach the sheet's
     * nested-scroll connection as a finger's drag does.
     */
    @Test
    fun aTrackpadPanMovesTheSheetADetentAtATimeBeforeItsContent() {
        for (content in Content.entries) sheet(content) {
            pan(12, down = true)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: a pan left the sheet at ${state.currentDetent}")
            assertEquals(0f, scroll(), "$content: the pan that opened the sheet scrolled the content too")
            pan(12, down = true)
            assertTrue(scroll() > 0f, "$content: open as far as it goes, a pan never scrolled the content")
            // Back up past the content's top in one pan: the sheet stays.
            pan(60, down = false)
            assertEquals(0f, scroll(), "$content: the pan never brought the content back to its top")
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: a pan to the content's top lowered the sheet to ${state.currentDetent}")
            pan(12, down = false)
            assertEquals(SheetDetent.Half, state.currentDetent, "$content: a pan up at the top left the sheet at ${state.currentDetent}")
            repeat(3) { pan(12, down = false) }
            assertEquals(0, dismissed(), "$content: a pan closed the sheet")
            assertTrue(state.currentDetent != SheetDetent.Hidden, "$content: a pan put the sheet out of sight")
        }
    }

    /** One pan, and the tail a trackpad sends on once the fingers have lifted: one detent. */
    @Test
    fun aFlicksTailMovesNothing() {
        for (reduceMotion in listOf(false, true)) sheet(reduceMotion = reduceMotion) {
            // Down to its lowest first, so that there is somewhere for a second step to go.
            notch(down = false)
            assertTrue(state.currentDetent != SheetDetent.Half, "the sheet never went down")
            val at = Offset(Width / 2f, Height - 60f)
            scene.pan(PointerEventType.PanStart, at)
            var by = 80f
            while (by > 1f) {
                scene.pan(PointerEventType.PanMove, at, Offset(0f, by))
                scene.frame()
                by *= 0.9f
            }
            scene.pan(PointerEventType.PanEnd, at)
            scene.frames(60)
            assertEquals(SheetDetent.Half, state.currentDetent, "one flick took the sheet to ${state.currentDetent}, reduceMotion $reduceMotion")
            assertEquals(0f, scroll(), "one flick scrolled the list as well, reduceMotion $reduceMotion")
        }
    }

    /** With `scrollExpands` off the content scrolls where it is, and a wheel turned up at its top lowers the sheet, never out of sight. */
    @Test
    fun aWheelScrollsInPlaceWhereTheListDoes() {
        for (content in Content.entries) sheet(content, inPlace = true) {
            val top = state.offset
            wheel(3, down = true)
            assertTrue(scroll() > 0f, "$content: three notches of the wheel never scrolled the content")
            assertEquals(top, state.offset, 0.5f, "$content: the wheel moved the sheet from $top to ${state.offset}")
            wheel(12, down = false)
            scene.frames(60)
            assertEquals(0f, scroll(), "$content: the content never came back to its top")
            assertEquals(top, state.offset, 0.5f, "$content: scrolling back to the top moved the sheet from $top to ${state.offset}")
            notch(down = false)
            assertTrue(state.offset > top, "$content: a notch up at the top left the sheet at ${state.offset}")
            repeat(4) { notch(down = false) }
            assertEquals(0, dismissed(), "$content: a wheel closed the sheet")
            assertTrue(state.currentDetent != SheetDetent.Hidden, "$content: a wheel put the sheet out of sight")
        }
    }

    /** At one size only there is nothing to move, and its content scrolls as any does. */
    @Test
    fun aSheetWithOneDetentIsAnOrdinaryScroller() {
        for (content in Content.entries) sheet(content, only = SheetDetent.Half) {
            val top = state.offset
            wheel(3, down = true)
            assertTrue(scroll() > 0f, "$content: the wheel never scrolled the content")
            wheel(12, down = false)
            scene.frames(60)
            assertEquals(0f, scroll(), "$content: the content never came back to its top")
            assertEquals(top, state.offset, 0.5f, "$content: the wheel moved the sheet from $top to ${state.offset}")
        }
    }

    /** A drum turns, both kinds of it, and so does a field of several lines. */
    @Test
    fun whatTurnsByAWheelItselfKeepsIt() {
        for (infinite in listOf(false, true)) {
            var chosen = 3
            sheet(body = {
                var index by remember { mutableStateOf(3) }
                WheelPicker(
                    items = List(12) { "Platform $it" },
                    selectedIndex = index,
                    onSelectedIndexChange = { index = it; chosen = it },
                    itemLabel = { it },
                    infinite = infinite,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(Modifier.fillMaxSize())
            }) {
                val top = state.offset
                val at = Offset(Width / 2f, state.offset + 160f)
                wheel(3, down = true, at = at)
                scene.frames(60)
                assertTrue(chosen != 3, "infinite $infinite: the wheel never turned the drum")
                assertEquals(top, state.offset, 0.5f, "infinite $infinite: turning the drum moved the sheet to ${state.offset}")
            }
        }
        val words = TextFieldState("Platform 2\n".repeat(40))
        sheet(body = {
            TextField(words, label = "Notes", lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4))
            Box(Modifier.fillMaxSize())
        }) {
            val top = state.offset
            wheel(2, down = true, at = Offset(Width / 2f, state.offset + 180f))
            scene.frames(60)
            assertEquals(top, state.offset, 0.5f, "a wheel over a long field moved the sheet to ${state.offset}")
        }
    }

    /** A map has the wheel and says nothing of it to the sheet, which leaves it alone. */
    @Test
    fun whatTakesAWheelAndScrollsNothingKeepsIt() {
        var zoomed = 0
        sheet(body = {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type != PointerEventType.Scroll) continue
                            zoomed++
                            event.changes.forEach { it.consume() }
                        }
                    }
                },
            )
        }) {
            val top = state.offset
            wheel(5, down = true)
            wheel(5, down = false)
            assertEquals(10, zoomed, "the map missed some of the wheel")
            assertEquals(top, state.offset, 0.5f, "a wheel over a map moved the sheet to ${state.offset}")
        }
    }

    @Test
    fun aScrollAcrossIsNotTheSheets() {
        sheet {
            val top = state.offset
            repeat(4) {
                scene.scroll(Offset(Width / 2f, Height - 120f), Offset(3f, 1f))
                scene.frames(15)
            }
            assertEquals(top, state.offset, 0.5f, "a scroll across moved the sheet from $top to ${state.offset}")
        }
    }

    /** One pan of [moves] moves of 24px, the content towards its end when [down], then let go. */
    private fun Run.pan(moves: Int, down: Boolean, at: Offset = Offset(Width / 2f, Height - 120f)) {
        scene.pan(PointerEventType.PanStart, at)
        repeat(moves) {
            scene.pan(PointerEventType.PanMove, at, Offset(0f, if (down) 24f else -24f))
            scene.frame()
        }
        scene.pan(PointerEventType.PanEnd, at)
        scene.frames(60)
    }

    /**
     * Scrolling where it is, at the end of what it can scroll, with more of the sheet below the
     * screen, the wheel opens the sheet to show it: the rest of the list is
     * there and nothing else reaches it.
     */
    @Test
    fun aWheelPastTheEndOpensTheSheetToShowTheRest() {
        for (content in Content.entries) sheet(content, inPlace = true) {
            // To the end by the wheel, which is what says the reader has been
            // reading it: see `sheetWheel`.
            var notches = 0
            while (state.currentDetent == SheetDetent.Half && notches < 120) {
                wheel(1, down = true)
                notches++
            }
            scene.frames(90)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: a wheel past the end left the sheet at ${state.currentDetent}")
            assertTrue(list().bottom <= Height + 1f, "$content: opened, the list's foot is still off the screen at ${list().bottom}")
        }
    }

    /**
     * A list filling the sheet with three rows in it, all of them on the screen
     * at `Half`: there is nothing below to show, and the wheel leaves the sheet
     * where it is. Asked for 0.5.11, from a web app whose sheets opened at
     * every turn of the wheel over a few rows.
     */
    @Test
    fun aWheelOverAShortListLeavesTheSheetWhereItIs() {
        sheet(body = {
            LazyColumn(Modifier.fillMaxSize()) { items(3) { Box(Modifier.fillMaxWidth().height(RowDp.dp)) } }
        }) {
            val top = state.offset
            wheel(6, down = true)
            scene.frames(90)
            assertEquals(SheetDetent.Half, state.currentDetent, "a wheel over three rows opened the sheet to ${state.currentDetent}")
            assertEquals(top, state.offset, 0.5f, "a wheel over three rows moved the sheet from $top to ${state.offset}")
        }
    }

    /**
     * Content shorter than the sheet's full height that doesn't scroll, a form,
     * is as tall as what it holds: cut off at `Half`, the wheel opens the sheet
     * to show the rest of it, as it always has.
     */
    @Test
    fun aWheelOverAFormCutOffAtHalfOpensTheSheet() {
        sheet(body = { Box(Modifier.fillMaxWidth().height(330.dp)) }) {
            wheel(2, down = true)
            scene.frames(90)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "a wheel over a form cut off at half left the sheet at ${state.currentDetent}")
        }
    }

    /** The phone's rule stays the finger's: a drag up on the list opens the sheet first. */
    @Test
    fun aFingerDraggingTheListUpStillOpensTheSheet() {
        sheet {
            val from = Offset(Width / 2f, Height - 100f)
            scene.drag(from, from.copy(y = from.y - 300f), steps = 20)
            scene.frames(90)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "a finger dragging the list up left the sheet at ${state.currentDetent}")
        }
    }

    /** A mouse dragging the scrollbar's thumb scrolls the list, and the sheet stays where it is. */
    @Test
    fun aMouseDraggingTheThumbScrollsTheListAndNotTheSheet() {
        sheet {
            val top = state.offset
            val thumb = thumbRows(scene.frame())
            assertTrue(thumb != null, "no thumb was drawn")
            val at = Offset(Width - 6f, (thumb.first + thumb.last) / 2f)
            // Over the bar before it presses, as a mouse is: the hover is what
            // makes the strip the bar's.
            scene.move(at, PointerType.Mouse)
            scene.frames(4)
            scene.press(at, PointerType.Mouse)
            scene.frame()
            repeat(10) {
                scene.move(at.copy(y = at.y + 8f * (it + 1)), PointerType.Mouse)
                scene.frame()
            }
            scene.release(at.copy(y = at.y + 80f), PointerType.Mouse)
            scene.frames(60)
            assertTrue(scroll() > 0f, "dragging the thumb never scrolled the list")
            assertEquals(SheetDetent.Half, state.currentDetent, "dragging the thumb moved the sheet to ${state.currentDetent}")
            assertEquals(top, state.offset, 0.5f, "dragging the thumb moved the sheet from $top to ${state.offset}")
        }
    }

    /**
     * And let go while it is still moving fast, the sheet stays where it is.
     *
     * Found in the 0.5.0 review, 2026-10-21: the thumb let go hands the
     * content's scroll chain a fling of nothing, so that whatever collapses
     * as the content scrolls settles, and the sheet read that fling as a
     * release of its own. The thumb's drag never moved the sheet, so nothing
     * said it was the list's, and the sheet's finger, which follows a mouse's
     * press as it does a finger's, had the mouse still moving when it let go.
     * So the sheet was thrown with the mouse's speed: at two thousand pixels
     * a second, down closed it, and up opened it to full height. The test
     * above moves at five hundred, under what counts as a flick.
     */
    @Test
    fun aThumbLetGoWhileMovingFastLeavesTheSheetWhereItIs() {
        for (down in listOf(true, false)) sheet {
            if (!down) {
                // At the list's end, where the thumb has room to go up.
                toEnd()
                scene.frames(30)
            }
            val top = state.offset
            val thumb = thumbRows(scene.frame())
            assertTrue(thumb != null, "no thumb was drawn")
            val at = Offset(Width - 6f, (thumb.first + thumb.last) / 2f)
            val way = if (down) 1f else -1f
            val before = scroll()
            scene.move(at, PointerType.Mouse)
            scene.frames(4)
            scene.press(at, PointerType.Mouse)
            scene.frame()
            // 32px a 16ms frame: two thousand pixels a second, and let go
            // a frame after the last move, still moving.
            repeat(4) {
                scene.move(at.copy(y = at.y + way * 32f * (it + 1)), PointerType.Mouse)
                scene.frame()
            }
            scene.release(at.copy(y = at.y + way * 128f), PointerType.Mouse)
            scene.frames(90)
            val which = if (down) "down" else "up"
            assertTrue(scroll() != before, "dragging the thumb $which never scrolled the list, so this measured nothing")
            assertEquals(0, dismissed(), "a thumb let go moving $which closed the sheet")
            assertEquals(SheetDetent.Half, state.currentDetent, "a thumb let go moving $which moved the sheet to ${state.currentDetent}")
            assertEquals(top, state.offset, 0.5f, "a thumb let go moving $which moved the sheet from $top to ${state.offset}")
        }
    }

    /**
     * A wheel or a trackpad that stops hands the sheet no fling either, where
     * the list has a fling of its own, and the list none from what moved the
     * sheet.
     *
     * Found in the 0.5.0 review, 2026-10-21. Compose flings a scrollable when
     * a wheel stops if its fling is not Compose's default one, which is true
     * of every list under a [LocalScrollFeel] (iOS's, by default) and of a
     * snapping list. That fling runs down the scroll chain as a finger's
     * does, and the sheet answered it as one.
     */
    @Test
    fun aWheelThatStopsHandsTheSheetNoFling() {
        for (content in Content.entries) sheet(content, ownFling = true) {
            // A burst, a notch a frame, and then nothing.
            fun burst(down: Boolean) {
                repeat(6) {
                    scene.scroll(Offset(Width / 2f, Height - 60f), Offset(0f, if (down) 1f else -1f))
                    scene.frame()
                }
                scene.frames(90)
            }
            burst(down = true)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: a burst of the wheel down took the sheet to ${state.currentDetent}")
            assertEquals(0f, scroll(), "$content: the burst that opened the sheet scrolled the content too")
            burst(down = true)
            assertTrue(scroll() > 0f, "$content: the wheel never scrolled the content")
            repeat(3) { if (scroll() > 0f) burst(down = false) }
            assertEquals(0f, scroll(), "$content: the content never came back to its top")
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: a burst to the content's top moved the sheet to ${state.currentDetent}")
            burst(down = false)
            assertEquals(SheetDetent.Half, state.currentDetent, "$content: a burst of the wheel up moved the sheet to ${state.currentDetent}")
            assertEquals(0, dismissed(), "$content: a burst of the wheel up closed the sheet")
        }
    }

    /**
     * The thumb is as long a share of what the sheet shows as what the sheet
     * shows is of the content, at `Half` and at full height.
     */
    @Test
    fun theThumbIsTheShareOfTheContentTheSheetShows() {
        for (content in Content.entries) sheet(content) {
            checkThumb("$content at Half")
            scene.drag(Offset(Width / 2f, state.offset + 12f), Offset(Width / 2f, 60f), steps = 20)
            scene.frames(90)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "$content: dragged by its top, the sheet went to ${state.currentDetent}")
            checkThumb("$content at full height")
        }
    }

    /** And while the sheet is held between the two. */
    @Test
    fun theThumbFollowsTheSheetBetweenItsDetents() {
        sheet {
            val from = Offset(Width / 2f, state.offset + 12f)
            scene.drag(from, from.copy(y = from.y - 160f), steps = 12, release = false)
            scene.frames(4)
            assertTrue(state.offset < Height / 2f - 100f, "the sheet did not follow the drag, so this measured nothing")
            checkThumb("held between Half and full height")
            scene.release(from.copy(y = from.y - 160f))
            scene.frames(60)
        }
    }

    /** At the end of its list, the thumb is on the screen, and short of the foot while there is more below it. */
    @Test
    fun atTheEndOfItsListAHalfSheetsThumbIsStillOnTheScreen() {
        for (content in Content.entries) sheet(content) {
            toEnd()
            scene.frames(60)
            val thumb = thumbRows(scene.frame())
            assertTrue(thumb != null, "$content: scrolled to the end at Half, the thumb was not on the screen at all")
            assertTrue(
                thumb.last < Height - 8,
                "$content: the thumb ran to ${thumb.last}, the foot of the screen, with ${list().bottom - Height}px of list still below it",
            )
        }
    }

    @Test
    fun rightToLeftTheThumbIsOnTheLeftAndTheSameLength() {
        sheet(direction = LayoutDirection.Rtl) {
            checkThumb("right to left", fromRight = false)
        }
    }

    @Test
    fun underReducedMotionTheWheelStillMovesTheSheetFirst() {
        sheet(reduceMotion = true) {
            notch(down = true)
            assertEquals(SheetDetent.Expanded, state.currentDetent, "a notch down left the sheet at ${state.currentDetent}")
            assertEquals(0f, scroll(), "the notch that opened the sheet scrolled the list too")
            notch(down = true)
            assertTrue(scroll() > 0f, "the wheel never scrolled the list")
        }
    }

    private fun Run.checkThumb(where: String, fromRight: Boolean = true) {
        val image = scene.frame()
        val thumb = thumbRows(image, fromRight)
        assertTrue(thumb != null, "$where: no thumb was drawn")
        val shownTop = list().top.coerceAtLeast(0f)
        val shownFoot = list().bottom.coerceAtMost(Height.toFloat())
        val shown = shownFoot - shownTop
        val content = Rows * RowDp * 2f
        // The track is what is shown, less the bar's margin at each end.
        val expected = (shown - 2 * Margin) * shown / content
        val length = (thumb.last - thumb.first + 1).toFloat()
        assertTrue(
            abs(length - expected) <= Tolerance,
            "$where: the thumb is ${length}px long; ${shown}px of a ${content}px list shown makes it ${expected}px",
        )
        assertTrue(thumb.last <= shownFoot, "$where: the thumb runs to ${thumb.last}, below the sheet's foot at $shownFoot")
    }

    /** The rows the thumb's colour is drawn in, at the side it sits on. */
    private fun thumbRows(image: BufferedImage, fromRight: Boolean = true): IntRange? {
        var first = -1
        var last = -1
        val xs = if (fromRight) (image.width - 24 until image.width) else (0 until 24)
        for (y in 0 until image.height) {
            if (xs.any { isThumb(image.getRGB(it, y)) }) {
                if (first < 0) first = y
                last = y
            }
        }
        return if (first < 0) null else first..last
    }

    private fun isThumb(rgb: Int): Boolean {
        val r = rgb shr 16 and 0xFF
        val g = rgb shr 8 and 0xFF
        val b = rgb and 0xFF
        return r - g > 60 && abs(g - b) < 30
    }

    private companion object {
        const val Width = 600
        const val Height = 900
        const val Rows = 24
        const val RowDp = 40
        val Thumb = Color(0xFFFF0000)

        /** `Theme.spacing.xxs` at each end of the track, in pixels at a density of 2. */
        const val Margin = 8f

        /** Antialiasing on the thumb's rounded caps. */
        const val Tolerance = 4f
    }
}
