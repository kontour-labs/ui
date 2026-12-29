package io.kontour.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * A rectangle whose corners curve *continuously* rather than as circular arcs.
 *
 * A [androidx.compose.foundation.shape.RoundedCornerShape] corner is a quarter
 * circle bolted between two straight edges, and the join is a discontinuity in
 * curvature: the edge has none, the arc has all of it, and the eye reads the
 * seam even when it cannot name it. A squircle spends part of the corner easing
 * curvature in and part easing it out, so the transition has no seam. It is what
 * iOS has drawn since the 7 icon grid and what Figma calls corner smoothing.
 *
 * The construction is the standard one: each corner is a shortened circular arc
 * with a cubic Bézier on either side blending it into the straight edge.
 * [smoothing] is the fraction of the corner's 90° given over to those blends —
 * `0f` is exactly a rounded rectangle, `1f` gives the arc nothing at all.
 * [DefaultSmoothing] is 0.6, which is close to the system corner curve on iOS.
 *
 * ### What it costs
 *
 * `createOutline` returns [Outline.Generic], not [Outline.Rounded], wherever a
 * corner smooths. A generic outline clips through a path rather than a fast
 * rounded-rect path, and the same is true of the border and the shadow. Every
 * rung of the token scale pays it, the two small ones included: continuity that
 * stops partway up a scale is a discontinuity *in* the scale, and a badge with a
 * corner from a different design system to the card under it is more visible
 * than the cost. What does not pay it is a shape with nothing to smooth — no
 * smoothing, or every corner saturated on both its edges, which is a circle: an
 * avatar, a status dot, a radio ring. That is exactly a rounded rectangle, and
 * is handed out as one. A [Shapes.pill] wider than it is tall does smooth along
 * its long edges, and pays.
 *
 * Where only the *clip* has to be fast, `clipProxy` stands in for the path.
 *
 * The path is cached on the size, the four resolved radii and the layout
 * direction, so a shape that draws every frame at a steady size builds its path
 * once.
 *
 * ### Degenerate corners
 *
 * Two cases have to be handled rather than assumed away, because both produce a
 * self-intersecting path rather than an error:
 *
 * - A radius larger than the space available. Each corner gets a *budget* — its
 *   share of each adjacent edge, split with the other corner on that edge in
 *   proportion to the two radii — and is clamped to it.
 * - A corner at, or near, its budget. Smoothing needs room *beyond* the radius
 *   to put the blends in, so it tapers to zero as the corner saturates. A
 *   fully-saturated corner is a semicircle and there is nothing to smooth.
 *
 * A radius of zero draws a square corner, which is what makes [Shapes.sheet] —
 * a squircle with its bottom two corners zeroed — come out right.
 *
 * @param topStart The corner at the top, where a line of text starts.
 * @param topEnd The corner at the top, where a line of text ends.
 * @param bottomEnd The corner at the bottom, where a line of text ends.
 * @param bottomStart The corner at the bottom, where a line of text starts.
 * @property smoothing How gradually the edge turns into the corner: 0 is a
 *   plain rounded corner.
 */
@Immutable
class SquircleShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val smoothing: Float = DefaultSmoothing,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = SquircleShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)

    /**
     * The same corners, drawn on a different curve.
     *
     * [copy] is `CornerBasedShape`'s own override and its signature is the four
     * corners, so it cannot carry a fifth argument — which is right, because
     * every derived shape in the library (`inset`, `outset`, `atLeast`,
     * `lerpCorners`, `topCornersOnly`, `rampedFrom`) wants the receiver's own
     * smoothing and gets it. This is the one case that does not: a shape sitting
     * inside a device's bezel takes the bezel's curve. See `DeviceCorners`.
     *
     * **Returns `this` when nothing changes**, which is load-bearing rather than
     * tidy. The caller is a `remember` key and a `SquirclePaths` cache slot, so
     * a new-but-equal instance for every device the table does not name would
     * double the shape count for no drawn difference.
     *
     * @param smoothing How gradually the edge turns into the corner: 0 is a
     *   plain rounded corner.
     */
    fun withSmoothing(smoothing: Float): SquircleShape =
        if (smoothing == this.smoothing) {
            this
        } else {
            SquircleShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)
        }

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) {
            return Outline.Rectangle(Rect(Offset.Zero, size))
        }

        // The four resolved radii arrive in logical order. Everything below works
        // in visual order, which is the same mapping RoundedCornerShape does.
        val ltr = layoutDirection == LayoutDirection.Ltr
        val topLeft = if (ltr) topStart else topEnd
        val topRight = if (ltr) topEnd else topStart
        val bottomRight = if (ltr) bottomEnd else bottomStart
        val bottomLeft = if (ltr) bottomStart else bottomEnd

        // The path cache first: a hit needs neither the corners nor the
        // shortcut, and a size that was a rounded rectangle never made an entry.
        val cached = SquirclePaths.find(size, topLeft, topRight, bottomRight, bottomLeft, smoothing)
        if (cached != null) return Outline.Generic(cached)

        // Worked out once and handed to both: the shortcut and the path used to
        // build the four corners each.
        val corners = corners(size, topLeft, topRight, bottomRight, bottomLeft)
        roundRectOrNull(size, corners)?.let { return Outline.Rounded(it) }

        val path = buildPath(corners)
        SquirclePaths.put(size, topLeft, topRight, bottomRight, bottomLeft, smoothing, path)
        return Outline.Generic(path)
    }

    /**
     * The outline as a rounded rectangle, where that is exactly what it is: no
     * smoothing at all, or every corner saturated on both its edges — a circle, a
     * status dot, a radio ring, an icon button. Null where any corner smooths.
     *
     * **Exactly, not nearly.** Such a corner's two blends are empty (see
     * [params]), so the path [buildPath] would draw is four circular arcs and
     * straight edges, the same outline drawn as an [Outline.Rounded] instead. And
     * that is what Skia has a fast path for: a clip, a fill or a shadow of a
     * rounded rectangle is worked out analytically, where a generic path is
     * masked, and on iOS, where the scene is drawn again whenever anything moves,
     * that mask is rebuilt with it. Every avatar in a scrolling list paid it.
     */
    private fun roundRectOrNull(size: Size, corners: List<Corner>): RoundRect? {
        for (corner in corners) {
            val radius = drawnRadius(corner)
            if (radius <= 0f) continue
            // The same two numbers [params] draws each side's blend from, so the
            // shortcut is taken exactly where the path would have no blend in it.
            //
            // It asked whether the smoothing was *above* nought, and the path asks
            // whether it is anything else: a negative smoothing, which the path
            // draws as an arc reaching past the quarter, was handed out as a plain
            // rounded rectangle, and the clip, fill and shadow disagreed with the
            // shape.
            val sIn = min(smoothing, (corner.budgetIn / radius - 1f).coerceIn(0f, 1f))
            val sOut = min(smoothing, (corner.budgetOut / radius - 1f).coerceIn(0f, 1f))
            if (sIn != 0f || sOut != 0f) return null
        }
        return roundRectOf(size, corners)
    }

    /**
     * The rounded rectangle of the radii this shape *draws* at [size], smoothed or
     * not: each corner clamped to half the short side and to its share of both its
     * edges, as [params] clamps it. What [Shape.clipProxy] stands in with.
     */
    internal fun drawnRoundRect(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
    ): RoundRect = roundRectOf(size, corners(size, topLeft, topRight, bottomRight, bottomLeft))

    private fun roundRectOf(size: Size, corners: List<Corner>): RoundRect = RoundRect(
        rect = Rect(Offset.Zero, size),
        topLeft = CornerRadius(drawnRadius(corners[0])),
        topRight = CornerRadius(drawnRadius(corners[1])),
        bottomRight = CornerRadius(drawnRadius(corners[2])),
        bottomLeft = CornerRadius(drawnRadius(corners[3])),
    )

    /** The radius [corner] is drawn at: its own, clamped to its share of each edge. */
    private fun drawnRadius(corner: Corner): Float =
        min(corner.radius, min(corner.budgetIn, corner.budgetOut)).coerceAtLeast(0f)

    private fun buildPath(corners: List<Corner>): Path {
        val path = Path()
        val geometry = geometryOf(corners)

        // Start on the top edge, just past whatever the top-left corner consumes,
        // then run clockwise. Each corner ends exactly where the next one starts,
        // so the only explicit line is the one closing each edge.
        val first = corners[0]
        path.moveTo(
            first.point.x + first.outgoing.x * geometry[0].params.outgoing.p,
            first.point.y + first.outgoing.y * geometry[0].params.outgoing.p,
        )

        for (i in 1..3) appendCorner(path, corners[i], geometry[i])
        // Corner 0 is the one we started inside, so it closes the ring.
        appendCorner(path, corners[0], geometry[0])
        path.close()
        return path
    }

    /**
     * The four corners' curves — everything about them that takes trigonometry —
     * from [SquircleCorners] when the size does not bear on them.
     *
     * **A corner with room on both its edges is the same at every size.** Its
     * radius is its own, both its sides are smoothed in full, and its reach is
     * `(1 + smoothing)` times the radius: nothing in it reads the size until the
     * edges get short enough to clamp it. So a sheet, whose height changes on
     * every frame it is dragged and whose path was rebuilt from scratch each
     * time — forty-odd sines, cosines and tangents a frame, reported as a
     * floating sheet that *"really stutters"* — works its corners out once per
     * radius and only places them after that. A corner that is clamped is worked
     * out as it always was.
     */
    private fun geometryOf(corners: List<Corner>): Array<CornerGeometry> {
        val roomy = corners.all { corner ->
            // `max(1, 1 + smoothing)`: the arc itself has to fit too, which for
            // a smoothing below zero is the larger of the two.
            corner.radius == 0f || minOf(corner.budgetIn, corner.budgetOut) >= maxOf(1f, 1f + smoothing) * corner.radius
        }
        if (!roomy) return Array(4) { geometry(corners[it]) }
        val tl = corners[0].radius
        val tr = corners[1].radius
        val br = corners[2].radius
        val bl = corners[3].radius
        SquircleCorners.find(tl, tr, br, bl, smoothing)?.let { return it }
        return Array(4) { geometry(corners[it]) }.also { SquircleCorners.put(tl, tr, br, bl, smoothing, it) }
    }

    /**
     * One corner's curve, worked out.
     *
     * **With no trigonometry of its own.** Where the arc starts is a quarter turn
     * per corner — the edges are the axes, so the direction back along the
     * outgoing edge is one of four, and was an `atan2` of a unit vector along an
     * axis — plus the incoming side's share of the quarter. Where it ends is the
     * outgoing side's arc endpoint, which [side] has already worked out in the
     * edge's own axes: the direction from the centre is `u cos h − v sin h` for
     * that side's half-angle `h`. It was a cosine and a sine of the angle the
     * arc swept to, which is the same point reached the long way round.
     */
    private fun geometry(corner: Corner): CornerGeometry {
        SquircleCornerCount.computed++
        val param = params(corner)
        if (param.radius <= 0f) return CornerGeometry.Square
        val u = corner.incoming
        val v = corner.outgoing
        val away = param.outgoing
        return CornerGeometry(
            param,
            sweepStart = corner.sweepBase + param.arcStartDegrees,
            endCos = u.x * away.cos - v.x * away.sin,
            endSin = u.y * away.cos - v.y * away.sin,
        )
    }

    /**
     * The four corners in travel order, clockwise from the top-left, each with its
     * radius and its budget on the two edges it touches. What the path is drawn
     * from, and what [reaches] measures, so the two cannot disagree.
     */
    private fun corners(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
    ): List<Corner> {
        val w = size.width
        val h = size.height
        val ceiling = min(w, h) / 2f

        // Clamp to the half-dimension first so the budgets below are computed from
        // radii that could actually be drawn.
        val tl = topLeft.coerceIn(0f, ceiling)
        val tr = topRight.coerceIn(0f, ceiling)
        val br = bottomRight.coerceIn(0f, ceiling)
        val bl = bottomLeft.coerceIn(0f, ceiling)

        // Budgets in travel order: the edge this corner is entered along, then
        // the one it leaves along. Top-left is entered up the left edge, which it
        // shares with bottom-left, and left along the top edge, shared with
        // top-right.
        return listOf(
            Corner(
                Offset(0f, 0f), Offset(0f, -1f), Offset(1f, 0f), tl,
                share(tl, bl, h), share(tl, tr, w), sweepBase = -180f,
            ),
            Corner(
                Offset(w, 0f), Offset(1f, 0f), Offset(0f, 1f), tr,
                share(tr, tl, w), share(tr, br, h), sweepBase = -90f,
            ),
            Corner(
                Offset(w, h), Offset(0f, 1f), Offset(-1f, 0f), br,
                share(br, tr, h), share(br, bl, w), sweepBase = 0f,
            ),
            Corner(
                Offset(0f, h), Offset(-1f, 0f), Offset(0f, -1f), bl,
                share(bl, br, w), share(bl, tl, h), sweepBase = 90f,
            ),
        )
    }

    /**
     * How far each corner's curve runs along its two edges, for the visual radii
     * [createOutline] is handed — which is where the edge stops being straight.
     */
    internal fun reaches(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
    ): CornerReaches {
        val params = corners(size, topLeft, topRight, bottomRight, bottomLeft).map { params(it) }
        // Each corner is entered along one edge and left along the other, so which
        // of its two sides is the horizontal one alternates around the ring.
        return CornerReaches(
            topLeft = Offset(params[0].outgoing.p, params[0].incoming.p),
            topRight = Offset(params[1].incoming.p, params[1].outgoing.p),
            bottomRight = Offset(params[2].outgoing.p, params[2].incoming.p),
            bottomLeft = Offset(params[3].incoming.p, params[3].outgoing.p),
        )
    }

    /**
     * How much of **one** edge this corner may spend.
     *
     * Split with the other corner on that edge in proportion to the two radii, so
     * a large corner beside a small one gets most of the edge rather than half of
     * it.
     */
    private fun share(radius: Float, otherOnEdge: Float, edgeLength: Float): Float {
        if (radius == 0f) return 0f
        return radius / (radius + otherOnEdge) * edgeLength
    }

    /**
     * The corner's geometry, with **each side smoothed as far as its own edge
     * allows**.
     *
     * ### Why the two sides are not asked the same question
     *
     * Smoothing needs room past the radius to put its blend in — `(1 + s)` times
     * the radius along the edge — so a corner that has spent its whole share of
     * an edge on the arc has none left on that side. That much was always true.
     * What was wrong was taking the *tighter* of the two edges and applying it to
     * both, because it makes one saturated edge silently square off the other.
     *
     * A capsule is where that bites, and a capsule is most of this library.
     * `Shapes.control` is half the short side, so on any button the two corners
     * at one end meet in the middle of that end with nothing between them: the
     * short edge is saturated, exactly and always. Under the old rule that
     * dropped the smoothing on the *long* edge too, and the result is a plain
     * circular arc — so every `Button`, `IconButton`, `Chip`, `Tag`, `FAB`,
     * `Toolbar`, `Tab` and `Switch` in the library drew a rounded rectangle while
     * naming a squircle and paying [Outline.Generic] for it. Against a `Card`,
     * which is not saturated and does smooth, the two read as corners from
     * different design systems, which is the entire complaint the shape scale
     * exists to answer.
     *
     * Per-edge, the same corner keeps its full arc where the end meets its
     * neighbour and eases into the long edge where there is room. The extent does
     * not change — a button is still exactly as round at its ends, within a
     * fifth of a percent of area — but the curvature no longer steps from the arc
     * to the straight edge.
     *
     * It also settles the exceptions by construction rather than by a list. A
     * square box at capsule radius saturates on *both* edges, so an `IconButton`,
     * an `Avatar`, a status dot and a radio ring stay true circles with nothing
     * opting them out.
     */
    private fun params(corner: Corner): CornerParams {
        // The arc has to fit on both edges before either side can smooth.
        val radius = min(corner.radius, min(corner.budgetIn, corner.budgetOut))
        if (radius <= 0f) return CornerParams.Square

        val sIn = min(smoothing, (corner.budgetIn / radius - 1f).coerceIn(0f, 1f))
        val sOut = min(smoothing, (corner.budgetOut / radius - 1f).coerceIn(0f, 1f))

        return CornerParams(
            radius = radius,
            incoming = side(radius, sIn, corner.budgetIn),
            outgoing = side(radius, sOut, corner.budgetOut),
            // Each side gives up `45 * s` degrees of the quarter to its blend.
            arcStartDegrees = 45f * sIn,
            arcDegrees = 90f - 45f * (sIn + sOut),
        )
    }

    /**
     * One side of a corner: how far it reaches along its edge, and the cubic that
     * gets it there.
     *
     * [CornerSide.projection] is where the arc ends, measured from the corner
     * point along the edge, and [CornerSide.offset] is how far that point sits
     * off the edge — `r(1 - sin 45s)` and `r(1 - cos 45s)`, which is just the arc
     * endpoint written in the edge's own axes. The rest of the reach is the
     * blend: [CornerSide.c] and the offset set the tangent at the arc, in the
     * ratio `tan 45s` so the cubic arrives along it, and [CornerSide.a] and
     * [CornerSide.b] run along the straight edge so it leaves with no curvature
     * at all.
     *
     * The projection used to be derived from the arc's chord, which is the same
     * number only while both sides are smoothed equally — the chord lies at 45°
     * to the edges exactly then and not otherwise.
     */
    private fun side(radius: Float, s: Float, budget: Float): CornerSide {
        val angle = halfAngle(s)
        val sinH = angle.sin
        val cosH = angle.cos
        val projection = radius * (1f - sinH)
        val offset = radius * (1f - cosH)
        // `tan(h/2) cos h`, with the half-angle tangent as `sin h / (1 + cos h)`:
        // the same number from the sine and cosine already in hand, where it was
        // a tangent and a second cosine of its own.
        val c = radius * (sinH / (1f + cosH)) * cosH
        val p = min((1f + s) * radius, budget)
        val b = ((p - projection - c) / 3f).coerceAtLeast(0f)
        return CornerSide(a = 2f * b, b = b, c = c, offset = offset, p = p, projection = projection, sin = sinH, cos = cosH)
    }

    /**
     * The sine and cosine of a side's half-angle, `45 s` degrees.
     *
     * **Worked out once per shape, not once per side.** A side smooths by the
     * shape's own [smoothing] unless its edge is too short for it, and an edge is
     * that short only where a corner nearly fills it — so almost every side of
     * almost every path asks for the same two numbers. Kept on the shape the
     * first time they are asked for, rather than when it is made, because a
     * shape is made on every frame of a morph and most are only ever looked up.
     * No smoothing at all is exact without asking. Anything else is worked out.
     */
    private fun halfAngle(s: Float): HalfAngle {
        if (s == 0f) return HalfAngle.Zero
        if (s != smoothing) return HalfAngle.of(s)
        return ownHalfAngle ?: HalfAngle.of(s).also { ownHalfAngle = it }
    }

    /** [halfAngle] of [smoothing]. Immutable once written, so a race only works it out twice. */
    private var ownHalfAngle: HalfAngle? = null

    private fun appendCorner(path: Path, corner: Corner, geometry: CornerGeometry) {
        val param = geometry.params
        val point = corner.point
        val u = corner.incoming
        val v = corner.outgoing

        if (param.radius <= 0f) {
            path.lineTo(point.x, point.y)
            return
        }

        val into = param.incoming
        val away = param.outgoing

        val start = Offset(point.x - u.x * into.p, point.y - u.y * into.p)
        path.lineTo(start.x, start.y)

        // Two control points still on the straight edge, so the curve leaves it
        // with no curvature at all, and a third that *is* the arc's start —
        // `projection` along the edge, `offset` off it. The gap between the last
        // two sets the tangent there, so the cubic meets the arc going the way
        // the arc goes.
        val a = into.a
        val b = into.b
        path.cubicTo(
            start.x + u.x * a, start.y + u.y * a,
            start.x + u.x * (a + b), start.y + u.y * (a + b),
            point.x - u.x * into.projection + v.x * into.offset,
            point.y - u.y * into.projection + v.y * into.offset,
        )

        val centre = Offset(
            point.x - u.x * param.radius + v.x * param.radius,
            point.y - u.y * param.radius + v.y * param.radius,
        )
        val sweepStart = geometry.sweepStart
        path.arcTo(
            rect = Rect(
                centre.x - param.radius,
                centre.y - param.radius,
                centre.x + param.radius,
                centre.y + param.radius,
            ),
            startAngleDegrees = sweepStart,
            sweepAngleDegrees = param.arcDegrees,
            forceMoveTo = false,
        )

        // Where the arc actually finished, rather than where the maths says it
        // should have — the mirrored blend is relative to it.
        val end = Offset(
            centre.x + param.radius * geometry.endCos,
            centre.y + param.radius * geometry.endSin,
        )

        // The same three mirrored, anchored on `end` and using the outgoing
        // side's own blend: `offset` back onto the edge line, then `c`, `b`, `a`
        // along it.
        val outA = away.a
        val outB = away.b
        val outC = away.c
        path.cubicTo(
            end.x + u.x * away.offset + v.x * outC,
            end.y + u.y * away.offset + v.y * outC,
            end.x + u.x * away.offset + v.x * (outB + outC),
            end.y + u.y * away.offset + v.y * (outB + outC),
            end.x + u.x * away.offset + v.x * (outA + outB + outC),
            end.y + u.y * away.offset + v.y * (outA + outB + outC),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SquircleShape) return false
        return topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart &&
            smoothing == other.smoothing
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + smoothing.hashCode()
        return result
    }

    override fun toString(): String =
        "SquircleShape(topStart=$topStart, topEnd=$topEnd, bottomEnd=$bottomEnd, " +
            "bottomStart=$bottomStart, smoothing=$smoothing)"

    companion object {
        /**
         * The house corner smoothing, 0.6.
         *
         * Chosen to sit close to the iOS system corner curve. It is a constant
         * rather than a [Shapes] field because a scale with two different
         * smoothings in it is a scale whose corners do not match each other; a
         * consumer who wants a different one passes it to every [SquircleShape]
         * they build, which is the point at which they will notice.
         */
        const val DefaultSmoothing: Float = 0.6f

    }
}

/**
 * A squircle with the same [CornerSize] on all four corners.
 *
 * @param corner The size of every corner.
 * @param smoothing How gradually the edge turns into the corner: 0 is a plain
 *   rounded corner.
 */
fun SquircleShape(
    corner: CornerSize,
    smoothing: Float = SquircleShape.DefaultSmoothing,
): SquircleShape = SquircleShape(corner, corner, corner, corner, smoothing)

/**
 * A squircle with the same radius on all four corners.
 *
 * @param radius The radius of every corner.
 * @param smoothing How gradually the edge turns into the corner: 0 is a plain
 *   rounded corner.
 */
fun SquircleShape(radius: Dp, smoothing: Float = SquircleShape.DefaultSmoothing): SquircleShape =
    SquircleShape(CornerSize(radius), CornerSize(radius), CornerSize(radius), CornerSize(radius), smoothing)

/**
 * A squircle with a radius per corner, in logical (start/end) order.
 *
 * @param topStart The corner at the top, where a line of text starts.
 * @param topEnd The corner at the top, where a line of text ends.
 * @param bottomEnd The corner at the bottom, where a line of text ends.
 * @param bottomStart The corner at the bottom, where a line of text starts.
 * @param smoothing How gradually the edge turns into the corner: 0 is a plain
 *   rounded corner.
 */
fun SquircleShape(
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
    smoothing: Float = SquircleShape.DefaultSmoothing,
): SquircleShape = SquircleShape(
    CornerSize(topStart),
    CornerSize(topEnd),
    CornerSize(bottomEnd),
    CornerSize(bottomStart),
    smoothing,
)

/**
 * How far each corner's curve runs along its two edges, in px from the corner's
 * point, with the corners in visual order: [Offset.x] along the horizontal edge,
 * [Offset.y] along the vertical one. Past it, the edge is straight.
 */
internal class CornerReaches(
    val topLeft: Offset,
    val topRight: Offset,
    val bottomRight: Offset,
    val bottomLeft: Offset,
)

/**
 * Where this shape's edges stop being straight, drawn at [size].
 *
 * For a [SquircleShape], the reach its path is built from — smoothing included,
 * so a little over the radius wherever there is room. For any other corner shape,
 * the radius. Both see the corners as the outline does: scaled down in pairs when
 * two on one side would overlap, and swapped start for end right to left.
 */
internal fun CornerBasedShape.cornerReaches(
    size: Size,
    density: Density,
    layoutDirection: LayoutDirection,
): CornerReaches {
    var topStart = topStart.toPx(size, density)
    var topEnd = topEnd.toPx(size, density)
    var bottomEnd = bottomEnd.toPx(size, density)
    var bottomStart = bottomStart.toPx(size, density)
    // The same scaling CornerBasedShape.createOutline does before it hands the
    // radii to the shape.
    val minDimension = size.minDimension
    if (topStart + bottomStart > minDimension) {
        val scale = minDimension / (topStart + bottomStart)
        topStart *= scale
        bottomStart *= scale
    }
    if (topEnd + bottomEnd > minDimension) {
        val scale = minDimension / (topEnd + bottomEnd)
        topEnd *= scale
        bottomEnd *= scale
    }
    val ltr = layoutDirection == LayoutDirection.Ltr
    val topLeft = if (ltr) topStart else topEnd
    val topRight = if (ltr) topEnd else topStart
    val bottomRight = if (ltr) bottomEnd else bottomStart
    val bottomLeft = if (ltr) bottomStart else bottomEnd

    if (this is SquircleShape) return reaches(size, topLeft, topRight, bottomRight, bottomLeft)
    fun radius(r: Float) = r.coerceIn(0f, minDimension).let { Offset(it, it) }
    return CornerReaches(radius(topLeft), radius(topRight), radius(bottomRight), radius(bottomLeft))
}

private const val DEG = PI / 180.0

private class Corner(
    val point: Offset,
    val incoming: Offset,
    val outgoing: Offset,
    val radius: Float,
    /** This corner's share of the edge it is entered along. */
    val budgetIn: Float,
    /** Its share of the edge it leaves along. */
    val budgetOut: Float,
    /**
     * The angle, in degrees, of the direction back along [outgoing]: where this
     * corner's arc is measured from. One of four, since the edges are the axes.
     */
    val sweepBase: Float,
)

/** The sine and cosine of a side's half-angle, `45 s` degrees: see `SquircleShape.halfAngle`. */
private class HalfAngle(val sin: Float, val cos: Float) {
    companion object {
        val Zero = HalfAngle(0f, 1f)

        fun of(s: Float): HalfAngle {
            val radians = 45.0 * s * DEG
            return HalfAngle(sin(radians).toFloat(), cos(radians).toFloat())
        }
    }
}

/**
 * One half of a corner: the reach along its edge, and the cubic that gets there.
 *
 * @param a How far the blend runs straight along the edge before it starts to
 *   turn. Twice [b], so the curvature leaves the edge at zero.
 * @param b The second straight run.
 * @param c Toward the corner point along the edge, and [offset] away from it, in
 *   the ratio that puts the cubic's last leg on the arc's tangent.
 * @param offset How far the arc's endpoint sits off this edge.
 * @param p Total reach along the edge, from the corner point.
 * @param projection Where the arc's endpoint sits along the edge, from the
 *   corner point. `p - projection` is what the blend spends.
 * @param sin The sine of the side's half-angle, which [projection] is made from.
 * @param cos Its cosine, which [offset] is made from.
 */
private class CornerSide(
    val a: Float,
    val b: Float,
    val c: Float,
    val offset: Float,
    val p: Float,
    val projection: Float,
    /** The sine of the side's half-angle: where the arc ends, along the edge. */
    val sin: Float,
    /** Its cosine: where the arc ends, off the edge. */
    val cos: Float,
) {
    companion object {
        val None = CornerSide(0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f)
    }
}

private class CornerParams(
    val radius: Float,
    val incoming: CornerSide,
    val outgoing: CornerSide,
    /** How far past the edge-perpendicular the arc starts, in degrees. */
    val arcStartDegrees: Float,
    val arcDegrees: Float,
) {
    companion object {
        val Square = CornerParams(0f, CornerSide.None, CornerSide.None, 0f, 0f)
    }
}

/**
 * A corner's curve with the trigonometry done: its sides and arc, where the arc
 * starts, and the direction from its centre to where it ends. Relative to the
 * corner, so the same one is placed at any size.
 */
private class CornerGeometry(
    val params: CornerParams,
    val sweepStart: Float,
    val endCos: Float,
    val endSin: Float,
) {
    companion object {
        val Square = CornerGeometry(CornerParams.Square, 0f, 0f, 0f)
    }
}

/** How many squircle corners have been worked out in this process, for a test to count. */
internal object SquircleCornerCount {
    var computed: Int = 0
}

/** Empties both squircle caches, so a test can compare a path built from scratch. */
internal fun clearSquircleCaches() {
    SquircleCorners.clear()
    SquirclePaths.clear()
}

private class CachedCorners(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float,
    val smoothing: Float,
    val corners: Array<CornerGeometry>,
)

/**
 * Corner curves worked out lately, by their radii and smoothing alone: see
 * `SquircleShape.geometryOf`. Direct-mapped and unsynchronised for the reasons
 * [SquirclePaths] gives.
 */
private object SquircleCorners {
    private const val Capacity = 64

    private val entries = arrayOfNulls<CachedCorners>(Capacity)

    fun clear() = entries.fill(null)

    fun find(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float, smoothing: Float): Array<CornerGeometry>? {
        val entry = entries[slot(topLeft, topRight, bottomRight, bottomLeft, smoothing)] ?: return null
        return entry.corners.takeIf {
            entry.topLeft == topLeft && entry.topRight == topRight && entry.bottomRight == bottomRight &&
                entry.bottomLeft == bottomLeft && entry.smoothing == smoothing
        }
    }

    fun put(
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
        smoothing: Float,
        corners: Array<CornerGeometry>,
    ) {
        entries[slot(topLeft, topRight, bottomRight, bottomLeft, smoothing)] =
            CachedCorners(topLeft, topRight, bottomRight, bottomLeft, smoothing, corners)
    }

    private fun slot(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float, smoothing: Float): Int {
        var hash = topLeft.toRawBits()
        hash = hash * 31 + topRight.toRawBits()
        hash = hash * 31 + bottomRight.toRawBits()
        hash = hash * 31 + bottomLeft.toRawBits()
        hash = hash * 31 + smoothing.toRawBits()
        return (hash xor (hash ushr 16)) and (Capacity - 1)
    }
}

private class CachedPath(
    private val size: Size,
    private val topLeft: Float,
    private val topRight: Float,
    private val bottomRight: Float,
    private val bottomLeft: Float,
    private val smoothing: Float,
    val path: Path,
) {
    fun matches(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
        smoothing: Float,
    ): Boolean =
        this.size == size &&
            this.topLeft == topLeft &&
            this.topRight == topRight &&
            this.bottomRight == bottomRight &&
            this.bottomLeft == bottomLeft &&
            this.smoothing == smoothing
}

/**
 * Every squircle path built lately, for the whole process rather than per shape.
 *
 * ### Why it cannot belong to the instance
 *
 * It did, four entries deep, and that was already tight: the semantic tokens
 * alias the scale — `Shapes.container` **is** `Shapes.medium`, one object shared
 * by every card, row, menu, popover and drawer on screen — so four distinct
 * sizes is an ordinary page rather than a busy one.
 *
 * What it could not cover at all is a **derived** shape. `inset`, `outset`,
 * `atLeast` and `lerpCorners` all go through `copy`, which is a new
 * `SquircleShape` with an empty cache, and nine call sites build one *in
 * composition* without remembering it. Every recomposition therefore threw the
 * cache away and rebuilt the path — four corners of trigonometry and twelve
 * cubic segments — and two of those sites do it on every frame of an animation
 * with the result feeding a `graphicsLayer` shadow, which re-rasterises the blur
 * with it.
 *
 * Keyed on what a path *is* rather than on who asked for it, two instances that
 * resolve to the same corners share one entry, so a fresh `copy` of a shape
 * already on screen is free. The `remember`s at those call sites are still worth
 * having and are still there; this is what makes forgetting one cost a lookup
 * instead of a rebuild.
 *
 * ### Direct-mapped, not searched
 *
 * One slot per hash, collisions evict. A miss costs a rebuild, which is what the
 * old cache paid on every miss anyway, and the lookup stays a single array read
 * however large this grows — where a linear scan would put the cost of the cache
 * on the page that needs it least.
 *
 * Not synchronised, which is the same trade the per-instance array made: a shape
 * is used from the thread that draws it, entries are immutable once written, and
 * the worst a race can do is rebuild a path that had already been built.
 *
 * ### One `Path` handed to several callers
 *
 * As before. Two cards of the same size shared an object under the old cache
 * too; what is new is that two cards of the same size with *different* shape
 * instances do. Nothing in the library mutates a path it did not build —
 * `backdropGround` copies into its own through `addOutline`, which is the one
 * place that takes an outline apart.
 */
private object SquirclePaths {

    /**
     * Enough for a page, and a power of two so the mask below is the modulo.
     *
     * A screen holds a few dozen distinct container sizes once list rows, menus,
     * chips and badges are counted. 128 entries is a few kilobytes of references
     * against a rebuild each, which is the cheapest thing in this file to be
     * generous with.
     */
    private const val Capacity = 128

    private val entries = arrayOfNulls<CachedPath>(Capacity)

    fun clear() = entries.fill(null)

    fun find(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
        smoothing: Float,
    ): Path? {
        val entry = entries[slot(size, topLeft, topRight, bottomRight, bottomLeft, smoothing)]
        return entry?.takeIf {
            it.matches(size, topLeft, topRight, bottomRight, bottomLeft, smoothing)
        }?.path
    }

    fun put(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
        smoothing: Float,
        path: Path,
    ) {
        entries[slot(size, topLeft, topRight, bottomRight, bottomLeft, smoothing)] =
            CachedPath(size, topLeft, topRight, bottomRight, bottomLeft, smoothing, path)
    }

    /**
     * The bits of a float rather than the float, so `-0f` and `0f` do not collide
     * with each other's entries and a `NaN` cannot make every lookup a hit.
     */
    private fun slot(
        size: Size,
        topLeft: Float,
        topRight: Float,
        bottomRight: Float,
        bottomLeft: Float,
        smoothing: Float,
    ): Int {
        var hash = size.width.toRawBits()
        hash = hash * 31 + size.height.toRawBits()
        hash = hash * 31 + topLeft.toRawBits()
        hash = hash * 31 + topRight.toRawBits()
        hash = hash * 31 + bottomRight.toRawBits()
        hash = hash * 31 + bottomLeft.toRawBits()
        hash = hash * 31 + smoothing.toRawBits()
        // Folded, because the low bits of a multiply-by-31 chain over float bits
        // are far less varied than the high ones and the mask only keeps the low.
        return (hash xor (hash ushr 16)) and (Capacity - 1)
    }
}

/**
 * A shape to **clip** by in place of this one, where that is cheaper and looks
 * the same: a [SquircleShape]'s corners as a rounded rectangle.
 *
 * A squircle's outline is a generic path, and Skia masks a path clip where it
 * works a rounded rectangle's out analytically. The two differ by at most
 * 1.25% of the radius at the default smoothing, with the squircle inside —
 * measured against the path [SquircleShape] builds, the largest gap is at 45°
 * through the corner — so content clipped by this reaches under half a dp past
 * the squircle at a 34dp corner, inside the anti-aliased edge the ground is
 * drawn with. Any rounded rectangle wholly inside the squircle has to start
 * where its blend does, at `(1 + smoothing)` times the radius, and cuts a fifth
 * of the radius off what is in the corner, which is seen.
 *
 * For a clip and a shadow only. The ground and the edge are what make a
 * squircle look like one, and are drawn with the shape itself.
 *
 * A shape that is not a squircle, or has one inside it that it can stand in for
 * — [ClipProxied] — is its own proxy, or that one.
 */
internal fun Shape.clipProxy(): Shape = when (this) {
    is SquircleShape -> SquircleClip(this)
    is ClipProxied -> clipProxy()
    else -> this
}

/**
 * [squircle]'s corners as a rounded rectangle, at the radii it draws them.
 *
 * **Not a `RoundedCornerShape` of the same corner sizes**, which is what this was.
 * The two settle a corner too big for its box differently: a rounded rectangle
 * scales a pair down only once the two on one side overlap, and a squircle clamps
 * every corner to half the short side and shares each edge between its two
 * corners. So a row with 24dp corners at the top and 4dp at the bottom, 40dp
 * tall, drew 20dp corners and was clipped at 24 — cutting into content inside
 * the squircle's edge. Resolved by the squircle, the two agree wherever a corner
 * is clamped and are the same numbers wherever it is not.
 *
 * Corner-based, so `lerpCorners` and the rest of the shape algebra carry it as
 * they carry the squircle; a sheet's morph between two proxies stays a rounded
 * rectangle the whole way.
 */
private class SquircleClip(private val squircle: SquircleShape) :
    CornerBasedShape(squircle.topStart, squircle.topEnd, squircle.bottomEnd, squircle.bottomStart) {

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = SquircleClip(SquircleShape(topStart, topEnd, bottomEnd, bottomStart, squircle.smoothing))

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) {
            return Outline.Rectangle(Rect(Offset.Zero, size))
        }
        val ltr = layoutDirection == LayoutDirection.Ltr
        return Outline.Rounded(
            squircle.drawnRoundRect(
                size,
                topLeft = if (ltr) topStart else topEnd,
                topRight = if (ltr) topEnd else topStart,
                bottomRight = if (ltr) bottomEnd else bottomStart,
                bottomLeft = if (ltr) bottomStart else bottomEnd,
            )
        )
    }

    override fun equals(other: Any?): Boolean = other is SquircleClip && other.squircle == squircle

    override fun hashCode(): Int = squircle.hashCode() * 31 + 1

    override fun toString(): String = "SquircleClip($squircle)"
}

/** A shape that knows a cheaper one to clip by: see [Shape.clipProxy]. */
internal interface ClipProxied {
    /** The shape to clip by in place of this one. */
    fun clipProxy(): Shape
}
