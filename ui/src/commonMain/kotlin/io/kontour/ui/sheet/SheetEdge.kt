package io.kontour.ui.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import io.kontour.ui.theme.Theme

/**
 * A sheet's high-contrast edge, drawn on the sides it shows and not on the
 * sides it shares with the window.
 *
 * A sheet comes out of an edge of the window, and the side it comes out of is
 * the window's: there is nothing beyond it to mark the sheet off from. The
 * surface's own border went round all four sides regardless, so a bottom sheet
 * at full height drew a line along the bottom of the screen, and a side sheet
 * one down the window's edge and along its top and foot. Reported for 0.5.7 as
 * sheets' *"outlines do odd things"* at high contrast. Here the outline is
 * drawn as if the sheet ran on past each side that lies on the window's edge,
 * so the line there is off the sheet and only the edges that face the page are
 * drawn. A floating sheet touches no side of the window and is outlined all
 * round, as it was, and one that morphs into an edge sheet loses its bottom
 * line as its bottom reaches the window's.
 *
 * Which sides are on the window's edge is read where the sheet is placed and
 * kept in a state the drawing reads, so a sheet sliding in moves the line
 * without composing anything.
 */
@Composable
internal fun rememberFlushShape(shape: Shape): FlushShape {
    val width = Theme.sizing.borderWidth
    // Kept across shapes: a morphing sheet changes shape as it reaches the
    // window's edge, and a new shape that had to find out again drew the line
    // there for a frame.
    val flush = remember { mutableIntStateOf(0) }
    return remember(shape, width) { FlushShape(shape, width, flush) }
}

/**
 * [shape] run on past each side of the sheet that lies on the window's edge by
 * [width], so a border drawn round it puts the line there just outside the
 * sheet, where the surface's clip takes it off. Read when the outline is made,
 * so the border makes it again when a side comes to the window's edge or
 * leaves it. A sheet that touches no side gets [shape]'s own outline, and is
 * drawn exactly as it was.
 *
 * Which sides those are is found by [watching], on the sheet's surface.
 */
internal class FlushShape(
    private val shape: Shape,
    private val width: Dp,
    private val flush: MutableIntState,
) : Shape {
    /** Finds which of the sheet's sides lie on the window's edge, wherever it is placed. */
    val watching: Modifier = Modifier.onGloballyPositioned { coordinates ->
        val root = coordinates.findRootCoordinates()
        val size = coordinates.size
        val topLeft = root.localPositionOf(coordinates, Offset.Zero)
        val bottomRight = root.localPositionOf(coordinates, Offset(size.width.toFloat(), size.height.toFloat()))
        val window = root.size
        var sides = 0
        if (topLeft.x <= Slack) sides = sides or Left
        if (topLeft.y <= Slack) sides = sides or Top
        if (bottomRight.x >= window.width - Slack) sides = sides or Right
        if (bottomRight.y >= window.height - Slack) sides = sides or Bottom
        if (flush.intValue != sides) flush.intValue = sides
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val sides = flush.intValue
        if (sides == 0) return shape.createOutline(size, layoutDirection, density)
        val past = with(density) { width.toPx() }
        val left = if (sides and Left != 0) past else 0f
        val top = if (sides and Top != 0) past else 0f
        val right = if (sides and Right != 0) past else 0f
        val bottom = if (sides and Bottom != 0) past else 0f
        val outline = shape.createOutline(Size(size.width + left + right, size.height + top + bottom), layoutDirection, density)
        return outline.moved(Offset(-left, -top))
    }
}

/** The same outline, [by] across and down. */
private fun Outline.moved(by: Offset): Outline = when (this) {
    is Outline.Rectangle -> Outline.Rectangle(rect.translate(by))
    is Outline.Rounded -> Outline.Rounded(
        RoundRect(
            rect = Rect(roundRect.left, roundRect.top, roundRect.right, roundRect.bottom).translate(by),
            topLeft = roundRect.topLeftCornerRadius,
            topRight = roundRect.topRightCornerRadius,
            bottomRight = roundRect.bottomRightCornerRadius,
            bottomLeft = roundRect.bottomLeftCornerRadius,
        ),
    )
    is Outline.Generic -> Outline.Generic(Path().apply { addPath(path, by) })
}

private const val Left = 1
private const val Top = 2
private const val Right = 4
private const val Bottom = 8

/** Within this of the window's edge, in pixels, a side is on it: a sheet placed a fraction short still is. */
private const val Slack = 0.5f
