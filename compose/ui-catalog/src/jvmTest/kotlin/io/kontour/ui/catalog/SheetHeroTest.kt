package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import io.kontour.ui.nav.TopBar
import io.kontour.ui.nav.TopBarStyle
import io.kontour.ui.nav.rememberTopBarCollapseState
import io.kontour.ui.nav.topBarCollapse
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.DragHandle
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.rememberSheetState
import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A hero top bar on a page in a sheet, and a sheet whose handle floats over its
 * content so the hero's picture can reach the sheet's top edge.
 *
 * Asked for 0.5.12, from the Anyways app, which drew its hero up over the
 * handle's band by hand: *"Let a sheet's content run under its drag handle"*,
 * *"A hero should draw the handle on its picture itself, and keep its controls
 * clear of it"*, and *"A hero should also run under the status bar once the
 * sheet is fully open"*. And that the hero *"stopped collapsing when the sheet
 * has no drag handle"*, or when the page was laid out taller and shifted up
 * into the band.
 */
class SheetHeroTest {

    private enum class Page { Banded, NoHandle, ShiftedIntoTheBand, Floating, FloatingNoHandle }

    private class Run(val scene: Scene, val state: SheetState, val bar: () -> Rect, val progress: () -> Float)

    private fun heroInASheet(
        page: Page,
        detents: List<SheetDetent> = listOf(SheetDetent.Hidden, SheetDetent.Expanded),
        test: Run.() -> Unit,
    ) {
        var bar = Rect.Zero
        var progress = { 0f }
        lateinit var state: SheetState
        Scene(width = Width, height = Height) {
            OverlayHost(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.White))
                state = rememberSheetState(detents = detents, initialDetent = SheetDetent.Hidden)
                val handle: (@Composable () -> Unit)? = when (page) {
                    Page.NoHandle, Page.FloatingNoHandle -> null
                    else -> ({ DragHandle(state = state) })
                }
                ModalBottomSheet(
                    visible = true,
                    onDismissRequest = {},
                    state = state,
                    containerColour = Color.White,
                    dragHandle = handle,
                    dragHandleFloats = page == Page.Floating || page == Page.FloatingNoHandle,
                    windowInsets = WindowInsets(top = StatusBar.dp),
                ) {
                    // Anyways' own way into the band, before the sheet had one.
                    val shifted = if (page == Page.ShiftedIntoTheBand) {
                        Modifier.layout { measurable, constraints ->
                            val up = 12.dp.roundToPx()
                            val placeable = measurable.measure(
                                constraints.copy(maxHeight = constraints.maxHeight + up, minHeight = constraints.minHeight + up),
                            )
                            layout(placeable.width, placeable.height - up) { placeable.place(0, -up) }
                        }
                    } else {
                        Modifier
                    }
                    Box(shifted.fillMaxSize()) {
                        val list = rememberLazyListState()
                        val collapse = rememberTopBarCollapseState(list)
                        progress = { collapse.progress }
                        LazyColumn(
                            state = list,
                            modifier = Modifier.fillMaxSize().topBarCollapse(collapse),
                            contentPadding = PaddingValues(top = collapse.openHeight),
                        ) {
                            items(40) { Box(Modifier.fillMaxWidth().height(48.dp)) }
                        }
                        TopBar(
                            style = TopBarStyle.Hero,
                            modifier = Modifier.reportBounds { bar = it },
                            onBack = {},
                            image = { Box(Modifier.fillMaxSize().background(Picture)) },
                            collapseState = collapse,
                        ) { +"Kings Park" }
                    }
                }
            }
        }.use { scene ->
            scene.frames(90)
            Run(scene, state, { bar }, progress).test()
        }
    }

    /**
     * However the page sits in the sheet, the bar collapses as the list goes
     * up under it: its foot with the rows, not only its picture fading.
     */
    @Test
    fun theHeroCollapsesAsTheListScrolls() {
        val failures = mutableListOf<String>()
        for (page in Page.entries) heroInASheet(page) {
            val open = bar().height
            scene.drag(Offset(Width / 2f, Height - 100f), Offset(Width / 2f, Height - 700f), steps = 30)
            scene.frames(60)
            val now = bar().height
            if (progress() < 0.99f) failures += "$page: the list's scroll took the bar only to ${progress()}"
            if (now > open / 3f) failures += "$page: the bar stayed ${now}px tall from $open at ${progress()}"
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
    }

    /**
     * Open to full height under a floating handle, the picture runs to the top
     * of the screen, under the status bar and the handle, and the handle is
     * drawn over it. The back button stays below both.
     */
    @Test
    fun atFullHeightThePictureRunsUnderTheStatusBarAndTheHandle() {
        heroInASheet(Page.Floating) {
            assertEquals(0f, state.offset, 0.5f, "the sheet did not open to the top, so this measured nothing")
            val image = scene.frame()
            val column = Width / 4
            assertEquals(Picture, colourAt(image, column, 2), "the top of the screen is not the picture")
            assertEquals(Picture, colourAt(image, column, (StatusBar + 4) * D), "under the handle's row is not the picture")
            assertTrue(colourAt(image, Width / 2, handleCentre(image)) != Picture, "no handle was drawn over the picture")
            val back = firstNotPicture(image, BackX)
            assertTrue(
                back >= (StatusBar + 24) * D,
                "the back button's disc starts at $back, inside the status bar and the handle's row (${(StatusBar + 24) * D})",
            )
        }
    }

    /** Short of the top, the picture starts at the sheet's edge, with no band of the sheet's colour above it. */
    @Test
    fun shortOfTheTopThePictureStartsAtTheSheetsEdge() {
        heroInASheet(Page.Floating, detents = listOf(SheetDetent.Hidden, SheetDetent.Half)) {
            val top = state.offset.toInt()
            assertTrue(top > StatusBar * D * 2, "the sheet opened at $top, too near the top to measure this")
            val image = scene.frame()
            assertEquals(Picture, colourAt(image, Width / 4, top + 3), "the sheet's top edge is not the picture")
            val back = firstNotPicture(image, BackX, from = top + 3) - top
            assertTrue(back >= 24 * D, "the back button's disc is ${back}px into the sheet, inside the handle's row")
        }
    }

    /** The default is as it was: a band of the sheet's colour above the content. */
    @Test
    fun withoutTheOptionTheHandleKeepsItsBand() {
        heroInASheet(Page.Banded) {
            val image = scene.frame()
            assertEquals(Color.White, colourAt(image, Width / 4, (StatusBar + 4) * D), "the band is not the sheet's colour")
        }
    }

    private fun colourAt(image: BufferedImage, x: Int, y: Int): Color {
        val rgb = image.getRGB(x, y)
        return Color(red = (rgb shr 16) and 0xFF, green = (rgb shr 8) and 0xFF, blue = rgb and 0xFF)
    }

    private fun firstNotPicture(image: BufferedImage, x: Int, from: Int = 0): Int =
        (from until image.height).first { colourAt(image, x, it) != Picture }

    /** Down the middle, the first row that is not the picture: the handle's top, plus a pixel. */
    private fun handleCentre(image: BufferedImage): Int = firstNotPicture(image, Width / 2) + 2

    private companion object {
        const val Width = 800
        const val Height = 1600
        const val D = 2
        const val StatusBar = 24
        /** Where the back button's disc is, across: its 48dp target's middle. */
        const val BackX = 28 * D
        val Picture = Color(red = 255, green = 0, blue = 0)
    }
}
