package io.kontour.ui.sheet

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.kontour.ui.theme.ClipProxied
import io.kontour.ui.theme.clipProxy

/**
 * Where a bottom sheet's top edge is against the top of the screen, as far as its
 * top corners need to know.
 *
 * A sheet pulled all the way up meets the top of the window, and with its top
 * corners still rounded it showed the page through two notches either side of it.
 * On a phone the display's own corners hide them. On a tablet or a desktop window,
 * where the sheet is narrower than the window and its corners are in the middle of
 * the top edge, they were seen: *"it'd look better having the sheet meet properly
 * with the top of the display."* Raised for 0.5.10.
 *
 * So the top corners are never rounder than the gap above them. A corner of
 * radius R starts to flatten when the sheet's top is R from the screen's, and
 * is square when the two meet: pressed flat against the edge, as it would be.
 *
 * **Only a sheet that comes to rest on the screen's top edge.** One whose
 * highest detent stops short of it, or that is laid out in a box further down
 * the screen, keeps its corners round all the way up: squared off in the middle
 * of the screen, against nothing, they looked like a mistake. Asked for the same
 * day. Such a sheet is [Apart] wherever it is.
 * It follows the sheet's position rather than a clock, like the edge morph, so a
 * finger holding it halfway holds the corners halfway, and a sheet let go
 * finishes at the speed of the spring carrying it.
 */
internal enum class TopMeeting {
    /** At least a corner's height below the top: the corners are the shape's own. */
    Apart,

    /** Within a corner's height of it: the corners are as round as the gap. */
    Meeting,

    /** At the top or above it: the top corners are square. */
    Met,
}

/** Where a sheet whose top is [gap] below its container's stands, for corners up to [reach] round. */
internal fun topMeeting(gap: Float, reach: Float): TopMeeting = when {
    reach <= 0f || gap >= reach -> TopMeeting.Apart
    gap <= 0f -> TopMeeting.Met
    else -> TopMeeting.Meeting
}

/**
 * A shape whose outline is made from something that moves, such as the sheet's
 * morph: [now] is the shape it is at this moment.
 */
internal interface MovingShape {
    fun now(): Shape
}

/**
 * [shape] with its top corners flattened against the top of the container: see
 * [TopMeeting].
 *
 * **One object for the whole of the sheet's life at a size**, and the thing that
 * keeps this off the frame rate. What it reads is read where the outline is made,
 * so a corner that moves redraws the surface's ground, edge and clip and composes
 * nothing. And what it reads while the sheet is anywhere but the last stretch
 * below the top is [meeting] alone, a derived state that changes twice on the way
 * up and twice on the way down: a sheet sliding anywhere else asks for no new
 * outline, and keeps the drawing it recorded, as it did before. The gap itself,
 * which changes on every frame the sheet moves, is read only while [meeting] says
 * the corners are moving with it.
 *
 * The shadow is not given this shape. A shadow whose shape changes is blurred
 * again, and the part of it that would differ is in the gap above a sheet a
 * corner's height from the top of the window, under a blur.
 *
 * @param reach The radius at which the corners start to flatten, in px: the
 *   roundest top corner this sheet will be drawn with.
 * @param gap How far the sheet's top is below its container's, in px.
 */
internal class MeetingTopShape(
    private val shape: Shape,
    private val reach: Float,
    private val meeting: State<TopMeeting>,
    private val gap: () -> Float,
) : Shape, ClipProxied {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val kept = when (meeting.value) {
            TopMeeting.Apart -> return shape.createOutline(size, layoutDirection, density)
            TopMeeting.Met -> 0f
            TopMeeting.Meeting -> (gap() / reach).coerceIn(0f, 1f)
        }
        val corners = (shape as? MovingShape)?.now() ?: shape
        if (corners !is CornerBasedShape) return shape.createOutline(size, layoutDirection, density)
        return corners.copy(
            topStart = KeptCorner(corners.topStart, kept),
            topEnd = KeptCorner(corners.topEnd, kept),
            bottomEnd = corners.bottomEnd,
            bottomStart = corners.bottomStart,
        ).createOutline(size, layoutDirection, density)
    }

    // The same flattening of the shape's clip proxy: a rounded rectangle all the
    // way, so the clip of a sheet the size of the window stays off a mask. See
    // `clipProxy`.
    override fun clipProxy(): Shape = MeetingTopShape(shape.clipProxy(), reach, meeting, gap)
}

/** [corner], [kept] of it: by a fraction of its radius, so a corner given as a percentage scales too. */
private class KeptCorner(private val corner: CornerSize, private val kept: Float) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = corner.toPx(shapeSize, density) * kept
}

/**
 * The roundest top corner of [shapes], in px, resolved on a [box]: how far below
 * the top a sheet drawn in them starts to flatten its corners. Nought for a shape
 * that is not corner-based, which has nothing to flatten.
 */
internal fun topCornerReach(shapes: List<Shape>, box: Size, density: Density): Float =
    shapes.maxOfOrNull { shape ->
        val corners = shape as? CornerBasedShape ?: return@maxOfOrNull 0f
        maxOf(corners.topStart.toPx(box, density), corners.topEnd.toPx(box, density))
    } ?: 0f
