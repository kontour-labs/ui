package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetHeader
import io.kontour.ui.sheet.SheetPartPin
import io.kontour.ui.sheet.SheetPresentation
import io.kontour.ui.sheet.rememberSheetState
import io.kontour.ui.theme.ContrastLevel
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import java.awt.image.BufferedImage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * At the high-contrast tier a sheet's edge is drawn where it meets the page,
 * and a pinned part's line only where something is behind the part.
 *
 * Reported for 0.5.7: *"when there's something pinned to the bottom of a
 * sheet, it just draws a bar behind it. and i think their outlines do odd
 * things too"*. Collapsed to its parts, a sheet ruled a line under its header
 * and another over its footer, and with nothing between them the two met as one
 * thick bar; and a sheet's outline went round all four sides of it, so at full
 * height it ran along the bottom and the sides of the window.
 *
 * Read from the pixels, at a density of 2, over a page coloured so neither
 * ground can be mistaken for it.
 */
class SheetContrastEdgeTest {

    private companion object {
        const val Width = 780
        const val Height = 1400
    }

    private class Shot(val image: BufferedImage, val outline: Int, val ground: Int)

    private fun shoot(presentation: SheetPresentation, detent: SheetDetent, dragHandleFloats: Boolean = false): Shot {
        var outline = 0
        var ground = 0
        val image = Scene(width = Width, height = Height, density = 2f, reduceMotion = true) {
            KontourTheme(darkTheme = false, contrast = ContrastLevel.High, reduceMotion = true) {
                outline = Theme.colours.outline.toArgb()
                ground = Theme.colours.surfaceRaised.toArgb()
                Box(Modifier.fillMaxSize().background(Color(0xFF2050C0))) {
                    OverlayHost(Modifier.fillMaxSize()) {
                        val state = rememberSheetState(
                            detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
                            initialDetent = detent,
                        )
                        LaunchedEffect(detent) { state.animateTo(detent) }
                        val query = rememberTextFieldState()
                        BottomSheet(
                            state = state,
                            presentation = presentation,
                            windowInsets = WindowInsets(0),
                            dragHandleFloats = dragHandleFloats,
                        ) { padding: PaddingValues ->
                            part(pin = SheetPartPin.Top) { SheetHeader(onClose = {}) { +"Stops" } }
                            part(pin = SheetPartPin.Bottom) { SearchField(query, placeholder = "Search stops") }
                            LazyColumn(contentPadding = padding) {
                                items(40) { ListItem(onClick = {}) { +"Stop $it" } }
                            }
                        }
                    }
                }
            }
        }.use { it.frames(60) }
        return Shot(image, outline, ground)
    }

    private fun near(a: Int, b: Int): Boolean {
        fun ch(c: Int, s: Int) = (c shr s) and 0xFF
        return abs(ch(a, 16) - ch(b, 16)) + abs(ch(a, 8) - ch(b, 8)) + abs(ch(a, 0) - ch(b, 0)) < 40
    }

    /** The rows, top to bottom, ruled in the outline's colour across the middle half of the window. */
    private fun ruledRows(shot: Shot, from: Int, to: Int): List<Int> = (from until to).filter { y ->
        (Width / 4 until Width * 3 / 4).all { x -> near(shot.image.getRGB(x, y), shot.outline) }
    }

    @Test
    fun aSheetAtFullHeightDrawsNoLineAlongTheWindowsEdges() {
        for (presentation in listOf(SheetPresentation.Edge, SheetPresentation.Floating)) {
            val shot = shoot(presentation, SheetDetent.Expanded)
            val foot = shot.image.getRGB(Width / 2, Height - 1)
            assertTrue(near(foot, shot.ground), "$presentation, full height: the window's last row is ${Integer.toHexString(foot)}, not the sheet's ground")
            val side = shot.image.getRGB(0, Height - 40)
            assertTrue(near(side, shot.ground), "$presentation, full height: the window's left column is ${Integer.toHexString(side)}, not the sheet's ground")
        }
    }

    @Test
    fun aSheetCollapsedToItsPartsHasNoBarBetweenThem() = collapsedToItsParts(dragHandleFloats = false)

    /**
     * And under a floating handle. A floating sheet measured before its bottom
     * part had a height stayed a handle and a header tall, its search field out
     * of sight, unless something else happened to measure it again. Something
     * did until the content moved into a column of its own for 0.5.13, which
     * the test above caught; `placedAt` makes sure of it, and this keeps both
     * of the content's modes honest.
     */
    @Test
    fun underAFloatingHandleASheetCollapsedToItsPartsShowsThemAll() = collapsedToItsParts(dragHandleFloats = true)

    private fun collapsedToItsParts(dragHandleFloats: Boolean) {
        val shot = shoot(SheetPresentation.Floating, SheetDetent.parts(), dragHandleFloats)
        // The sheet's top: the first row down the middle that is its ground.
        val top = (0 until Height).first { near(shot.image.getRGB(Width / 2, it), shot.ground) }
        // And its foot, a floating sheet's own edge: the last such row.
        val foot = (Height - 1 downTo top).first { near(shot.image.getRGB(Width / 2, it), shot.ground) }
        // Between the sheet's top edge and its foot, only the field's own top
        // and bottom edges run right across, each one line thick. The bar was a
        // header's line and a footer's on the field's top edge: one run, three
        // lines thick.
        val ruled = ruledRows(shot, top + 4, foot)
        val runs = ruled.fold(mutableListOf<IntRange>()) { runs, y ->
            val last = runs.lastOrNull()
            if (last != null && last.last == y - 1) runs[runs.lastIndex] = last.first..y else runs += y..y
            runs
        }
        val line = 4 // borderWidth at a density of 2
        assertEquals(2, runs.size, "collapsed to its header and its field, the sheet ruled $runs across")
        for (run in runs) {
            assertTrue(run.count() <= line + 1, "collapsed to its header and its field, a line ${run.count()}px thick ran across at $run")
        }
    }
}
