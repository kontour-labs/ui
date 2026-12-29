package io.kontour.ui.components.datetime

import kotlinx.coroutines.delay
import io.kontour.ui.interaction.rememberLongPressFeedback
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.calendar.BridgedList
import io.kontour.ui.components.calendar.rememberWeekSnap
import io.kontour.ui.components.calendar.tellsWheelFromFinger
import io.kontour.ui.interaction.DetentTicker
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.locale.LocaleFormats
import io.kontour.ui.theme.Theme
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * The weeks of a date picker, one under another, scrolling up and down as the
 * event calendar's month does: every row the same height, a day under its
 * weekday all the way down, and settling with a week at the top. The month most
 * on screen is the one the picker is about, its name in the header; the days of
 * the others are quieter.
 *
 * ### Why the pickers scroll now
 *
 * They paged, a month at a time, sideways, until 0.5.7. A range that crossed a
 * month's end could not be seen whole — the end of a stay was a page away from
 * its start — and dragging one out across a border needed the handle held over
 * an arrow in the month's last day until a ring round it filled. Asked for in
 * 0.5.7 as *"change all calendar-style components that span months to be
 * vertically scrollable, to go in line with our event calendar"*: six weeks are
 * in view however a month falls, a range across two months is one band, and a
 * drag carried to the top or bottom scrolls the weeks under it, as an event
 * carried there scrolls the event calendar's.
 *
 * ### How a range is drawn now
 *
 * A finger's drag scrolls the weeks, so it cannot also be the range. A day
 * held for a moment starts one from it, and a range's start or end, pressed,
 * is picked up at once to be moved — the thing a finger most often wants to do
 * to a range already there. A mouse or a pen, which does not scroll by
 * dragging, draws one as soon as it moves, as before. A tap is still a tap:
 * the start, and then the end. See [WeekDrag].
 */
@Composable
internal fun ScrollingWeeks(
    navigation: CalendarNavigationState,
    weeks: WeekScroll,
    formats: LocaleFormats,
    enabled: Boolean,
    isDateSelectable: (LocalDate) -> Boolean,
    today: LocalDate?,
    decorationFor: ((LocalDate) -> DayDecoration?)?,
    lined: Boolean,
    isSelected: (LocalDate) -> Boolean,
    rangePositionOf: ((LocalDate) -> RangePosition)?,
    onTap: (LocalDate) -> Unit,
    drag: WeekDrag?,
) {
    val selectable: (LocalDate) -> Boolean = if (enabled) isDateSelectable else NoDateSelectable
    val todayFlash = LocalTodayFlash.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val snap = rememberWeekSnap(weeks.list)
    Column(Modifier.fillMaxWidth()) {
        WeekdayInitials(weeks.formats, enabled)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cellSize = maxWidth / Columns
            val rowHeight = weekRowHeight(cellSize, lined)
            val density = LocalDensity.current
            val rowPx = with(density) { rowHeight.toPx() }
            val cellPx = with(density) { cellSize.toPx() }
            weeks.Follows(navigation)
            if (drag != null) {
                SideEffect {
                    drag.rowPx = rowPx
                    drag.cellPx = cellPx
                    drag.rtl = rtl
                    drag.isSelectable = selectable
                    drag.enabled = enabled
                }
            }
            LazyColumn(
                state = weeks.list,
                flingBehavior = snap,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight * WeeksInView)
                    .tellsWheelFromFinger(snap)
                    .then(if (drag != null) Modifier.weekDragInput(drag, weeks) else Modifier),
            ) {
                items(count = weeks.count, key = { weeks.bridged.real(it) }) { index ->
                    val start = weeks.weekAt(index)
                    Row(Modifier.fillMaxWidth().height(rowHeight)) {
                        for (column in 0 until Columns) {
                            val date = start.plus(column, DateTimeUnit.DAY)
                            DayCell(
                                date = date,
                                modifier = Modifier.weight(1f),
                                selected = isSelected(date),
                                enabled = selectable(date),
                                calendarEnabled = enabled,
                                isToday = date == today,
                                decoration = decorationFor?.invoke(date),
                                lined = lined,
                                rangePosition = rangePositionOf?.invoke(date) ?: RangePosition.None,
                                formats = formats,
                                cellSize = cellSize,
                                rowHeight = rowHeight,
                                dragging = false,
                                travelling = false,
                                flash = if (date == today) todayFlash else null,
                                capTravel = { Offset.Zero },
                                onSelectedChange = onTap,
                                roundStart = column == 0,
                                roundEnd = column == Columns - 1,
                                quiet = !date.inMonth(navigation.visibleMonth),
                                instant = drag?.live == true,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** How tall a week is for cells [cellSize] wide: as [CalendarMonth]'s, so a scrolling picker's weeks and a month's agree. */
@Composable
internal fun weekRowHeight(cellSize: Dp, lined: Boolean): Dp {
    val density = LocalDensity.current
    val decorationLine = with(density) { Theme.typography.labelSmall.lineHeight.toDp() }
    val numberLine = with(density) {
        maxOf(Theme.typography.bodyMedium.lineHeight.toDp(), Theme.typography.labelMedium.lineHeight.toDp())
    }
    return maxOf(minOf(cellSize, MaxRowHeight), numberLine) + if (lined) decorationLine else 0.dp
}

/** Weeks in view: six, which every month fits, as the event calendar's month shows. */
internal const val WeeksInView: Int = 6

private fun LocalDate.inMonth(first: LocalDate): Boolean = year == first.year && month == first.month

/**
 * Where a picker's weeks are scrolled to, and the arithmetic of which week is
 * which row.
 *
 * Rows are counted in weeks from the one holding 1 January 1900, to the end of
 * 2199: three centuries, as a birthday and a booking both need, and 15,650 rows a
 * `LazyColumn` lays out six of at a time.
 */
@Stable
internal class WeekScroll(val formats: LocaleFormats, opensOn: LocalDate) {
    private val origin: LocalDate = startOf(LocalDate(1900, 1, 1))

    /** How many weeks there are to scroll through. */
    val count: Int = indexOf(LocalDate(2199, 12, 31)) + 1

    val list = LazyListState(firstVisibleItemIndex = indexOf(firstOf(opensOn)))

    /**
     * The bridge a far move puts across [list], as the event calendar's month
     * puts one across its weeks: the list's indices are the bridged ones, so
     * [weekAt] reads through it, and [rowOf] finds a week's row.
     */
    val bridged = BridgedList(list)

    /** The first day of the week [date] is in. */
    fun startOf(date: LocalDate): LocalDate =
        date.plus(-formats.conventions.columnOf(date.dayOfWeek), DateTimeUnit.DAY)

    fun indexOf(date: LocalDate): Int =
        ((startOf(date).toEpochDays() - origin.toEpochDays()) / DaysInWeek).toInt().coerceIn(0, Int.MAX_VALUE)

    /** The week the list's row [index] shows, across a bridge if one is up. */
    fun weekAt(index: Int): LocalDate = origin.plus(bridged.real(index) * DaysInWeek, DateTimeUnit.DAY)

    /** The list's row that shows [date]'s week; null for one a bridge has left out. */
    fun rowOf(date: LocalDate): Int? = bridged.indexOf(indexOf(date))

    /**
     * The month most on screen: the one with the most days in view, a row
     * part-scrolled out counted for what of it shows. Kept unless another month
     * has half a week's more of the screen, so a row half in at a border does
     * not swap the header back and forth.
     */
    fun dominant(current: LocalDate): LocalDate? {
        val info = list.layoutInfo
        val top = info.viewportStartOffset
        val bottom = info.viewportEndOffset
        val shares = HashMap<LocalDate, Float>()
        for (item in info.visibleItemsInfo) {
            if (item.size <= 0) continue
            val shown = (min(bottom, item.offset + item.size) - max(top, item.offset)).coerceAtLeast(0) / item.size.toFloat()
            if (shown <= 0f) continue
            val start = weekAt(item.index)
            for (day in 0 until DaysInWeek) {
                val month = firstOf(start.plus(day, DateTimeUnit.DAY))
                shares[month] = (shares[month] ?: 0f) + shown
            }
        }
        val best = shares.maxByOrNull { it.value } ?: return null
        val kept = shares[current] ?: 0f
        return if (best.key != current && best.value - kept < Hysteresis) current else best.key
    }

    /** Whether a jump the scroll did not make is under way: the header shows where it is going, not what it passes. */
    var jumping: Boolean by mutableStateOf(false)

    /** The month the scroll last put in the header, which a jump must not go back to. */
    private var heard: LocalDate? = null

    /**
     * Keeps [navigation] and the scroll in step: the month most on screen goes
     * to the header, and a month the header asks for — its arrows, the today
     * button, the chooser, a caller's `jumpTo` — is scrolled to, its first week at
     * the top, as the event calendar's month is.
     *
     * A near one is travelled to, week by week. One more than half a year away
     * slides in one screen, across a bridge: the weeks just past the screen stand
     * in for the month's, so today pressed years away takes no longer than the
     * next month does. It used to cut there, which read as the picker breaking:
     * *"we need the date picker and all it's variants to scroll, like the event
     * calendar does, when you click today … the user can't sit there waiting
     * forever for it to scroll"*, asked for 0.5.7.
     */
    @Composable
    fun Follows(navigation: CalendarNavigationState) {
        // A month the chooser's drums pass through is jumped to: a drum turned
        // through a year asks for a month every couple of frames, and a scroll
        // to each is a scroll nobody sees the end of.
        val reduce = Theme.motion.reduceMotion || LocalCalendarCuts.current
        LaunchedEffect(this, navigation) {
            snapshotFlow { if (jumping) null else dominant(navigation.visibleMonth) }.collect { month ->
                if (month != null && month != navigation.visibleMonth) {
                    heard = month
                    navigation.visibleMonth = month
                }
            }
        }
        // A bridge a finger stopped mid-slide comes down once the list rests
        // clear of its edge.
        LaunchedEffect(this) {
            snapshotFlow { bridged.up && !list.isScrollInProgress && list.layoutInfo.visibleItemsInfo.isNotEmpty() }
                .collect { idle -> if (idle) bridged.close() }
        }
        SideEffect {
            navigation.atMonth = {
                list.firstVisibleItemIndex == indexOf(navigation.visibleMonth) && list.firstVisibleItemScrollOffset == 0
            }
        }
        LaunchedEffect(this, navigation, reduce) {
            var answered = navigation.asked
            snapshotFlow { navigation.visibleMonth to navigation.asked }.collectLatest { (month, asked) ->
                // The month it has already, unless it was asked for by name:
                // Today, with its month in the header and its week scrolled off,
                // did nothing.
                if (month == heard && asked == answered) return@collectLatest
                heard = month
                answered = asked
                jumping = true
                try {
                    // Taken down first, so the rows are counted plainly from here.
                    bridged.clear()
                    val target = indexOf(month)
                    if (list.firstVisibleItemIndex == target && list.firstVisibleItemScrollOffset == 0) return@collectLatest
                    when {
                        reduce -> list.scrollToItem(target)
                        abs(target - list.firstVisibleItemIndex) <= FarWeeks -> list.animateScrollToItem(target)
                        else -> {
                            val landing = bridged.open(target, fill = WeeksInView)
                            val first = list.layoutInfo.visibleItemsInfo.firstOrNull()
                            if (landing == null || first == null) {
                                list.scrollToItem(target)
                            } else {
                                // By the pixel, every row one height, with the
                                // spring the event calendar's far month slides
                                // on: see `rememberMonthList`.
                                val px = first.offset + (landing - first.index) * first.size.toFloat()
                                list.animateScrollBy(px, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium, visibilityThreshold = LandingPx))
                                list.scrollToItem(landing)
                                bridged.close()
                            }
                        }
                    }
                } finally {
                    jumping = false
                }
            }
        }
    }

    private companion object {
        const val DaysInWeek = 7

        /** How much more of the screen another month needs to take the header: half a week's days. */
        const val Hysteresis = 3.5f

        /** Further than this in weeks, a month slides in across a bridge rather than being scrolled through. */
        const val FarWeeks = 26

        /** How near its place a far month's slide stops, in pixels, for the scroll after it to put it there. */
        const val LandingPx = 1f
    }
}

private fun firstOf(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

/** Whether a picker's month changes are jumps rather than scrolls: while its chooser's wheels are up. */
internal val LocalCalendarCuts = staticCompositionLocalOf { false }

@Composable
internal fun rememberWeekScroll(formats: LocaleFormats, opensOn: LocalDate): WeekScroll =
    remember(formats) { WeekScroll(formats, opensOn) }

/**
 * A range being drawn on a scrolling picker's weeks by a press: from the day it
 * started on, the **anchor**, to the day under it now, the **head**, reported
 * as it moves so the range on screen is the caller's own.
 *
 * - **A finger** scrolls the weeks when it drags up or down, so a range is
 *   drawn by setting off across from a day, by holding the day still for a
 *   moment first, felt as a long press is, or by pressing a range's start or
 *   end, which picks that end up at once with the other as the anchor, and is
 *   felt once it has been held as long. Let go
 *   without having moved, that was a tap, and starts a new range on that day.
 * - **A mouse or a pen** does not scroll by dragging, so a drag from a day draws
 *   a range from it as soon as it has moved.
 * - **Near the top or the bottom** the weeks scroll under the press, faster the
 *   nearer it is, so a range runs on into the months either side.
 *
 * The head changes week only once the press is a quarter of a week past the
 * edge of the one it is in: a finger does not drag in a straight line, and the
 * rest of a week filling because a thumb sagged a few pixels was reported of
 * the paging picker's drag. Across, it follows the press day by day. A day that
 * cannot be chosen is passed over, the head staying where it was.
 */
@Stable
internal class WeekDrag(private val ticker: DetentTicker, private val held: () -> Unit) {
    /** Reports the range: the earlier day first, and no end until it has moved off the anchor unless an end was picked up. */
    var onSelect: (LocalDate, LocalDate?) -> Unit = { _, _ -> }
    var isSelectable: (LocalDate) -> Boolean = { true }

    /** Whether the picker takes a range at all: disabled, a press on a range's end picks nothing up either. */
    var enabled: Boolean = true

    /** The range as it stands, to tell whether a press is on one of its ends. */
    var range: () -> Pair<LocalDate?, LocalDate?> = { null to null }

    var rowPx: Float = 0f
    var cellPx: Float = 0f
    var rtl: Boolean = false

    /** Whether a range is being drawn now. */
    var live: Boolean by mutableStateOf(false)
        private set

    private var anchor: LocalDate? = null
    private var head: LocalDate? = null
    private var grabbed = false

    /** Whether the head has left the day it was picked up on, if only to come back. */
    private var moved = false

    /** Where the press is, in the list's own pixels. */
    var press: Offset = Offset.Zero
        private set

    /**
     * A range starts from [from] at [at]. [felt] plays the long press's haptic:
     * for a finger, whose hold gave no other sign that the drag would now draw
     * rather than scroll. An end's press waits for [feelHold]. Raised 2026-12-04 for
     * 0.5.7, from a phone: *"there needs to be haptics"*.
     */
    fun begin(from: LocalDate, at: LocalDate, endPickedUp: Boolean, felt: Boolean = false) {
        if (felt) held()
        anchor = from
        head = at
        grabbed = endPickedUp
        moved = false
        live = true
        ticker.reset()
        ticker.at(at.toEpochDays().toInt())
        // An end picked up is the range as it was, which nobody has to be told.
        if (!endPickedUp) report()
    }

    /**
     * A finger that picked up an end is holding it still. Not as it is pressed:
     * that may yet be a tap, which starts a new range, and a tap that feels like
     * a hold says something else has happened. 2026-12-29 for 0.6.3.
     */
    fun feelHold() {
        if (live && grabbed) held()
    }

    /** The press is at [at]; [dayAt] says which day is under it, and the rows laid out where the head's week is now. */
    fun move(at: Offset, weeks: WeekScroll) {
        press = at
        val current = head ?: return
        val day = weeks.dayAt(at, this) ?: return
        val headIndex = weeks.rowOf(current)
        val headRow = weeks.list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == headIndex }
        val next = if (headRow != null && weeks.rowOf(day) != headRow.index) {
            // Down or up a week only once well past the edge of the head's.
            val slack = rowPx * WeekSlack
            if (at.y > headRow.offset - slack && at.y < headRow.offset + headRow.size + slack) {
                weeks.dayAt(Offset(at.x, (headRow.offset + headRow.size / 2).toFloat()), this) ?: return
            } else {
                day
            }
        } else {
            day
        }
        if (next == current || !isSelectable(next)) return
        head = next
        moved = true
        ticker.at(next.toEpochDays().toInt())
        report()
    }

    /**
     * How deep the press is in the band at the top, negative, or at the bottom
     * of the weeks, as a share of the band: 0 outside it, 1 at the very edge.
     */
    fun edgeDepth(weeks: WeekScroll): Float {
        val height = weeks.list.layoutInfo.viewportSize.height.toFloat()
        val zone = rowPx * EdgeZone
        if (zone <= 0f || height <= 0f) return 0f
        val y = press.y
        return when {
            y < zone -> -(1f - (y / zone).coerceIn(0f, 1f))
            y > height - zone -> 1f - ((height - y) / zone).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    /**
     * The press was let go rather than taken away. On an end of a range that it
     * picked up and moved nowhere it was a tap, which on a finished range starts
     * a new one, as it does on every other day. Asked for 2026-12-29 for 0.6.2:
     * a tap there did nothing at all.
     */
    fun lifted() {
        val day = head ?: return
        if (grabbed && !moved && isSelectable(day)) onSelect(day, null)
    }

    fun end() {
        live = false
        anchor = null
        head = null
    }

    private fun report() {
        val from = anchor ?: return
        val to = head ?: return
        when {
            to == from -> onSelect(from, if (grabbed) from else null)
            to < from -> onSelect(to, from)
            else -> onSelect(from, to)
        }
    }

    private companion object {
        /** How far past the edge of the head's week, in weeks, the press goes before the head follows it there. */
        const val WeekSlack = 0.25f
    }
}

/** The day under [at], in the list's pixels: its week from the rows laid out, its weekday from the column. */
internal fun WeekScroll.dayAt(at: Offset, drag: WeekDrag): LocalDate? {
    if (drag.cellPx <= 0f) return null
    val row = list.layoutInfo.visibleItemsInfo.firstOrNull { at.y >= it.offset && at.y < it.offset + it.size } ?: return null
    val physical = floor(at.x / drag.cellPx).toInt().coerceIn(0, Columns - 1)
    val column = if (drag.rtl) Columns - 1 - physical else physical
    return weekAt(row.index).plus(column, DateTimeUnit.DAY)
}

@Composable
internal fun rememberWeekDrag(): WeekDrag {
    val ticker = rememberDetentTicker()
    val held = rememberLongPressFeedback()
    return remember(ticker, held) { WeekDrag(ticker, held) }
}

/**
 * The press that draws a range on [weeks]: see [WeekDrag] for when it does.
 *
 * On the initial pass, ahead of the list and the days: once a range is being
 * drawn, every move is consumed there, so the list does not scroll and the day
 * under the release does not take it for a tap. Until then nothing is taken,
 * and a finger that sets off scrolls the weeks as it would anywhere.
 */
internal fun Modifier.weekDragInput(drag: WeekDrag, weeks: WeekScroll): Modifier = pointerInput(drag, weeks) {
    coroutineScope {
    val scope = this
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (!drag.enabled) return@awaitEachGesture
        val day = weeks.dayAt(down.position, drag) ?: return@awaitEachGesture
        val (start, end) = drag.range()
        val pickedUp = start != null && end != null && start != end && (day == start || day == end)
        val finger = down.type == PointerType.Touch
        val slop = viewConfiguration.touchSlop
        // Whether a finger set off across rather than holding: drawn at once,
        // and not felt as a hold, since nothing was held.
        var across = false
        if (!pickedUp) {
            if (!drag.isSelectable(day)) return@awaitEachGesture
            if (finger) {
                // Held still for [RangeHoldMillis], or set off across: the
                // weeks scroll only up and down, so a finger going sideways
                // means the range, and draws it at once. Asked for 2026-12-04
                // for 0.5.7: *"can we make it so dragging left/right
                // automatically starts the drag"*. Up or down, or lifted, is
                // the list's or the day's.
                val gaveUp = withTimeoutOrNull(RangeHoldMillis) {
                    var verdict: Boolean? = null
                    while (verdict == null) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            verdict = true
                        } else {
                            val moved = change.position - down.position
                            if (moved.getDistance() > slop) {
                                across = abs(moved.x) > abs(moved.y) * AcrossSlope
                                if (across) change.consume()
                                verdict = !across
                            }
                        }
                    }
                    verdict
                }
                if (gaveUp == true) return@awaitEachGesture
            } else {
                // A mouse or a pen: a range once it has moved off the day.
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                    if (!change.pressed) return@awaitEachGesture
                    if ((change.position - down.position).getDistance() > slop) break
                }
            }
        }
        val anchor = when {
            !pickedUp -> day
            day == start -> end
            else -> start
        }
        drag.begin(anchor, day, endPickedUp = pickedUp, felt = finger && !across && !pickedUp)
        val holding = if (finger && pickedUp) scope.launch { delay(RangeHoldMillis); drag.feelHold() } else null
        // Off across, the range reaches where the finger already is.
        if (across) drag.move(currentEvent.changes.firstOrNull { it.id == down.id }?.position ?: down.position, weeks)
        // The weeks scroll under a press in the band at the top or the bottom,
        // for as long as it is there: a frame loop only then, so a press held
        // still in the middle asks for no frames.
        var edge: Job? = null
        fun scrollsAtEdge() {
            if (edge?.isActive == true || drag.edgeDepth(weeks) == 0f) return
            edge = scope.launch {
                var last = 0L
                while (isActive) {
                    val depth = drag.edgeDepth(weeks)
                    if (depth == 0f) break
                    val now = withFrameNanos { it }
                    if (last != 0L) {
                        weeks.list.scrollBy(depth * drag.rowPx * EdgeWeeksPerSecond * (now - last) / 1e9f)
                        drag.move(drag.press, weeks)
                    }
                    last = now
                }
            }
        }
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) {
                    drag.lifted()
                    break
                }
                // Carried off, the days it passes are what is felt.
                if ((change.position - down.position).getDistance() > slop) holding?.cancel()
                drag.move(change.position, weeks)
                scrollsAtEdge()
            }
        } finally {
            holding?.cancel()
            edge?.cancel()
            drag.end()
        }
    }
    }
}

/**
 * How long a finger holds a day still before a drag from it draws a range.
 *
 * The platform's long press, 400ms on Android and 500ms here, was the first
 * try, and too long to wait for on a phone: *"the press and hold time could be
 * less"*, 2026-12-04 for 0.5.7. A finger that means to scroll is past the touch
 * slop well inside this, and a tap is up well inside it too, so neither is
 * taken for a hold.
 */
private const val RangeHoldMillis = 250L

/**
 * How much further across than up or down a finger's first movement goes for it
 * to draw a range at once: within about 34° of level. A thumb scrolling the
 * weeks drifts sideways too, and a range set off by a scroll would be a surprise.
 */
private const val AcrossSlope = 1.5f

/** The band at the top and the bottom of the weeks where a press scrolls them: half a week. */
private const val EdgeZone = 0.5f

/** How fast the weeks scroll under a press at the very edge, in weeks a second. */
private const val EdgeWeeksPerSecond = 6f
