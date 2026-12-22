package io.kontour.ui.sheet

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.SquircleShape
import io.kontour.ui.theme.clipProxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * A sheet's top corners are never rounder than the gap above it: the shape's own
 * a corner's height from the top, as round as the gap inside that, and square at
 * the top. And a sheet anywhere else does not read the gap at all, which is what
 * keeps a sliding sheet from asking for a new outline on every frame.
 *
 * On the desktop, because an outline of a squircle is a path and a path needs
 * the Skia runtime.
 */
@OptIn(InternalComposeUiApi::class)
class MeetingTopShapeTest {

    init {
        registerSkikoComposeImplementation()
    }

    private val density = Density(1f)
    private val size = Size(600f, 900f)
    private val edge = SquircleShape(34.dp, 34.dp, 0.dp, 0.dp)

    private fun Outline.topRadii(): Pair<Float, Float> = when (this) {
        is Outline.Rounded -> roundRect.topLeftCornerRadius.x to roundRect.topRightCornerRadius.x
        is Outline.Rectangle -> 0f to 0f
        else -> fail("the clip is not a rounded rectangle: $this")
    }

    @Test
    fun theCornersAreAsRoundAsTheGapAboveThem() {
        var gap = 0f
        val meeting = mutableStateOf(TopMeeting.Apart)
        // The clip proxy, whose outline is a rounded rectangle with its radii on it.
        val shape = MeetingTopShape(edge, reach = 34f, meeting) { gap }.clipProxy()
        for ((at, expected) in listOf(200f to 34f, 34f to 34f, 17f to 17f, 5f to 5f, 0f to 0f, -12f to 0f)) {
            gap = at
            meeting.value = topMeeting(at, 34f)
            val (left, right) = shape.createOutline(size, LayoutDirection.Ltr, density).topRadii()
            assertEquals(expected, left, 0.01f, "the top-left corner $at below the top")
            assertEquals(expected, right, 0.01f, "the top-right corner $at below the top")
        }
    }

    @Test
    fun aSheetAwayFromTheTopNeverReadsWhereItIs() {
        var reads = 0
        val shape = MeetingTopShape(edge, reach = 34f, mutableStateOf(TopMeeting.Apart)) { reads++; 400f }
        shape.createOutline(size, LayoutDirection.Ltr, density)
        shape.clipProxy().createOutline(size, LayoutDirection.Ltr, density)
        assertEquals(0, reads, "an outline made with the sheet apart from the top read the gap")
    }

    @Test
    fun theStageChangesOnlyAtTheEndsOfTheLastCornersHeight() {
        val top = mutableFloatStateOf(0f)
        val stages = listOf(500f, 100f, 34.5f, 34f, 33f, 1f, 0f, -8f).map { topMeeting(it, 34f) }
        assertEquals(
            listOf(
                TopMeeting.Apart, TopMeeting.Apart, TopMeeting.Apart, TopMeeting.Apart,
                TopMeeting.Meeting, TopMeeting.Meeting, TopMeeting.Met, TopMeeting.Met,
            ),
            stages,
        )
        assertEquals(TopMeeting.Apart, topMeeting(top.floatValue, reach = 0f), "a sheet with square corners has nothing to flatten")
    }
}
