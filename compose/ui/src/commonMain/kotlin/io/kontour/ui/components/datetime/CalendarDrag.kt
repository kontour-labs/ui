package io.kontour.ui.components.datetime

import io.kontour.ui.locale.NameWidth
import io.kontour.ui.locale.LocaleFormats
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag as followPointer
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.selection.SliderDefaults
import io.kontour.ui.interaction.DetentTicker
import io.kontour.ui.theme.Motion
import io.kontour.ui.theme.kontourMotion
import kotlin.math.floor
import kotlin.math.hypot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * One month's grid, as a drag reads it: which cells hold days, where the grid is
 * in the node the pointer arrives at, and which way its columns run.
 *
 * Arithmetic, not measurement, like the hit test it replaces — the columns are
 * seven equal weights and every row is one cell tall — so it can be made for the
 * month on show at the moment of a pointer event without anything having laid
 * that month out yet. Which is the point when the month has just changed under a
 * finger that is still down.
 */
internal class GridGeometry(
    /** The first of the month. */
    val month: LocalDate,
    val leadingBlanks: Int,
    val daysInMonth: Int,
    val rows: Int,
    /** The grid's top-left in the pointer node's own coordinates. */
    val origin: Offset,
    /** One column's width, in pixels. */
    val cell: Float,
    /**
     * One row's height, in pixels, **as laid out** — not assumed to be a column's.
     *
     * A day reserves the platform's minimum touch target, so where a column is
     * narrower than 48dp the rows are taller than the columns are wide. Read as
     * square, the hit test drifted down the month a few pixels a row, until a
     * finger on the bottom of the last day read as below the grid — past the
     * month's last day — and paged. Reported as the last day starting the timer
     * where the first needed pushing past.
     */
    val rowHeight: Float,
    val rtl: Boolean,
) {
    /** The cell index of the 1st, and of the last day. */
    val first: Int get() = leadingBlanks
    val last: Int get() = leadingBlanks + daysInMonth - 1

    fun dateAt(index: Int): LocalDate? {
        val day = index - leadingBlanks + 1
        return if (day in 1..daysInMonth) LocalDate(month.year, month.month, day) else null
    }

    fun indexOf(date: LocalDate): Int? =
        if (date.year == month.year && date.month == month.month) leadingBlanks + date.day - 1 else null

    /**
     * Where [position] is, in cells: a column counted in **reading order** — from
     * the right, right to left — and a row. The one place a physical position is
     * turned into a logical one; everything downstream is in these units.
     */
    fun cellsAt(position: Offset): Offset {
        val x = (position.x - origin.x) / cell
        return Offset(if (rtl) Columns - x else x, (position.y - origin.y) / rowHeight)
    }

    /** Whether [cells] is over a day, rather than a blank or off the grid. */
    fun isDay(cells: Offset): Boolean =
        cells.x >= 0f && cells.x < Columns && cells.y >= 0f && cells.y < rows &&
            (floor(cells.y).toInt() * 7 + floor(cells.x).toInt()) in first..last

    /**
     * The day nearest [cells] in reading order: the one under it, or — over a
     * blank or off the grid — the 1st before the month's first day and the last
     * day after its last. A finger that leaves the days does not leave the drag.
     */
    fun nearestIndex(cells: Offset): Int {
        val row = floor(cells.y).toInt().coerceIn(0, rows - 1)
        val column = floor(cells.x).toInt().coerceIn(0, Columns - 1)
        return (row * Columns + column).coerceIn(first, last)
    }

    /** The middle of cell [index], in cells. */
    fun centreOf(index: Int): Offset = Offset(index % Columns + 0.5f, index / Columns + 0.5f)

    internal companion object {
        fun of(
            month: LocalDate,
            formats: LocaleFormats,
            origin: Offset,
            cell: Float,
            rowHeight: Float,
            rtl: Boolean,
        ): GridGeometry {
            val first = LocalDate(month.year, month.month, 1)
            val days = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
            val blanks = formats.conventions.columnOf(first.dayOfWeek)
            // Not laid out yet: square is the best guess, and nothing is under a
            // finger before the first layout anyway.
            val row = if (rowHeight > 0f) rowHeight else cell
            return GridGeometry(first, blanks, days, (blanks + days + 6) / 7, origin, cell, row, rtl)
        }
    }
}

/**
 * A range being dragged out, from the finger going down to the picture settling
 * after it lifts.
 *
 * **Its own object, and not the pointer input's**, because a drag has to outlive
 * the month: a caller may page the month under a finger that is still down, and
 * the drag carries on in the new one. A date picker's weeks scroll instead, and
 * have a drag of their own: see `WeekDrag`.
 *
 * The anchor is a **date**, not a cell, for the same reason: it may be in a
 * month that is no longer on screen.
 */
@Stable
internal class CalendarDragState internal constructor(
    private val scope: CoroutineScope,
    private val dayTicker: DetentTicker,
) {
    // Wiring, refreshed from composition.
    internal var motion: Motion = kontourMotion(reduceMotion = false)
    internal var onSelect: ((LocalDate, LocalDate) -> Unit)? = null
    internal var isSelectable: (LocalDate) -> Boolean = { true }

    /** The grid the pointer is over now, from whoever holds the pointer input. */
    internal var geometry: () -> GridGeometry? = { null }

    /** The pointer node's width, and how tall its rows are. Measured. */
    internal var width: Float = 0f
    internal var rowHeight: Float = 0f

    /** Where the finger went down. */
    var anchor: LocalDate? by mutableStateOf(null)
        private set

    /** The moving end: the day under the finger, or the nearest one it may have. */
    var head: LocalDate? by mutableStateOf(null)
        private set

    /** Whether a drag's picture is up — from the anchor landing until the release has settled. */
    var live: Boolean by mutableStateOf(false)
        private set

    /** The first of the month the picture is in. */
    var month: LocalDate? by mutableStateOf(null)
        private set

    /**
     * How far the band reaches into [row], in reading-order columns: 7 for a row
     * it covers to the end, 0 for one it has not reached. Forward, the band runs
     * from the anchor to it; backward, from it to the anchor. See `drawLiveBand`.
     *
     * **Across, it is the finger; down, it is the handle.** It followed the finger
     * both ways at first, so the band leaned into the next week as the finger
     * drifted below a day's middle — reported as small, unintentional movements
     * having big consequences. A finger does not drag in a straight line, and the
     * rest of a week flooding with colour because the thumb sagged a few pixels is
     * the grid overreacting. So in the handle's own row the band runs to the
     * finger, which keeps the day being left filled up to the handle, and it only
     * moves to another row when the handle snaps there.
     *
     * **And then it flows**, row by row from where each row's band was to where it
     * is going, together: a handle dropping a week fills the rest of its week and
     * the start of the next at once, and one wrapping from the end of a week to the
     * start of the next extends both ends at once, rather than the week above
     * snapping back to the finger's column and filling again.
     */
    fun boundary(row: Int): Float {
        val target = when {
            row < bandRow -> Columns.toFloat()
            row == bandRow -> bandX
            else -> 0f
        }
        val from = flowFrom ?: return target
        if (flow >= 1f || row !in from.indices) return target
        return from[row] + (target - from[row]) * flow
    }

    /** The row the band is flowing to, or has reached: the handle's. */
    var bandRow: Int by mutableIntStateOf(0)
        private set

    /** Across the handle's row, how far the band reaches: the finger's column. */
    var bandX: Float by mutableFloatStateOf(0f)
        private set

    /** Each row's reach when the band last set off for another row, and how far it has got. */
    private var flowFrom: FloatArray? by mutableStateOf(null)
    private var flow: Float by mutableFloatStateOf(1f)
    private var flowing: Job? = null

    /**
     * Where the moving end's cap is drawn, in cells from its own, physical. See
     * `DayCell`, and `DetentPull` on the range slider, which this follows: the
     * spring's target is the pull toward the finger, and a crossing re-bases the
     * spring rather than restarting it.
     */
    val cap = Animatable(Offset.Zero, Offset.VectorConverter)

    /** The date [cap] is drawn for. The anchor is a cap too, and stays put. */
    var leaning: LocalDate? by mutableStateOf(null)
        private set

    private var down = false
    private var position = Offset.Zero
    private var headCell: Int? = null
    private var releasing: Job? = null

    /**
     * Whether a press at [at] is on a day a range can start from — and so is this
     * drag's, rather than a swipe to the next month's, which a range picker takes
     * from everywhere else: the blanks, the weekday initials, the margins.
     */
    fun startsOnDay(at: Offset): Boolean {
        val grid = geometry() ?: return false
        val cells = grid.cellsAt(at)
        return grid.isDay(cells) && grid.dateAt(grid.nearestIndex(cells))?.let(isSelectable) == true
    }

    fun start(at: Offset) {
        val grid = geometry() ?: return
        val cells = grid.cellsAt(at)
        if (!grid.isDay(cells)) return
        val index = grid.nearestIndex(cells)
        val date = grid.dateAt(index)?.takeIf(isSelectable) ?: return
        releasing?.cancel()
        down = true
        position = at
        anchor = date
        head = date
        headCell = index
        month = grid.month
        live = true
        dayTicker.at(date.toEpochDays().toInt())
        onSelect?.invoke(date, date)
        flowing?.cancel()
        flowFrom = null
        flow = 1f
        bandRow = index / Columns
        bandX = cells.x.coerceIn(0f, Columns.toFloat())
        // Nothing to travel: a cap appearing under a finger has not come from anywhere.
        lean(grid, date, index, cells, from = Offset.Zero)
    }

    fun move(at: Offset) {
        if (!down) return
        position = at
        track()
    }

    /**
     * Reads the finger again, against whatever month is on show now.
     *
     * Every move comes through here, and so does a month changing while the finger
     * is still, from a header arrow pressed with another finger. Either way the drag carries on in the new month from where the finger is.
     */
    fun track() {
        if (!down) return
        val grid = geometry() ?: return
        val from = anchor ?: return
        val cells = grid.cellsAt(position)
        val paged = month != grid.month
        month = grid.month

        val index = grid.nearestIndex(cells)
        val under = grid.dateAt(index) ?: return
        val selectable = isSelectable(under)
        // Over a day it may not have, the range goes as far toward the finger as
        // it can: to the last day it may have on the way from the anchor.
        //
        // It stayed where it was instead, which in a month paged into was the
        // last one's last day — reported as *"if i move across from last month
        // … then it has the whole next month selected, and it only deselects if
        // i move to a date that is selectable"*, in a filter that stops at today.
        val reach = if (selectable) under else reachToward(under, from)
        var crossing: Offset? = null
        if (reach != head || paged) {
            val previous = headCell
            val reachIndex = grid.indexOf(reach)
            // A unit vector from the new cell to the old one, in cells, physical:
            // the cap enters from beside itself rather than flying across the
            // month when the range wraps to another week. See `cap`.
            crossing = if (paged || previous == null || reachIndex == null) {
                Offset.Zero
            } else {
                val across = (previous % Columns - reachIndex % Columns).toFloat() * (if (grid.rtl) -1f else 1f)
                val rowsUp = (previous / Columns - reachIndex / Columns).toFloat()
                val length = hypot(across, rowsUp)
                if (length <= 0f) Offset.Zero else Offset(across / length, rowsUp / length)
            }
            head = reach
            headCell = reachIndex
            dayTicker.at(reach.toEpochDays().toInt())
            onSelect?.invoke(from, reach)
        }

        // Over a day it may not have, the finger has gone somewhere the range
        // cannot follow: the band stays at the end it has.
        val headIndex = head?.let(grid::indexOf)
        val acrossAt = if (selectable || !grid.isDay(cells) || headIndex == null) {
            cells.x.coerceIn(0f, Columns.toFloat())
        } else {
            headIndex % Columns + 0.5f
        }
        // An end in another month is a row before this one's first, or after its
        // last: the band covers none of this month. It was left at the row it
        // had in the last month, which painted this one down to there.
        val headRow = when {
            headIndex != null -> headIndex / Columns
            reach < grid.month -> -1
            else -> grid.rows
        }
        if (paged) {
            flowing?.cancel()
            flowFrom = null
            flow = 1f
            bandRow = headRow
        } else if (headRow != bandRow) {
            // From wherever each row's band is now — mid-flow, if it was — so a
            // snap during a snap carries on rather than starting over.
            flowFrom = FloatArray(grid.rows) { boundary(it) }
            flow = 0f
            bandRow = headRow
            flowing?.cancel()
            flowing = scope.launch {
                animate(0f, 1f, animationSpec = motion.springOrTween(motion.springSnappy)) { value, _ -> flow = value }
            }
        }
        bandX = acrossAt
        val leaningOn = head?.takeIf { headIndex != null }
        if (leaningOn != null && headIndex != null) lean(grid, leaningOn, headIndex, cells, crossing)
    }

    /**
     * The nearest day to [date] a range may end on, walking back toward [anchor],
     * which it may: the anchor itself if there is none between.
     */
    private fun reachToward(date: LocalDate, anchor: LocalDate): LocalDate {
        val step = if (date > anchor) -1 else 1
        var day = date
        while (day != anchor && !isSelectable(day)) day = day.plus(step, DateTimeUnit.DAY)
        return day
    }

    fun end() {
        if (!down) return
        down = false
        dayTicker.reset()
        val grid = geometry()
        val target = head?.let { h -> grid?.indexOf(h) }?.let { grid?.centreOf(it) }
        releasing = scope.launch {
            // Both home — the band to the end it has and the cap onto its own day —
            // and only then do the days take their own picture back, which is the
            // same picture.
            coroutineScope {
                if (target != null) {
                    launch {
                        animate(bandX, target.x, animationSpec = motion.springOrTween(motion.springSnappy)) { value, _ ->
                            bandX = value
                        }
                    }
                }
                launch { cap.animateTo(Offset.Zero, motion.springOrTween(motion.springSnappy)) }
                flowing?.join()
            }
            live = false
            leaning = null
            anchor = null
            head = null
            headCell = null
        }
    }

    /**
     * Aims the cap: re-based by [from] if a cell was crossed, then pulled toward the
     * finger. In one coroutine, so the date it is measured from and the value it is
     * measured by change together. `Offset.Zero` is a cap with nowhere to come from.
     */
    private fun lean(grid: GridGeometry, date: LocalDate, index: Int, cells: Offset, from: Offset?) {
        val centre = grid.centreOf(index)
        val reading = Offset(
            (cells.x - centre.x).coerceIn(-MaxLean, MaxLean),
            (cells.y - centre.y).coerceIn(-MaxLean, MaxLean),
        )
        val lean = Offset(if (grid.rtl) -reading.x else reading.x, reading.y)
        scope.launch {
            when (from) {
                Offset.Zero -> cap.snapTo(Offset.Zero)
                null -> Unit
                else -> cap.snapTo(cap.value + from)
            }
            leaning = date
            // The lean is the detent's pull, and a slider's turns off under
            // reduced motion; so does this one.
            val pull = if (motion.reduceMotion) 0f else SliderDefaults.DetentPull
            cap.animateTo(lean * pull, motion.springOrTween(motion.springSnappy))
        }
    }
}

/** The pointer input for [drag], on whatever node holds the grid. */
internal fun Modifier.calendarDragInput(drag: CalendarDragState): Modifier =
    onSizeChanged { drag.width = it.width.toFloat() }
        .pointerInput(drag) {
            // Waits for touch slop, so a tap still belongs to the cell it landed on
            // and the two never argue over one press. And **only from a day**: a
            // press anywhere else is left alone, unconsumed, for the swipe that
            // pages the month. `detectDragGestures` took every drag there was,
            // and consumed it whether or not it started a range.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (!drag.startsOnDay(down.position)) return@awaitEachGesture
                try {
                    val moved = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        ?: return@awaitEachGesture
                    drag.start(down.position)
                    drag.move(moved.position)
                    followPointer(moved.id) { change ->
                        drag.move(change.position)
                        change.consume()
                    }
                } finally {
                    drag.end()
                }
            }
        }

/** These formats with weeks starting on [first] instead, or themselves if they already do. */
internal fun LocaleFormats.startingOn(first: DayOfWeek): LocaleFormats =
    if (first == conventions.firstDayOfWeek) this else withConventions(conventions.copy(firstDayOfWeek = first))

/** One-letter column headings, from the week's first day. */
internal fun LocaleFormats.weekdayInitials(): List<String> =
    conventions.weekdays().map { weekdayName(it, NameWidth.Narrow) }

/**
 * The band between the anchor and the handle, drawn by the grid while a drag is live.
 *
 * **Across a row it runs to the handle**, and so always under the leaning cap:
 * the day being left fills behind it. **Where the handle has snapped to another
 * week, each row's end flows** from where it was to where it now is — the rest
 * of the upper week filling, and the start of the lower one up to the handle's
 * column — rather than jumping; [boundary] is each row's end, and
 * [CalendarDragState.boundary] is where the flow lives.
 *
 * Reported as wanting exactly that: *"the accent colour should always be touching
 * the top and/or the start of the handle we're dragging."*
 *
 * @param anchorAt The anchor's cell in this month, or null when it is in another.
 * @param forward Whether the range runs from the anchor on to the point.
 */
internal fun DrawScope.drawLiveBand(
    leadingBlanks: Int,
    daysInMonth: Int,
    rows: Int,
    anchorAt: Int?,
    forward: Boolean,
    boundary: (Int) -> Float,
    colour: Color,
    inset: Float,
    rtl: Boolean,
) {
    if (rows <= 0) return
    val cellWidth = size.width / Columns
    val rowHeight = size.height / rows
    val first = leadingBlanks
    val last = leadingBlanks + daysInMonth - 1
    for (row in 0 until rows) {
        var from: Float
        var to: Float
        if (forward) {
            from = when {
                anchorAt == null -> 0f
                row < anchorAt / Columns -> continue
                row == anchorAt / Columns -> anchorAt % Columns + 0.5f
                else -> 0f
            }
            to = boundary(row)
        } else {
            from = boundary(row)
            to = when {
                anchorAt == null -> Columns.toFloat()
                row > anchorAt / Columns -> continue
                row == anchorAt / Columns -> anchorAt % Columns + 0.5f
                else -> Columns.toFloat()
            }
        }
        // Only over days: never into the blanks either side of the month.
        from = maxOf(from, (first - row * Columns).coerceIn(0, Columns).toFloat())
        to = minOf(to, (last + 1 - row * Columns).coerceIn(0, Columns).toFloat())
        if (to <= from) continue
        val left = if (rtl) (Columns - to) * cellWidth else from * cellWidth
        drawRect(
            colour,
            topLeft = Offset(left, row * rowHeight + inset),
            size = Size((to - from) * cellWidth, rowHeight - inset * 2f),
        )
    }
}

/**
 * The way to the next month from its first or last day: a small chevron in the
 * day's own box, on the side the other month is, in a little ring that fills as
 * the handle is held past the day.
 *
 * In the day's box rather than a cell of its own — reported: *"make it part of
 * the first/last day's box, so we don't get issues with months that start/end
 * on a monday/sunday"*, where there is no blank beside the day to put anything
 * in. And round the chevron alone rather than the whole day — *"rather than
 * circling the whole number … just circle the arrow"* — so the day keeps its own
 * look, cap and all, and the ring is plainly the arrow's.
 *
 * Drawn rather than an icon, because it is a mark on a day rather than a glyph
 * from anyone's set, and not a control anyone taps: the header's arrows are the
 * way to page for everything but a finger already busy with a drag.
 *
 * @param day The middle of the edge day's cell.
 * @param halfCell Half the cell, in pixels: the chevron sits against its inner edge.
 * @param pointsLeft Which way the chevron points, and which side of the number it
 *   sits: toward the other month.
 */
internal fun DrawScope.drawEdgeArrow(
    day: Offset,
    halfCell: Float,
    pointsLeft: Boolean,
    progress: Float,
    alpha: Float,
    ring: Color,
    fill: Color,
    chevron: Color,
    stroke: Float,
    cap: StrokeCap,
) {
    if (alpha <= 0f) return
    val (out, radius) = arrowRing(halfCell)
    val side = if (pointsLeft) -1f else 1f
    val centre = Offset(day.x + side * out, day.y)
    drawCircle(ring, radius = radius, center = centre, alpha = alpha, style = Stroke(stroke))
    if (progress > 0f) {
        drawArc(
            color = fill,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(centre.x - radius, centre.y - radius),
            size = Size(radius * 2f, radius * 2f),
            alpha = alpha,
            // The theme's line ends, as a progress ring's are; the ring itself
            // stays round, as a progress ring does. 0.5.2.
            style = Stroke(stroke * ProgressStrokeShare, cap = cap),
        )
    }
    val arm = radius * ChevronShare
    // A hair toward the tip, so the chevron looks centred in its ring.
    val tip = centre.x + side * arm * 0.25f
    val path = Path().apply {
        moveTo(tip - side * arm / 2f, centre.y - arm)
        lineTo(tip + side * arm / 2f, centre.y)
        lineTo(tip - side * arm / 2f, centre.y + arm)
    }
    drawPath(path, chevron, alpha = alpha, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Where an edge day's arrow ring sits and how big it is, for a day [halfCell]
 * pixels from its middle to its nearest edge: the ring's centre, that far out
 * from the day's middle toward the other month, and its radius.
 *
 * In proportion to the day. It was a fixed 6.5dp, sized when a day was a 48dp
 * pill; once a dragged day became a circle as tall as its 40dp week the same
 * ring sat inside it against the number — *"in the range picker, the little
 * "next/previous month arrow" is now too big"*. A fifth of the half-day
 * leaves a two-digit number its own room in a day of any size.
 */
internal fun Density.arrowRing(halfCell: Float): Pair<Float, Float> {
    val radius = halfCell * ArrowRingShare
    return (halfCell - radius - ArrowRingInset.toPx()) to radius
}

/** Seven columns, one a weekday. */
internal const val Columns: Int = 7

/** The most a cap leans toward the finger, in cells, before the pull. */
private const val MaxLean: Float = 0.5f

/** The ring round the arrow against half its day, and how far it sits in from the day's edge. */
private const val ArrowRingShare: Float = 0.2f
internal val ArrowRingInset = 1.dp

/** The progress arc, a little bolder than the ring it fills. */
private const val ProgressStrokeShare: Float = 1.4f

/** The chevron's half-height against its ring's radius. */
private const val ChevronShare: Float = 0.42f
