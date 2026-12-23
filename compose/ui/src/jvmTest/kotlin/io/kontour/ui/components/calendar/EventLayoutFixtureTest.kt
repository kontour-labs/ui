package io.kontour.ui.components.calendar

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `design/fixtures/event-layout.json`, which the Svelte library's `event-layout.test.ts` reads too. */
class EventLayoutFixtureTest {

    private val fixture = design("fixtures/event-layout.json")

    private fun rows(name: String): List<List<Any?>> =
        fixture[name].items<Any?>().map { it.items<Any?>() }.also { assertTrue(it.size > 3, "only ${it.size} $name") }

    private fun cases(name: String): List<Map<String, Any?>> =
        fixture[name].items<Any?>().map { it.entries() }.also { assertTrue(it.size > 1, "only ${it.size} $name") }

    private val Any?.count get() = (this as Number).toInt()
    private val Any?.date get() = LocalDate.parse(this as String)
    private val Any?.moment get() = LocalDateTime.parse(this as String)

    private val Any?.events
        get() = items<Any?>().map {
            val event = it.items<Any?>()
            CalendarEvent(id = event[0]!!, title = event[0] as String, start = event[1].moment, end = event[2].moment, allDay = event.size > 3)
        }

    /** Numbers as whole ones, so that they compare with what the layout answers. */
    private val Any?.row get() = items<Any?>().map { if (it is Number) it.toInt() else it }

    private fun ends(before: Boolean, after: Boolean) = (if (before) "<" else "") + (if (after) ">" else "")

    @Test
    fun aDaysHoursAreLaidOutAlike() {
        for (case in cases("days")) {
            val placed = layoutTimedDay(case["day"].date, case["events"].events, case["least"].count, case["cascade"]?.count)
            assertEquals(
                case["placed"].items<Any?>().map { it.row },
                placed.map { listOf(it.event.id, it.start, it.end, it.lane, it.lanes, it.span, it.depth, ends(it.clippedStart, it.clippedEnd)) },
                "${case["of"]}",
            )
        }
    }

    @Test
    fun aRowOfDaysIsPackedAlike() {
        for (case in cases("rows")) {
            val events = case["events"].events
            val from = case["from"].date
            val days = case["days"].count
            val lines = case["lines"] as Boolean
            // What the calendar hands over: the events of these days, with every event's line.
            val shown = events.filter { it.overlaps(from, from.plus(days - 1, DateTimeUnit.DAY)) }
            val pack = packWeek(weekItems(from, shown, lines, days), case["most"].count, days, barRows(events, lines))
            assertEquals(
                case["placed"].items<Any?>().map { it.row },
                pack.placed.map { listOf(it.item.event.id, it.row, it.item.from, it.item.to, ends(it.item.continuesBefore, it.item.continuesAfter)) },
                "${case["of"]}",
            )
            assertEquals(case["more"].row, pack.more.toList(), "${case["of"]}")
            assertEquals(case["shownRows"].row, pack.shownRows.toList(), "${case["of"]}")
        }
    }

    @Test
    fun anEditGoesAsFar() {
        for ((start, end, proposed, step, to) in rows("resizedEnd")) {
            val at = resizedEnd(start.moment.epochMinute, end.moment.epochMinute, proposed.moment.epochMinute, step.count)
            assertEquals(to.moment, localDateTimeOfEpochMinute(at), "the end of $start to $end, at $proposed")
        }
        for ((start, end, proposed, step, to) in rows("resizedStart")) {
            val at = resizedStart(start.moment.epochMinute, end.moment.epochMinute, proposed.moment.epochMinute, step.count)
            assertEquals(to.moment, localDateTimeOfEpochMinute(at), "the start of $start to $end, at $proposed")
        }
        for (case in rows("movedStart")) {
            val (proposed, length, day, oneDay, step) = case
            val midnight = LocalDateTime.parse("${day}T00:00").epochMinute
            val at = movedStart(proposed.moment.epochMinute, length.count.toLong(), midnight, oneDay as Boolean, step.count)
            assertEquals(case[5].moment, localDateTimeOfEpochMinute(at), "$length minutes at $proposed")
        }
    }

    @Test
    fun aViewShowsTheSameDates() {
        for (case in rows("periods")) {
            val periods = CalendarPeriods(DayOfWeek.valueOf((case[0] as String).uppercase()), case[1].count, case[2].date.toEpochDays())
            val view = CalendarView.entries.single { it.name.equals(case[3] as String, ignoreCase = true) }
            val index = periods.indexOf(case[4].date, view)
            val shown = periods.visibleDates(index, view)
            val next = periods.visibleDates(index + 1, view).start
            assertEquals(case.drop(5).map { it.date }, listOf(shown.start, shown.endInclusive, next), "$case")
        }
    }

    @Test
    fun aScheduleHasTheSameRows() {
        for (case in cases("schedule")) {
            val items = scheduleItems(case["events"].events, case["from"].date, case["to"].date, case["today"]?.date)
            val rows = items.map { item ->
                when (item) {
                    is ScheduleMonth -> listOf(item.first.toString().take(7))
                    is ScheduleDay -> listOf(item.date.toString()) + item.events.map { it.id }
                }
            }
            assertEquals(case["rows"].items<Any?>().map { it.items<Any?>() }, rows, "from ${case["from"]}")
        }
    }

    @Test
    fun theSameMonthIsTheOneOnScreen() {
        for ((first, top, weeks, now, then) in rows("dominant")) {
            val periods = CalendarPeriods(DayOfWeek.valueOf((first as String).uppercase()))
            val row = 100
            val shown = List(weeks.count) { VisibleRow(top.date.plus(it * DaysPerWeek, DateTimeUnit.DAY), it * row, (it + 1) * row) }
            val month = periods.dominantMonth(shown, weeks.count * row, periods.indexOf(now.date, CalendarView.Month), hysteresis = row * DaysPerWeek / 2f)
            assertEquals(then.date, periods.startOf(month, CalendarView.Month), "$weeks weeks from $top")
        }
    }
}
