package io.kontour.ui.components.display

import io.kontour.ui.theme.clipProxy
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.Theme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A placeholder in the shape of the content that is loading.
 *
 * ```
 * if (departures == null) SkeletonListItem() else DepartureRow(departures)
 * ```
 *
 * Better than a spinner when you know the shape of what is coming, because the
 * layout does not jump when the data lands — the skeleton is already the right
 * size. Worse than a spinner when you do not, because a skeleton that turns out
 * to be the wrong shape is a bigger jolt than a spinner disappearing.
 *
 * Skeletons are hidden from the accessibility tree entirely. There is nothing to
 * announce, and a screen reader walking a dozen unlabelled boxes is noise; the
 * container should carry the loading announcement instead.
 *
 * The shimmer stops under reduced motion, leaving a static block — continuous
 * looping motion is exactly the category that preference exists to stop.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = Theme.shapes.extraSmall,
    /**
     * Which way the wipe travels, in degrees clockwise from left-to-right.
     *
     * `0` is the default and the one everything shipped with. `90` runs top to
     * bottom, `180` right to left, and the diagonals in between are what a large
     * block wants — a wipe straight across a tall card reads as a horizontal
     * seam rather than as light moving over a surface, and the angle is the only
     * thing that fixes it.
     *
     * The band's width and travel are measured along the angle rather than
     * across the box, so the sweep covers the whole shape at every angle and
     * takes the same time to cross it. At `0` the arithmetic reduces to exactly
     * the horizontal gradient this used to draw.
     */
    angle: Float = 0f,
) {
    Box(
        modifier
            .clearAndSetSemantics { }
            .clip(shape.clipProxy())
            .skeletonFill(angle)
    )
}

/**
 * The shimmer itself, as a modifier that fills whatever it is put on.
 *
 * Extracted when redaction arrived. [Skeleton] is a *box* you draw instead of
 * your content; `Modifier.redacted` draws the same surface over content that
 * is already there and already the right shape. Those are two components' worth
 * of arrangement and one drawing, and the drawing is this.
 *
 * It fills its whole node and paints **behind** content rather than over it,
 * which is what lets a caller clip it to something — a shape, a path of text
 * line boxes — and get the shimmer in that shape for free.
 */
@Composable
internal fun Modifier.skeletonFill(
    angle: Float = 0f,
    /**
     * The ground the placeholder is drawn in, and `Unspecified` to derive one.
     *
     * [Skeleton] passes nothing and gets `surfaceSunken`, which is right for a
     * block drawn on a page. **Redaction cannot use that**, and the specimen
     * said so plainly: a redacted `ListItem` draws its bars in `surfaceSunken`
     * on a container that is already `surfaceSunken`, so two rows came out as
     * two flat slabs with nothing in them. A placeholder has to contrast with
     * whatever it happens to be sitting on, and only the caller knows that.
     */
    base: Color = Color.Unspecified,
    highlight: Color = Color.Unspecified,
    /** One pass of the band, start to end. `Modifier.shimmer` lets a caller set it. */
    duration: Duration = SkeletonSweep,
    /**
     * Where a sweep shared with other placeholders is, from 0 to 1, or `null` for
     * one of this fill's own. A redacted block passes its own — see
     * `LocalRedactionSweep` — so everything in it is lit as one surface; [duration]
     * is then the shared sweep's business.
     */
    sweep: State<Float>? = null,
): Modifier {
    val colours = Theme.colours
    val reduceMotion = Theme.motion.reduceMotion

    val base = if (base.isSpecified) base else colours.surfaceSunken
    val highlight = when {
        highlight.isSpecified -> highlight
        colours.isDark -> colours.outline
        // Lighter than the base rather than darker: a dark band reads as content.
        else -> colours.surface
    }

    // Not registered under reduced motion, where the branch below does not draw
    // a wipe at all. `rememberInfiniteTransition` subscribes to the frame clock
    // when it is composed, so a page of skeletons was asking for sixty frames a
    // second to paint a flat rectangle — the exact opposite of what the setting
    // asks for, and invisible from the outside because the picture was right.
    val sweep = when {
        reduceMotion -> null
        sweep != null -> sweep
        else -> rememberSkeletonSweep(duration)
    }

    return this
        .then(
                if (reduceMotion) {
                    Modifier.background(base)
                } else {
                    Modifier.drawWithCache {
                        // The wipe's own axis, and everything measured along it.
                        //
                        // A box has no single "width" from an angle's point of
                        // view: the distance light has to travel to cross it is
                        // the box's *projection* onto the direction of travel,
                        // which is where the two absolutes come from. Get that
                        // wrong and a diagonal wipe either stops short of the
                        // far corner or spends half its time off the edge.
                        val radians = angle * PI.toFloat() / 180f
                        // Start to end: in right to left the band travels leftwards.
                        val dx = cos(radians) * if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                        val dy = sin(radians)
                        val span = abs(size.width * dx) + abs(size.height * dy)
                        val bandWidth = span * BandShare
                        val travel = span + bandWidth
                        val centre = Offset(size.width / 2f, size.height / 2f)
                        // Measured from the centre outwards, so the band enters
                        // one edge and leaves the other whatever the angle. At 0°
                        // this is `-bandWidth + travel * sweep` offset from the
                        // left edge, which is what it was.
                        //
                        // Built once, where the sweep starts, and moved along its
                        // axis each frame rather than rebuilt there: a new
                        // gradient is a new shader, and a loading screen is a
                        // dozen of these animating at once.
                        val head = -span / 2f - bandWidth
                        val band = Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to base,
                                0.5f to highlight,
                                1f to base,
                            ),
                            start = centre + Offset(dx * head, dy * head),
                            end = centre + Offset(
                                dx * (head + bandWidth),
                                dy * (head + bandWidth),
                            ),
                        )

                        onDrawBehind {
                            val along = travel * (sweep?.value ?: 0f)
                            val x = dx * along
                            val y = dy * along
                            translate(x, y) {
                                drawRect(brush = band, topLeft = Offset(-x, -y), size = size)
                            }
                        }
                    }
                }
            )
}

/**
 * One sweep of the lit band, from 0 to 1 and round again, every [duration].
 *
 * `rememberInfiniteTransition` subscribes to the frame clock when it is composed,
 * so each one of these is a subscriber for as long as it lives — which is why a
 * redacted block keeps one for everything inside it rather than one each.
 */
@Composable
internal fun rememberSkeletonSweep(duration: Duration = SkeletonSweep): State<Float> =
    rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration.inWholeMilliseconds.toInt(), easing = LinearEasing),
        ),
        label = "skeletonSweep",
    )

/** What a [SkeletonText] takes by default. */
object SkeletonTextDefaults {
    /** How many lines are drawn. */
    const val Lines: Int = 3

    /** How tall each bar is. */
    val LineHeight: Dp = 12.dp

    /** The room between two bars. */
    val LineSpacing: Dp = 8.dp

    /** How much of the width the last line has. */
    const val LastLineFraction: Float = 0.6f
}

/**
 * Skeleton lines standing in for a paragraph.
 *
 * The last line is shortened, because real text rarely fills its final line and
 * a block of equal-length bars reads as a table rather than as prose.
 *
 * @param lines How many lines to draw.
 * @param lineHeight How tall each bar is, which is less than the line it stands
 *   for.
 * @param verticalArrangement The room between the bars.
 * @param lastLineFraction How much of the width the last line has, where there
 *   is more than one.
 */
@Composable
fun SkeletonText(
    modifier: Modifier = Modifier,
    lines: Int = SkeletonTextDefaults.Lines,
    lineHeight: Dp = SkeletonTextDefaults.LineHeight,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(SkeletonTextDefaults.LineSpacing),
    lastLineFraction: Float = SkeletonTextDefaults.LastLineFraction,
) {
    Column(
        modifier.clearAndSetSemantics { },
        verticalArrangement = verticalArrangement,
    ) {
        repeat(lines) { index ->
            val isLast = index == lines - 1
            Skeleton(
                Modifier
                    .then(
                        if (isLast && lines > 1) {
                            Modifier.fillMaxWidth(lastLineFraction)
                        } else {
                            Modifier.fillMaxWidth()
                        }
                    )
                    .height(lineHeight),
                shape = Theme.shapes.capsule,
            )
        }
    }
}

/**
 * A skeleton shaped like a list row — leading circle, two lines of text.
 *
 * Matches the proportions of a typical `ListItem`, so a list of these does not
 * reflow when the real rows arrive.
 *
 * @param showLeading Whether the row will start with an icon or a picture.
 * @param showSupportingLine Whether it will have a second line.
 */
@Composable
fun SkeletonListItem(
    modifier: Modifier = Modifier,
    showLeading: Boolean = true,
    showSupportingLine: Boolean = true,
) {
    Row(
        modifier
            .clearAndSetSemantics { }
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showLeading) {
            Skeleton(Modifier.size(40.dp), shape = Theme.shapes.pill)
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Skeleton(Modifier.fillMaxWidth(0.55f).height(14.dp), shape = Theme.shapes.capsule)
            if (showSupportingLine) {
                Skeleton(Modifier.fillMaxWidth(0.8f).height(12.dp), shape = Theme.shapes.capsule)
            }
        }
    }
}

/**
 * How much of the crossing distance the lit band takes up.
 *
 * Three fifths, which is what the horizontal wipe always was. Narrower reads as
 * a glare passing over; this reads as a surface being lit, which is the softer
 * of the two and the right one for something that repeats forever.
 */
private const val BandShare = 0.6f

/**
 * One pass of the lit band across a placeholder.
 *
 * `Modifier.shimmer` defaults to it as well, so a hand-built placeholder beside a
 * row of skeletons sweeps in step with them rather than drifting out of phase.
 */
internal val SkeletonSweep: Duration = 1_200.milliseconds
