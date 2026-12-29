package io.kontour.ui.sheet

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Where one of a [BottomSheet]'s `floatingControls` goes once the sheet is so
 * tall that riding its top edge would take the control off the top of the
 * window.
 *
 * Given to a control with [FloatingControlsScope.atFullHeight]. A control that
 * isn't given one [RidesOff], which is what every floating control did before
 * 0.5.14.
 *
 * **It moves with the sheet.** The move is the last stretch of the sheet's way
 * to the first detent at which the row can't fit above it, the row's height
 * and a gap: with the finger in a drag, on the sheet's own curve in a fling
 * or a settle, and not at all while it is still. A sheet whose highest detent
 * stops short of the top keeps its controls where they always were.
 *
 * ```kotlin
 * BottomSheet(
 *     state = sheet,
 *     floatingControls = {
 *         // Into the top of the full sheet, above its header.
 *         StatusPill(Modifier.atFullHeight(FloatingControlPlacement.Top))
 *         Spacer(Modifier.weight(1f))
 *         // Up from the foot of the screen as the row leaves the top.
 *         Row(Modifier.atFullHeight(FloatingControlPlacement.Bottom)) {
 *             LayersButton()
 *             RecentreButton()
 *         }
 *     },
 * ) { padding -> LazyColumn(contentPadding = padding) { … } }
 * ```
 *
 * **The sheet makes room for a control that comes onto it.** [Top] pushes the
 * sheet's content down by the control's height and a gap, the drag handle's
 * band staying where it is, so a [SheetHeader] or a pinned top part sits under
 * it without the caller doing anything. [Bottom] adds its height and a gap to
 * the bottom of the `PaddingValues` the content is handed, as the safe area
 * is: give it to a list's `contentPadding` and its last rows scroll up from
 * behind it. Both grow with the move, so the content slides rather than jumps.
 */
@Immutable
class FloatingControlPlacement private constructor(
    internal val kind: Kind,
    internal val otherwise: FloatingControlPlacement?,
    internal val scrolls: Boolean = true,
) {
    internal enum class Kind { RidesOff, Top, Bottom, Beside }

    override fun equals(other: Any?): Boolean =
        other is FloatingControlPlacement && other.kind == kind && other.otherwise == otherwise && other.scrolls == scrolls

    override fun hashCode(): Int = (kind.hashCode() * 31 + (otherwise?.hashCode() ?: 0)) * 31 + scrolls.hashCode()

    companion object {
        /**
         * Rides the sheet's top edge off the top of the window, as every
         * floating control did before there was a choice. For a control that
         * means nothing once the sheet covers what is behind it: a recentre
         * on a map the sheet now hides.
         */
        val RidesOff = FloatingControlPlacement(Kind.RidesOff, null)

        /**
         * Stops at the top of the safe area and slides down into the top of
         * the sheet, under its drag handle, as the first thing in it. Keeps its
         * place across the row. For something that says what the sheet is
         * showing: a status, a mode, a back.
         *
         * Once it is in, it scrolls with the sheet's content: up and out of
         * sight as the content scrolls on, the room it took going with it as
         * a collapsing top bar's does, and back as the content returns to its
         * top. Only content that scrolls takes it up: over content that fits,
         * a scroll up moves nothing. For one that stays in the top of the
         * sheet while the content scrolls under it, see [top].
         */
        val Top = FloatingControlPlacement(Kind.Top, null)

        /**
         * [Top], which scrolls with the sheet's content once it is in, or with
         * [scrolls] false, stays in the top of the sheet while the content
         * scrolls under it.
         *
         * @param scrolls Whether it goes up out of sight with the sheet's
         *   content.
         */
        fun top(scrolls: Boolean = true): FloatingControlPlacement =
            if (scrolls) Top else FloatingControlPlacement(Kind.Top, null, scrolls = false)

        /**
         * Floats at the foot of the sheet, over its content, coming up from the
         * bottom of the screen while it leaves the top. Keeps its place across
         * the row. For what the reader still wants at hand while reading the
         * full sheet: play, share, the next one.
         *
         * Over a part pinned to the sheet's bottom, not on it.
         */
        val Bottom = FloatingControlPlacement(Kind.Bottom, null)

        /**
         * Goes out of the sheet's side once the row reaches the top, and stands
         * down the outside of the sheet's edge from the top of the window. On
         * the side with more room, which is the page's side of a sheet aligned
         * to the window's start or end.
         *
         * **They go as a belt**: along the row's line, round the corner and
         * down the edge, the one nearest the side first, so it ends at the
         * foot of the stack and the one furthest from it at the top, and no
         * two ever overlap. A `Row` given this goes as one control; to stand
         * a group's buttons one under another, give each its own, in a
         * [ControlGroup].
         *
         * Only where there is room beside the sheet for the widest of them and
         * a margin either side, which is a sheet narrower than its window:
         * a tablet, a desktop, a phone on its side. Where there isn't, it goes
         * to [otherwise], so one choice covers a phone and a tablet.
         *
         * It moves with the sheet over the same stretch as [Top], every
         * control starting at once and the last landing when a `Top` control
         * beside it does. Under reduced motion it fades out of the row and
         * into its place instead.
         *
         * @param otherwise Where it goes when there is no room beside the
         *   sheet: [RidesOff], [Top] or [Bottom].
         */
        fun beside(otherwise: FloatingControlPlacement = Bottom): FloatingControlPlacement {
            require(otherwise.kind != Kind.Beside) { "beside's otherwise has to be RidesOff, Top or Bottom" }
            return FloatingControlPlacement(Kind.Beside, otherwise)
        }
    }
}

/**
 * The scope a [BottomSheet]'s `floatingControls` are built in: the row's own
 * [RowScope], plus [atFullHeight].
 *
 * Everything a `Row` offers is here unchanged — `weight`, `align` — so the
 * controls written before there was a choice of where they go compile and
 * behave as they did.
 */
@Stable
interface FloatingControlsScope : RowScope {

    /**
     * Where this control goes once the sheet is so tall the row would leave the
     * top of the window. See [FloatingControlPlacement].
     *
     * On one of the row's children: a group of buttons that go together is a
     * `Row` given this, and its buttons move as one. Or on the buttons of a
     * [ControlGroup], which move as one too except beside the sheet, where
     * they stand one under another. A control given none
     * [rides off][FloatingControlPlacement.RidesOff].
     *
     * **It stays the same control wherever it goes.** It is moved, not drawn
     * again somewhere else, so it keeps its state, its focus and the place in
     * the reading order it has above the sheet: before the sheet's content,
     * wherever it is drawn. A screen reader finds the controls where it always
     * found them, which a control moving across the screen as a sheet is
     * dragged would otherwise take from it.
     *
     * @param placement Where it goes.
     */
    fun Modifier.atFullHeight(placement: FloatingControlPlacement): Modifier
}

internal class FloatingControlsScopeImpl(
    private val row: RowScope,
    internal val room: FloatingControlsRoom,
) : FloatingControlsScope, RowScope by row {
    override fun Modifier.atFullHeight(placement: FloatingControlPlacement): Modifier =
        this.then(FullHeightElement(placement, room))
}

/**
 * Controls side by side in the floating row, each of which can be given a
 * place of its own with [atFullHeight][FloatingControlsScope.atFullHeight]: a
 * `Row` whose children can say where they go.
 *
 * A `Row` given a placement moves as one, and beside the sheet it stands as
 * one, across. Give its buttons their placements instead, in a group, and
 * beside the sheet they stand down its edge one under another, while at the
 * top or the foot they go together just as the `Row` would have:
 *
 * ```kotlin
 * ControlGroup {
 *     LayersButton(Modifier.atFullHeight(FloatingControlPlacement.beside()))
 *     RecentreButton(Modifier.atFullHeight(FloatingControlPlacement.beside()))
 * }
 * ```
 *
 * A plain `Row` can't do this, as its children are given a `RowScope` and not
 * the controls' own.
 *
 * @param horizontalArrangement Between the controls, a small gap by default.
 * @param verticalAlignment Where a short control sits against a tall one.
 * @param content The controls.
 */
@Composable
fun FloatingControlsScope.ControlGroup(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Theme.spacing.xs),
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable FloatingControlsScope.() -> Unit,
) {
    val room = (this as FloatingControlsScopeImpl).room
    Row(modifier = modifier, horizontalArrangement = horizontalArrangement, verticalAlignment = verticalAlignment) {
        val scope = remember(this, room) { FloatingControlsScopeImpl(this, room) }
        scope.content()
    }
}

/**
 * The sheet's geometry, as the controls need it: read in layout, from the
 * functions the sheet itself is placed by.
 */
@Stable
internal class FloatingControlsGeometry(
    val sheetTop: Density.() -> Int,
    /** Where the sheet's top would be at another offset. */
    val sheetTopAt: Density.(Int) -> Int,
    val safeTop: Density.() -> Int,
    /** How far a floating sheet's foot stands off the window's. */
    val lift: Density.() -> Int,
)

/**
 * What the floating controls and the sheet under them share: where the row is,
 * how far it has gone off the top, and how much room the controls that come
 * onto the sheet take there.
 */
@Stable
internal class FloatingControlsRoom(private val state: SheetState, private val gap: Dp) {
    var geometry by mutableStateOf<FloatingControlsGeometry?>(null)
    var density: Density = Density(1f)

    /** The row's height: what it would take to clear the top. */
    var rowHeight by mutableIntStateOf(0)

    /** The row's start in the container, after its own padding. */
    var rowLeft by mutableFloatStateOf(0f)

    /** The sheet's sides in the container, and the container's width. */
    var sheetLeft by mutableFloatStateOf(0f)
    var sheetRight by mutableFloatStateOf(0f)
    var containerWidth by mutableFloatStateOf(0f)

    /** The row's own coordinates, which each control finds its place in. */
    var rowCoordinates: LayoutCoordinates? = null

    /** The sheet's content's padding before the controls' room: where [FloatingControlPlacement.Bottom] stands. */
    var basePadding: PaddingValues? = null

    /** The drag handle's band, for where [FloatingControlPlacement.Top] goes. */
    var pins: SheetPins? = null

    var reduceMotion = false

    /** Each control's height, by where it goes, for the room the sheet makes. */
    val tops = mutableStateMapOf<Any, Int>()

    /** The `Top` controls that stay put while the content scrolls, [FloatingControlPlacement.top] with `scrolls` false: what of the room can't collapse. */
    val fixedTops = mutableStateMapOf<Any, Int>()

    /**
     * How much of the room at the top has collapsed under the content's
     * scroll, in pixels: taken from the room before the content scrolls on,
     * and given back once it is at its top again, as a collapsing top bar's
     * height is. See [takeUp] and [giveBack].
     */
    var collapsed by mutableFloatStateOf(0f)
    val bottoms = mutableStateMapOf<Any, Int>()

    /** Each control going beside the sheet: its place across the row, and its size. */
    val sides = mutableStateMapOf<Any, Side>()

    data class Side(val x: Float, val y: Float, val width: Int, val height: Int)

    /** Where one control going beside ends up, and when on the way it lands. */
    class BeltPlan(val toX: Float, val columnY: Float, val end: Float)

    private var beltKey: Any? = null
    private var beltPlans: Map<Any, BeltPlan> = emptyMap()

    /**
     * The controls going beside, as a belt: out of the side along the row's
     * line, round the corner and down the sheet's edge, each after the one in
     * front, so the one nearest the side goes first and ends at the foot of
     * the stack, and no two ever overlap.
     *
     * They all start together, as a belt does, and each lands a little after
     * the one in front of it. Square buttons a gap apart can't round a square
     * corner at one speed without the one behind clipping the one turning in
     * front, which needs a button's height of room to go down into: so the
     * one in front goes a little faster, by the least that clears it, found
     * by trying the move a frame at a time. Worked out once for where
     * everything is, not every frame.
     *
     * Until late in 0.5.14 they went across together and then down together,
     * piling up in the column's corner on the way, and before that one after
     * another the wrong way round, crossing.
     */
    fun belt(density: Density): Map<Any, BeltPlan> {
        val g = geometry ?: return emptyMap()
        val safe = g.safeTop(density).toFloat()
        val toRight = besideToRight()
        val all = sides.toMap()
        val key = listOf(all, safe, sheetLeft, sheetRight, rowLeft, toRight, density.density)
        if (key == beltKey) return beltPlans
        val margin = with(density) { SideMargin.toPx() }
        val stack = with(density) { SideStack.toPx() }
        val hold = safe + with(density) { BesideHoldGap.toPx() }
        // In front: the one nearest the side.
        val order = all.entries
            .sortedBy { (_, side) -> if (toRight) -(side.x + side.width) else side.x }
        val n = order.size
        val toX = FloatArray(n)
        val columnY = FloatArray(n)
        val fromX = FloatArray(n)
        val fromY = FloatArray(n)
        val top = order.minOfOrNull { it.value.y } ?: 0f
        // Down the column from the top: the last on the belt first.
        var y = safe + margin
        for (i in n - 1 downTo 0) {
            val side = order[i].value
            columnY[i] = y
            y += side.height + stack
        }
        for (i in 0 until n) {
            val side = order[i].value
            toX[i] = if (toRight) sheetRight + margin else sheetLeft - margin - side.width
            fromX[i] = rowLeft + side.x
            fromY[i] = hold + (side.y - top)
        }
        fun ends(spread: Float) = FloatArray(n) { i -> 1f - (n - 1 - i) * spread }
        fun clear(end: FloatArray): Boolean {
            for (frame in 1..BeltFrames) {
                val t = frame.toFloat() / BeltFrames
                val xs = FloatArray(n)
                val ys = FloatArray(n)
                for (i in 0 until n) {
                    val (dx, dy) = alongTheBelt(toX[i] - fromX[i], columnY[i] - fromY[i], end[i], t)
                    xs[i] = fromX[i] + dx
                    ys[i] = fromY[i] + dy
                }
                for (i in 0 until n) for (j in i + 1 until n) {
                    val a = order[i].value
                    val b = order[j].value
                    val apart = xs[i] + a.width <= xs[j] + 0.5f || xs[j] + b.width <= xs[i] + 0.5f ||
                        ys[i] + a.height <= ys[j] + 0.5f || ys[j] + b.height <= ys[i] + 0.5f
                    if (!apart) return false
                }
            }
            return true
        }
        var end = ends(0f)
        if (n > 1) {
            var spread = 0f
            while (!clear(end)) {
                spread += BeltSpreadStep
                val next = ends(spread)
                if (next[0] < BeltFastest) break
                end = next
            }
        }
        beltPlans = order.indices.associate { i -> order[i].key to BeltPlan(toX[i], columnY[i], end[i]) }
        beltKey = key
        return beltPlans
    }

    fun gapPx(density: Density): Int = with(density) { gap.roundToPx() }

    /** The row's height and the gap under it: the last stretch of the sheet's way up, over which the controls go in. */
    fun span(density: Density): Int = rowHeight + gapPx(density)

    /**
     * The lowest detent the sheet rests at with the row unable to fit above
     * it, or null when it fits at every one: where the controls are all the
     * way in. Read off where the detents are without the controls' room, so
     * the room can't decide it, and a sheet that stops short of the top by
     * the row's height never moves its controls.
     */
    private fun entry(density: Density): SheetDetent? {
        val g = geometry ?: return null
        if (rowHeight <= 0) return null
        val offset = state.anchoredState.offset
        if (offset.isNaN()) return null
        // From the offset's space into the container's: a floating sheet's lift and the rest.
        val shift = g.sheetTop(density) - offset
        val limit = g.safeTop(density) + span(density) - shift
        return state.restingWithoutRoom.entries
            .filter { (_, at) -> at < limit }
            .maxByOrNull { (_, at) -> at }
            ?.key
    }

    /**
     * How far the controls going into the sheet, to its top or its foot, have
     * gone: 0 riding the row, 1 in their places. Read off where the sheet is,
     * over the last [span] of its way to [entry], so they move with it: with
     * the finger in a drag, with the sheet's own curve in a fling or a
     * settle, and not at all while it is still.
     *
     * Timed for most of 0.5.14, on a fling's account: a fling crosses the
     * row's height in a frame or two. It does, on the sheet's own curve, and
     * the controls going with it are part of that move. The timer was the
     * mistake: started when the row reached the top of the window, it went
     * on after the sheet had stopped, and every attempt to fit it to a
     * finger (holding it back, moving the sheet with it) made something else
     * jump. Derived, so the content measures again only while it changes.
     */
    val progress by derivedStateOf {
        val density = this.density
        val entry = entry(density) ?: return@derivedStateOf 0f
        val at = state.anchoredState.anchors.positionOf(entry)
        val offset = state.anchoredState.offset
        if (at.isNaN() || offset.isNaN()) return@derivedStateOf 0f
        (1f - (offset - at) / span(density)).coerceIn(0f, 1f)
    }

    /** Where the sheet's top will be at [entry], in the container: where the controls going in are heading. */
    fun entryTop(density: Density): Int? {
        val g = geometry ?: return null
        val entry = entry(density) ?: return null
        val at = state.anchoredState.anchors.positionOf(entry)
        if (at.isNaN()) return null
        return g.sheetTopAt(density, at.roundToInt())
    }

    /** The room [FloatingControlPlacement.Top] takes at its tallest detent: the tallest of them and the gap. */
    fun fullTopRoom(density: Density): Int {
        val tallest = tops.values.maxOrNull() ?: return 0
        return if (tallest <= 0) 0 else tallest + gapPx(density)
    }

    /**
     * What the sheet's detents count for the room at the top: all of it, for
     * a sheet the controls go into at any of its detents, whatever it is now. So a sheet sized to
     * its content rests where the full room fits, and its detents don't move
     * as the room grows on the way there: moved detents rebuilt every frame
     * restart the sheet's own animation, which is what stood it still.
     */
    fun reservedTopRoom(density: Density): Int = if (entry(density) != null) fullTopRoom(density) else 0

    /** The row's top in the container, riding the sheet's top edge. */
    fun rowTop(density: Density): Int {
        val g = geometry ?: return 0
        return g.sheetTop(density) - gapPx(density) - rowHeight
    }

    /**
     * What [FloatingControlPlacement.Top] takes off the top of the sheet's
     * content, now: grown as the sheet comes up, so that **the content's top
     * stands still while it grows**, and never moves against the sheet.
     *
     * Over the last stretch of the sheet's way up, the content's top is held
     * under the status bar while the sheet's top goes on under it (see
     * `sheetTopShift`). Until 0.5.19 the room grew over that same stretch, in
     * step with [progress], so with nothing else moving the content it went
     * down as the sheet came up and up as it went down: a fling to the top
     * pushed a page's header down by the room's height while the sheet rose,
     * and a drag down from the top lifted it, 1.45px of room to the pixel on
     * a phone. Reported from Anyways on 0.5.18.
     *
     * Now it grows by exactly as much as the content's top would rise without
     * it, from where that top will be at [entryTop] and the full room below
     * it, so the content comes up with the sheet until it reaches its place
     * under the room and stays there while the sheet goes on. The controls
     * still slide in over the last [span], into a room already made.
     */
    fun topRoom(density: Density): Int {
        val full = fullTopRoom(density)
        if (full <= 0) return 0
        val g = geometry ?: return 0
        val entry = entryTop(density) ?: return 0
        val inset = g.safeTop(density)
        // Where the content's top is, and will be at the entry, without the room.
        val held = max(entry, inset)
        val now = max(g.sheetTop(density), inset)
        return (held + full - now).coerceIn(0, full)
    }

    /** How much of the room the content's scroll can collapse: all of it, less what the controls that stay put need. */
    fun collapsible(density: Density): Int {
        val full = fullTopRoom(density)
        if (full <= 0) return 0
        val fixed = fixedTops.values.maxOrNull()?.takeIf { it > 0 }?.let { it + gapPx(density) } ?: 0
        return (full - fixed).coerceAtLeast(0)
    }

    /**
     * How far the controls that scroll have gone up with the content, and the
     * room with them. Exact at the sheet's top, where the content scrolls, and
     * in proportion on the way there, so a sheet moved down with its content
     * scrolled brings them back to the row as it goes, without a jump.
     */
    fun scrolledAway(density: Density): Float = collapsed.coerceAtMost(collapsible(density).toFloat()) * progress

    /** What [FloatingControlPlacement.Top] takes off the top of the sheet's content, now, less what has collapsed under the content's scroll. */
    fun shownTopRoom(density: Density): Int = (topRoom(density) - scrolledAway(density)).roundToInt().coerceAtLeast(0)

    /**
     * How many layouts in the sheet take the room themselves, with
     * [floatingControlsRoom]. While any does, the sheet takes none above its
     * content: see [sheetTopRoom].
     */
    var pages by mutableIntStateOf(0)

    /**
     * The room above [anchor], a layout in the sheet's content: the sheet's
     * own, above all of it, and that of a page that takes the room itself
     * with [floatingControlsRoom], if [anchor] is in one. What a peek measured
     * from [anchor] leaves out, so the peek stays a fact about the content.
     *
     * The peek used to leave out the whole room, as if it were always above
     * the content. Since 0.5.17 it needn't be: in Anyways' detail sheet the
     * peek's anchor stands beside the page's list, which takes the room, and
     * has none above it. Leaving the room out of it anyway made the peek
     * shrink by every pixel the room grew, so the anchors were rebuilt on
     * every frame of the room's stretch, and a drag on the content, which
     * nothing holds against a rebuild, was put back to the top each frame:
     * the sheet twitched by each move of the finger and never followed it.
     * Measured on a phone for 0.5.19.
     */
    fun roomAbove(anchor: LayoutCoordinates): Int {
        var above = sheetTopRoom(density)
        if (pages <= 0) return above
        val taking = followers.mapNotNull { (it as? PageRoomNode)?.placed() }
        var at: LayoutCoordinates? = anchor
        while (at != null) {
            val page = taking.firstOrNull { it.first === at }
            if (page != null) return above + page.second
            at = at.parentCoordinates
        }
        return above
    }

    /**
     * The room the sheet itself takes above its content, or in its padding
     * under a floating handle: [shownTopRoom], unless the pages take it with
     * [floatingControlsRoom].
     */
    fun sheetTopRoom(density: Density): Int = if (pages > 0) 0 else shownTopRoom(density)

    /**
     * Collapses the room by as much of an upward scroll ([dy] negative) as it
     * has, before the content scrolls: only with the sheet at its top, where
     * the controls are all the way in. Returns what it took.
     */
    fun takeUp(dy: Float): Float {
        if (dy >= 0f || progress < 1f) return 0f
        val left = collapsible(density) - collapsed
        if (left <= 0f) return 0f
        val take = min(-dy, left)
        collapsed += take
        return -take
    }

    /** Gives the room back from a downward scroll ([dy] positive) the content had no use for, at its top. Returns what it took. */
    fun giveBack(dy: Float): Float {
        if (dy <= 0f || collapsed <= 0f) return 0f
        val take = min(dy, collapsed)
        collapsed -= take
        return take
    }

    /** The layouts that take [topRoom] in their measure, each with the room it last took. See [followsRoom]. */
    val followers = mutableSetOf<RoomFollower>()

    /**
     * Has each layout that takes [topRoom] measure again if the room has moved
     * since it last did. Called by the `Top` control as it is placed, which
     * happens on every frame the room changes, because the control moves with
     * it.
     *
     * Their own reads of the room should be enough, and they are, in every
     * test and in the gallery. But in Anyways' trip sheet on a Pixel, about
     * one open in two, the spacer under the handle was measured only while
     * the sheet opened and never again. The room grew to its full 71px, the
     * status went into the top of the sheet, and the content stayed where it
     * was, under it. The sheet's measure lost the room as well, and a drag
     * down from the top was thrown back to it on every other frame. Which
     * read went unnoticed, and why only there, wasn't found. Reported for
     * 0.5.15.
     */
    fun keepFollowersCurrent(density: Density) {
        if (followers.isEmpty()) return
        val now = topRoom(density)
        val shown = shownTopRoom(density)
        for (follower in followers) {
            if (follower.measuredAt != now || follower.shownAt != shown) follower.remeasure()
        }
    }

    /** What [FloatingControlPlacement.Bottom] takes off the bottom of the sheet's content, now. */
    fun bottomRoom(density: Density): Int {
        val tallest = bottoms.values.maxOrNull() ?: return 0
        if (tallest <= 0) return 0
        return ((tallest + gapPx(density)) * progress).roundToInt()
    }

    /** Whether the widest of the controls going beside fits there, and on which side. */
    fun besideFits(density: Density, width: Int): Boolean {
        if (containerWidth <= 0f) return false
        val margin = with(density) { SideMargin.toPx() }
        val widest = max(width, sides.values.maxOfOrNull { it.width } ?: 0)
        return roomBeside() >= widest + margin * 2
    }

    private fun roomBeside(): Float = max(containerWidth - sheetRight, sheetLeft)

    /** The side with more room: the page's side of an aligned sheet. */
    fun besideToRight(): Boolean = containerWidth - sheetRight >= sheetLeft

    /** The container's height: the window's foot, for an edge sheet. */
    fun containerHeight(): Int = state.containerHeight.roundToInt()

    fun forget(key: Any) {
        tops.remove(key)
        fixedTops.remove(key)
        bottoms.remove(key)
        sides.remove(key)
    }
}

/** Between the sheet's side and a control standing beside it, and between it and the window's top. */
internal val SideMargin = 16.dp

/** Above a `beside` control held as the row leaves the top, before it goes to the side. */
internal val BesideHoldGap = 4.dp

/** Between two controls stacked beside the sheet. */
internal val SideStack = 8.dp

/** How finely [FloatingControlsRoom.belt] tries the move for a clash, and how much faster it lets the one in front go each time. */
private const val BeltFrames = 64
private const val BeltSpreadStep = 0.02f

/** The soonest the one in front may land: it doesn't dart off faster than this, whatever the one behind does. */
private const val BeltFastest = 0.4f

/**
 * Where a control is along its belt at [t]: [across] along the row's line and
 * then [down] the column, at one speed round the corner, landing at [end].
 */
internal fun alongTheBelt(across: Float, down: Float, end: Float, t: Float): Pair<Float, Float> {
    val h = abs(across)
    val length = h + abs(down)
    if (length <= 0f) return 0f to 0f
    val u = length * FastOutSlowInEasing.transform((t / end).coerceIn(0f, 1f))
    return if (u <= h) sign(across) * u to 0f else across to sign(down) * (u - h)
}


private data class FullHeightElement(
    val placement: FloatingControlPlacement,
    val room: FloatingControlsRoom,
) : ModifierNodeElement<FullHeightNode>() {
    override fun create() = FullHeightNode(placement, room)
    override fun update(node: FullHeightNode) {
        if (node.placement != placement || node.room !== room) {
            node.room.forget(node)
            node.placement = placement
            node.room = room
            node.invalidateMeasurement()
        }
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "atFullHeight"
        properties["placement"] = placement
    }
}

/**
 * One control's move: measured where the row put it, then placed where its
 * placement says, from the sheet's state in the placement pass — so a drag
 * moves it without measuring anything. A [FloatingControlPlacement.Bottom]
 * control is drawn a second time, as it leaves the top, while it comes up from
 * the foot: the copy has no semantics and takes no input.
 */
private class FullHeightNode(
    var placement: FloatingControlPlacement,
    var room: FloatingControlsRoom,
) : Modifier.Node(), LayoutModifierNode, LayoutAwareModifierNode, DrawModifierNode, SemanticsModifierNode {

    /**
     * How much of a `Top` control has gone up with the content as it scrolls,
     * clipped off where the content's top cuts the content. All of it, and a
     * screen reader no longer finds it, as it wouldn't find a row scrolled
     * out of a list, until the content brings it back.
     */
    private var gone = false
    private val cut = TopCut()

    override val shouldClearDescendantSemantics: Boolean get() = gone

    override fun SemanticsPropertyReceiver.applySemantics() = Unit

    /** Where the row placed this, in the row: state, so learning it places it again. */
    private var inRow by mutableStateOf(Offset.Unspecified)
    private var width = 0
    private var height = 0

    /**
     * Where the copy is drawn, from where the control is: worked out in
     * placement, read in draw. State, so a placement that changes them draws
     * again: an `invalidateDraw()` called from the placement drew nothing,
     * and until 0.5.14's fade showed it, neither the copy nor the fade had
     * ever been seen. The control was drawn once, where it started, and moved.
     */
    private var ghostX by mutableFloatStateOf(0f)
    private var ghostY by mutableFloatStateOf(0f)
    private var ghostShown by mutableStateOf(false)

    /**
     * How much of the control and of its copy shows while both are drawn: the
     * one leaving the top fades as it goes and the one coming up from the foot
     * fades in, so the belt reads as one control handed round rather than two.
     */
    private var ownAlpha by mutableFloatStateOf(1f)
    private var ghostAlpha by mutableFloatStateOf(1f)
    private val fadePaint = Paint()

    override fun onDetach() {
        room.forget(this)
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        val row = room.rowCoordinates ?: return
        if (!row.isAttached || !coordinates.isAttached) return
        val at = row.localPositionOf(coordinates, Offset.Zero)
        if (at != inRow) inRow = at
    }

    /** What this does now: [FloatingControlPlacement.beside] with no room is its otherwise. */
    private fun MeasureScope.resolved(width: Int): FloatingControlPlacement.Kind {
        val p = placement
        if (p.kind != FloatingControlPlacement.Kind.Beside) return p.kind
        return if (room.besideFits(this, width)) {
            FloatingControlPlacement.Kind.Beside
        } else {
            p.otherwise?.kind ?: FloatingControlPlacement.Kind.Bottom
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        width = placeable.width
        height = placeable.height
        val kind = resolved(placeable.width)
        val key: Any = this@FullHeightNode
        // Written only when they change, so a settled row writes nothing.
        fun MutableMap<Any, Int>.report(on: Boolean) {
            if (on) {
                if (this[key] != placeable.height) this[key] = placeable.height
            } else if (key in this) {
                remove(key)
            }
        }
        room.tops.report(kind == FloatingControlPlacement.Kind.Top)
        room.fixedTops.report(kind == FloatingControlPlacement.Kind.Top && !placement.scrolls)
        room.bottoms.report(kind == FloatingControlPlacement.Kind.Bottom)
        if (kind == FloatingControlPlacement.Kind.Beside) {
            val x = inRow.takeIf { it.isSpecified() }?.x ?: 0f
            val rowY = inRow.takeIf { it.isSpecified() }?.y ?: 0f
            val side = FloatingControlsRoom.Side(x, rowY, placeable.width, placeable.height)
            if (room.sides[key] != side) room.sides[key] = side
        } else if (key in room.sides) {
            room.sides.remove(key)
        }
        return layout(placeable.width, placeable.height) {
            var dx = 0f
            var dy = 0f
            var alpha = 1f
            var scrolled = 0f
            ghostShown = false
            ownAlpha = 1f
            ghostAlpha = 1f
            val at = inRow
            if (at.isSpecified() && kind != FloatingControlPlacement.Kind.RidesOff) {
                val q = room.progress
                if (kind == FloatingControlPlacement.Kind.Top) room.keepFollowersCurrent(this@measure)
                val fade = room.reduceMotion
                val rowTop = room.rowTop(this@measure)
                // Where it is now, riding, in the container.
                val y = rowTop + at.y
                when (kind) {
                    FloatingControlPlacement.Kind.Top -> {
                        // Held at the top of the safe area as the row leaves,
                        // then down into the top of the sheet, under its
                        // handle and the status bar.
                        val g = room.geometry
                        if (g != null) {
                            // Where it goes is where it will be once the sheet
                            // has reached the first stop it goes in at, not
                            // under the sheet's top as it is: following that,
                            // it went below its place while the sheet was on
                            // its way up, and came back up with it. Past that
                            // stop, where the sheet goes on up, with the sheet.
                            val now = g.sheetTop(this@measure)
                            val top = room.entryTop(this@measure)?.let { min(it, now) } ?: now
                            val safe = g.safeTop(this@measure)
                            val inside = top + this@measure.sheetTopShift(safe, top) + (room.pins?.handleHeight ?: 0)
                            val stopped = max(y, safe.toFloat())
                            val to = when {
                                q <= 0f -> stopped
                                // Under reduced motion it fades out where it
                                // was and in where it goes, and doesn't travel.
                                fade -> if (q < 0.5f) stopped else inside.toFloat()
                                else -> stopped + (inside - stopped) * q
                            }
                            if (fade && q > 0f) alpha = if (q < 0.5f) 1f - q * 2f else q * 2f - 1f
                            // Up with the content as it scrolls, by what the
                            // room has given up to it.
                            scrolled = if (placement.scrolls) room.scrolledAway(this@measure) else 0f
                            dy = to - y - scrolled
                        }
                    }
                    FloatingControlPlacement.Kind.Bottom -> {
                        val g = room.geometry
                        if (g != null && q > 0f) {
                            val window = room.containerHeight()
                            val padding = room.basePadding?.calculateBottomPadding()?.roundToPx() ?: 0
                            val foot = window - g.lift(this@measure) - padding - room.gapPx(this@measure) - height
                            if (fade) {
                                // Out where it rides, in at the foot.
                                if (q >= 0.5f) dy = foot - y
                                alpha = if (q < 0.5f) 1f - q * 2f else q * 2f - 1f
                            } else {
                                // A belt round the sheet: up out of the top as
                                // much as it comes up from the foot, on the
                                // same curve, so one reads as the other.
                                val gone = min(y, -height.toFloat())
                                val leaving = y + (gone - y) * q
                                val coming = window + (foot - window) * q
                                // The control itself is whichever of the two is
                                // further along; the other is the copy.
                                if (q >= 0.5f) {
                                    dy = coming - y
                                    ghostY = leaving - coming
                                    ownAlpha = q
                                    ghostAlpha = 1f - q
                                } else {
                                    dy = leaving - y
                                    ghostY = coming - leaving
                                    ownAlpha = 1f - q
                                    ghostAlpha = q
                                }
                                ghostX = 0f
                                ghostShown = q < 1f
                            }
                        }
                    }
                    FloatingControlPlacement.Kind.Beside -> {
                        val moved = beside(this@measure, at, y)
                        if (moved != null) {
                            dx = moved[0]
                            dy = moved[1]
                            alpha = moved[2]
                        }
                    }
                    FloatingControlPlacement.Kind.RidesOff -> Unit
                }
            }
            val cutOff = scrolled.coerceIn(0f, height.toFloat())
            val nowGone = height > 0 && cutOff >= height
            if (nowGone != gone) {
                gone = nowGone
                invalidateSemantics()
            }
            placeable.placeWithLayer(dx.roundToInt(), dy.roundToInt()) {
                this.alpha = if (nowGone) 0f else alpha
                if (cutOff > 0f) {
                    cut.top = cutOff
                    shape = cut
                    clip = true
                } else {
                    clip = false
                }
            }
        }
    }

    /**
     * Out of the side, then down to its place in the stack, on the belt
     * [FloatingControlsRoom.belt] works out: x, y and alpha from where it rides.
     */
    private fun beside(density: Density, at: Offset, y: Float): FloatArray? {
        val g = room.geometry ?: return null
        // Held at the top of the safe area as the row leaves it, as `Top` is,
        // and the move starts from there. Riding the sheet's edge until the
        // move began, a sheet moved quickly to the top took the control
        // off the screen with it, and it came back in from above.
        val safe = g.safeTop(density).toFloat()
        // A few dp short of it, so it never touches the window's edge as it
        // turns: held at the edge itself, it read as stopped by it.
        val from = max(y, safe + with(density) { BesideHoldGap.toPx() })
        val held = from - y
        // With the sheet, as `Top` and `Bottom` are, over the same stretch.
        // Timed until late in 0.5.14, for going further than the drag that
        // sets it off: beside a `Top` control, which went with the sheet and
        // had landed before this one had got going.
        val progress = room.progress
        if (progress <= 0f) return if (held > 0f) floatArrayOf(0f, held, 1f) else null
        val plan = room.belt(density)[this@FullHeightNode] ?: return null
        val local = progress.coerceIn(0f, 1f)
        val fromX = room.rowLeft + at.x
        if (room.reduceMotion) {
            // A fade out of the row and into the stack, in place of the move.
            return if (local < 0.5f) {
                floatArrayOf(0f, held, 1f - local * 2f)
            } else {
                floatArrayOf(plan.toX - fromX, plan.columnY - y, local * 2f - 1f)
            }
        }
        val across = plan.toX - fromX
        val down = plan.columnY - from
        val (dx, dy) = alongTheBelt(across, down, plan.end, local)
        return floatArrayOf(dx, held + dy, 1f)
    }

    override fun ContentDrawScope.draw() {
        if (!ghostShown) {
            drawContent()
            return
        }
        faded(ownAlpha) { drawContent() }
        translate(ghostX, ghostY) { this@draw.faded(ghostAlpha) { this@draw.drawContent() } }
    }

    /** [block] at [alpha], in a layer of its own that reaches past the control to take its shadow. */
    private inline fun ContentDrawScope.faded(alpha: Float, block: () -> Unit) {
        if (alpha >= 1f) return block()
        if (alpha <= 0f) return
        val reach = size.height
        fadePaint.alpha = alpha
        drawContext.canvas.saveLayer(Rect(-reach, -reach, size.width + reach, size.height * 2f), fadePaint)
        block()
        drawContext.canvas.restore()
    }
}

private fun Offset.isSpecified(): Boolean = this != Offset.Unspecified

/** A rectangle with its top [top] pixels cut off, reaching well past the other three sides for a shadow. */
private class TopCut : Shape {
    var top = 0f

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rectangle(Rect(-size.width, top, size.width * 2f, size.height * 2f))
}

/**
 * A layout that takes [room]'s [FloatingControlsRoom.topRoom] in its measure:
 * measured again whenever the room moves, whatever its own reads of the room
 * say. See [FloatingControlsRoom.keepFollowersCurrent].
 */
internal fun Modifier.followsRoom(room: FloatingControlsRoom): Modifier = this then FollowsRoomElement(room)

private data class FollowsRoomElement(val room: FloatingControlsRoom) : ModifierNodeElement<FollowsRoomNode>() {
    override fun create() = FollowsRoomNode(room)

    override fun update(node: FollowsRoomNode) {
        if (node.room === room) return
        node.room.followers.remove(node)
        node.room = room
        if (node.isAttached) room.followers.add(node)
        node.invalidateMeasurement()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "followsRoom"
    }
}

/** A layout that takes the room in its measure: see [FloatingControlsRoom.keepFollowersCurrent]. */
internal interface RoomFollower {
    /** The room this layout was last measured with, or -1 before its first measure. */
    val measuredAt: Int

    /** And the part of it not collapsed under the content's scroll. */
    val shownAt: Int

    fun remeasure()
}

internal class FollowsRoomNode(var room: FloatingControlsRoom) : Modifier.Node(), LayoutModifierNode, RoomFollower {
    override var measuredAt = -1
        private set

    override var shownAt = -1
        private set

    override fun remeasure() = invalidateMeasurement()

    override fun onAttach() {
        room.followers.add(this)
    }

    override fun onDetach() {
        room.followers.remove(this)
        measuredAt = -1
        shownAt = -1
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        // Every modifier on the layout measures again with it, so what this
        // reads here is what the layout's own measure is about to take.
        measuredAt = room.topRoom(this)
        shownAt = room.shownTopRoom(this)
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

/** [padding], with the controls' room at its foot and, under a floating handle, at its top. Read where it is used. */
@Stable
internal class ControlsPadding(
    private val padding: PaddingValues,
    private val room: FloatingControlsRoom,
    private val density: Density,
    private val top: Boolean,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = padding.calculateLeftPadding(layoutDirection)
    override fun calculateTopPadding(): Dp = padding.calculateTopPadding() +
        if (top) with(density) { room.sheetTopRoom(this).toDp() } else 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = padding.calculateRightPadding(layoutDirection)
    override fun calculateBottomPadding(): Dp = padding.calculateBottomPadding() + with(density) { room.bottomRoom(this).toDp() }
}

/** [insets], with the controls' room on top: what a header under a floating handle keeps clear of. */
@Stable
internal class ControlsTopInsets(
    private val insets: WindowInsets,
    private val room: FloatingControlsRoom,
) : WindowInsets {
    override fun getTop(density: Density): Int = insets.getTop(density) + room.sheetTopRoom(density)
    override fun getBottom(density: Density): Int = insets.getBottom(density)
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = insets.getLeft(density, layoutDirection)
    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = insets.getRight(density, layoutDirection)
}

/** The room of the sheet the content is in, for [floatingControlsRoom]; null outside one with floating controls. */
internal val LocalFloatingControlsRoom = staticCompositionLocalOf<FloatingControlsRoom?> { null }

/**
 * Takes the room a [FloatingControlPlacement.Top] control makes at the top of
 * a [BottomSheet] for this layout alone, as top padding, so that it moves
 * with the layout rather than with the whole of the sheet's content.
 *
 * Without it the room is one space above all the content, so every page in a
 * navigation in the sheet moves down as a control comes in, the page leaving
 * as well as the one arriving: in a push, a pop or a predictive back between
 * a page with a status at the top and a page without one, the page without
 * dropped by the status's height and rose again. Give it to the outermost
 * layout of each page that puts a control at the top, and the room comes and
 * goes with that page. Asked for by Anyways for 0.5.17.
 *
 * **While any layout in the sheet takes the room, the sheet takes none
 * itself**, above its content or, under a floating handle, in the padding it
 * hands the content. A page without it then has nothing taken off its top.
 * The room is the one the sheet would have taken: it grows as the controls
 * come in and collapses under the content's scroll. The floating controls
 * stay where they were, in the sheet's top; which page's controls show is
 * still the caller's to say.
 *
 * Outside a sheet with `floatingControls`, it does nothing.
 *
 * ```kotlin
 * BottomSheet(
 *     state = sheet,
 *     floatingControls = { StatusPill(Modifier.atFullHeight(FloatingControlPlacement.Top)) },
 * ) { padding ->
 *     NavDisplay(backStack, entryProvider = entryProvider {
 *         entry<Trip> { TripPage(Modifier.floatingControlsRoom(), padding) }
 *         entry<Route> { RoutePage(padding) }
 *     })
 * }
 * ```
 */
fun Modifier.floatingControlsRoom(): Modifier = this then FloatingControlsRoomElement

private data object FloatingControlsRoomElement : ModifierNodeElement<PageRoomNode>() {
    override fun create() = PageRoomNode()

    override fun update(node: PageRoomNode) {}

    override fun InspectorInfo.inspectableProperties() {
        name = "floatingControlsRoom"
    }
}

/** The room as one page's top padding: see [floatingControlsRoom]. */
internal class PageRoomNode : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode, RoomFollower {
    private var room: FloatingControlsRoom? = null

    override var measuredAt = -1
        private set

    override var shownAt = -1
        private set

    override fun remeasure() = invalidateMeasurement()

    /** Where this page is laid out, and the room it took there; null before it is. */
    fun placed(): Pair<LayoutCoordinates, Int>? =
        if (isAttached && shownAt >= 0) requireLayoutCoordinates() to shownAt else null

    override fun onAttach() {
        val room = currentValueOf(LocalFloatingControlsRoom) ?: return
        this.room = room
        room.followers.add(this)
        room.pages++
    }

    override fun onDetach() {
        room?.let {
            it.followers.remove(this)
            it.pages--
        }
        room = null
        measuredAt = -1
        shownAt = -1
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val room = room
        if (room == null) {
            val placeable = measurable.measure(constraints)
            return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        measuredAt = room.topRoom(this)
        val top = room.shownTopRoom(this)
        shownAt = top
        val placeable = measurable.measure(constraints.offset(vertical = -top))
        val height = constraints.constrainHeight(placeable.height + top)
        return layout(placeable.width, height) { placeable.place(0, top) }
    }
}
