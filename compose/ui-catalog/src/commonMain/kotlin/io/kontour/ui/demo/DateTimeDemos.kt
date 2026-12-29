package io.kontour.ui.demo

import io.kontour.ui.adaptive.WindowWidthClass
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.foundation.FillPattern
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.LaunchedEffect
import kotlinx.datetime.plus
import kotlinx.datetime.DateTimeUnit
import io.kontour.ui.theme.Tone
import io.kontour.ui.components.calendar.rememberEventCalendarState
import io.kontour.ui.components.calendar.EventCalendar
import io.kontour.ui.components.calendar.EventCalendarDefaults
import io.kontour.ui.components.calendar.CalendarView
import io.kontour.ui.components.calendar.CalendarDaysStyle
import io.kontour.ui.components.calendar.CalendarSwitcher
import io.kontour.ui.components.calendar.CalendarEvent
import io.kontour.ui.theme.ProvideTokens
import io.kontour.ui.locale.HourCycle
import io.kontour.ui.locale.DateOrder
import io.kontour.ui.locale.DateStyle
import io.kontour.ui.locale.ListStyle
import io.kontour.ui.locale.PseudoLocale
import io.kontour.ui.locale.PseudoLocalised
import io.kontour.ui.locale.RelativeUnit
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Plane
import io.kontour.icons.tabler.outline.User
import io.kontour.icons.tabler.outline.Map
import io.kontour.icons.tabler.outline.ChevronDown
import io.kontour.ui.components.datetime.ActivityCalendar
import io.kontour.ui.components.datetime.ActivityLegend
import io.kontour.ui.components.datetime.ActivityMark
import io.kontour.ui.components.datetime.ActivityCalendarDefaults
import io.kontour.ui.components.datetime.ActivityLevels
import io.kontour.ui.components.datetime.CalendarMonth
import io.kontour.ui.components.datetime.DateField
import io.kontour.ui.components.datetime.DatePicker
import io.kontour.ui.components.datetime.FieldPicker
import io.kontour.ui.components.datetime.DayDecoration
import io.kontour.ui.components.datetime.DateTimeField
import io.kontour.ui.components.datetime.DateRangePicker
import io.kontour.ui.components.datetime.MultiDatePicker
import io.kontour.ui.components.datetime.MultiDateField
import io.kontour.ui.components.datetime.DateTimePicker
import io.kontour.ui.components.datetime.RelativeTimeText
import io.kontour.ui.components.datetime.TimeField
import io.kontour.ui.components.datetime.TimePicker
import io.kontour.ui.components.datetime.WheelPicker
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlin.time.Duration.Companion.minutes
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import io.kontour.ui.components.datetime.DateTimePickerDefaults
import io.kontour.ui.components.datetime.TimePickerDefaults
import kotlin.time.Duration.Companion.seconds

/**
 * A fixed "today", not the real one.
 *
 * These demos are drawn by the render sweep as well as read in a browser, and a
 * calendar that moves with the wall clock produces a different image every day.
 */
private val Today = LocalDate(2026, 6, 12)

/** As wide as a form's field, on a pane with room for more. */
private val DateFieldWidth = Modifier.widthIn(max = 420.dp).fillMaxWidth()

// --- What the calendars share ----------------------------------------------

/** Fares under the days, a holiday in its own colour and dots for trips booked: `decorationFor`. */
private val fares = Knob.Flag("Fares", initial = true)

/** Whether the decorations keep their colours on the chosen days: `DayDecoration.keepColours`. */
private val keepColours = Knob.Flag("Keep colours")

/** The line under the numbers the fares are written on. It is there by default with decorations, and not without. */
private val decorationLine = Knob.Flag("Decoration line", initial = true, param = "showDecorationLine")

/** The first is the reader's own, from their language and region. */
private val firstDay = Knob.Choice(
    "First day of the week",
    listOf(null, DayOfWeek.MONDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
    name = { day -> day?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "The reader's" },
    param = "firstDayOfWeek",
)

/** Without a glyph the month's name still opens its wheels, but nothing on a touchscreen says so. */
private val calendarChooser = Knob.Flag("Month chooser icon", initial = true)
private val calendarArrows = Knob.Flag("Month arrows", initial = true)
private val calendarToday = Knob.Flag("Today button", initial = true)

/** What the calendars' code adds for the knobs that are not one parameter each. */
private fun DemoScope.calendarArguments(): Array<String> = listOfNotNull(
    "chooserIcon = Tabler.Outline.ChevronDown".takeIf { this[calendarChooser] },
    "previousIcon = null".takeIf { !this[calendarArrows] },
    "nextIcon = null".takeIf { !this[calendarArrows] },
    "todayIcon = null".takeIf { !this[calendarToday] },
    "decorationFor = { day -> fareOn(day) }".takeIf { this[fares] },
).toTypedArray()

/** With no decorations there is no line for them, so its knob has nothing to say. */
private fun DemoScope.withoutDecorations(): Set<String> = if (this[fares]) emptySet() else setOf("showDecorationLine")

/** A fare for most days from [Today] on, a little cheaper midweek; none before. */
private fun demoFare(day: LocalDate): Double? =
    if (day < Today || day.day % 7 == 0) null else 30.0 + (day.day * 7) % 25 - if (day.dayOfWeek.ordinal in 1..3) 6 else 0

@Composable
private fun demoDecorations(on: Boolean, keep: Boolean): ((LocalDate) -> DayDecoration?)? {
    if (!on) return null
    val formats = Theme.formats
    val cheap = Theme.colours.success.solid
    val holiday = Theme.colours.warning.container
    val booked = Theme.colours.info.solid
    return { day: LocalDate ->
        val fare = demoFare(day)
        val isHoliday = day == LocalDate(2026, 6, 8)
        // A trip already booked on these: a dot, and a plane on the first.
        val trip = day.day == 15 || day.day == 19
        if (fare == null && !isHoliday && !trip) {
            null
        } else {
            DayDecoration(
                text = fare?.let { formats.currency(it, "AUD").substringBefore('.') },
                textColour = if (fare != null && fare < 30.0) cheap else Color.Unspecified,
                icon = if (day.day == 15) Tabler.Outline.Plane else null,
                iconColour = booked,
                dots = if (trip) listOf(booked) else emptyList(),
                containerColour = if (isHoliday) holiday else Color.Unspecified,
                keepColours = keep,
            )
        }
    }
}

// --- ActivityCalendar -------------------------------------------------------

/**
 * A made-up year of trips, the same on every run: a hash of each day, quieter
 * at weekends, with about a third of days empty.
 */
private fun demoActivity(end: LocalDate): Map<LocalDate, Int> = (0 until 371).associate { back ->
    val day = end.minus(DatePeriod(days = back))
    val hash = ((day.toEpochDays() * 2_654_435_761L) ushr 9) % 13
    val weekend = day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY
    day to (if (hash < 4) 0 else (hash - 3).toInt()).let { if (weekend) it / 3 else it }
}

private val activityColours = Knob.Choice(
    "Colours",
    listOf("Theme", "Green", "Blue"),
    initial = "Green",
    param = "colours",
    default = "Theme",
    write = {
        when (it) {
            "Green" -> "ActivityCalendarDefaults.colours(full = Theme.colours.success.solid)"
            "Blue" -> "ActivityCalendarDefaults.colours(full = Theme.colours.info.solid)"
            else -> "ActivityCalendarDefaults.colours()"
        }
    },
)

private val activityLevels = Knob.Choice(
    "Levels",
    listOf<ActivityLevels>(ActivityLevels.Quantiles, ActivityLevels.Thresholds(listOf(1, 3, 6, 9))),
    name = { if (it is ActivityLevels.Thresholds) "Thresholds" else "Quantiles" },
    param = "levels",
    write = { if (it is ActivityLevels.Thresholds) "ActivityLevels.Thresholds(listOf(1, 3, 6, 9))" else "ActivityLevels.Quantiles" },
)

private val activityWeeks = Knob.Count("Weeks", 53, 13..53, param = "weeks", step = 10)

/** Fixed cells scroll once they are wider than the page; fitted ones never have to. */
private val activityCellSize = Knob.Choice(
    "Cell size",
    listOf(Dp.Unspecified, 8.dp, 12.dp, 16.dp, 20.dp),
    name = { if (it == Dp.Unspecified) "Fits the width" else "${it.value.toInt()} dp" },
    param = "cellSize",
    write = { if (it == Dp.Unspecified) "Dp.Unspecified" else "${it.value.toInt()}.dp" },
)
private val activityCellGap = Knob.Size("Cell gap", 3.dp, 0.dp..6.dp, param = "cellGap")
private val activityCellShape = shapeKnob("Cell shape", "cellShape")

private val activityMonths = Knob.Flag("Month labels", initial = true, param = "showMonthLabels")

private val activityWeekdays = Knob.Flag("Weekday labels", initial = true, param = "showWeekdayLabels")

/** What the shades mean, under the grid: a square of each, one blended bar, or nothing. */
private val activityLegend =
    Knob.Choice("Legend", ActivityLegend.entries.toList(), ActivityLegend.Steps, param = "legend")

private val activityEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/**
 * Days decorated as well as shaded: holidays folded over, trips with an icon, busy
 * days counted — and with "All", every one that applies, so a holiday spent
 * travelling carries both. "Rings" is on its own: two round each busy day.
 */
private val activityMarks = Knob.Choice("Marks", listOf("None", "Holidays", "Trips", "Busy days", "All", "Rings"))

/** Western Australia's public holidays in the demo's year. */
private val holidays = listOf(
    LocalDate(2026, 1, 1), LocalDate(2026, 1, 26), LocalDate(2026, 3, 2), LocalDate(2026, 4, 3),
    LocalDate(2026, 4, 6), LocalDate(2026, 4, 27), LocalDate(2026, 6, 1),
    LocalDate(2025, 9, 29), LocalDate(2025, 12, 25), LocalDate(2025, 12, 26),
)

/** Days away, with a plane on them. */
private val trips = mapOf(
    // A holiday as well: under "All" it carries a folded corner and a plane.
    LocalDate(2026, 1, 26) to "Ferry to Rottnest",
    LocalDate(2026, 2, 13) to "Flight to Sydney",
    LocalDate(2026, 2, 17) to "Flight home",
    LocalDate(2026, 5, 8) to "Flight to Broome",
)

internal val ActivityCalendarDemo = ComponentDemo(
    slug = "activity-calendar",
    name = "ActivityCalendar",
    summary = "Use an ActivityCalendar to show a pattern over a year, such as how often someone travelled.",
    knobs = listOf(
        activityColours,
        activityLevels,
        activityMarks,
        activityLegend,
        activityWeeks,
        activityCellSize,
        activityCellGap,
        activityCellShape,
        activityMonths,
        activityWeekdays,
        firstDay,
        activityEnabled,
    ),
    code = {
        Sample(
            "ActivityCalendar",
            "activity = tripsByDay",
            "end = today",
            "selected = picked",
            "onDayClick = { picked = it }",
            *listOfNotNull(
                "marksFor = { date, count -> marksOn(date, count) }".takeIf { this[activityMarks] != "None" },
            ).toTypedArray(),
            before = "var picked by remember { mutableStateOf<LocalDate?>(null) }",
        )
    },
) {
    val end = LocalDate(2026, 6, 5)
    val activity = remember { demoActivity(end) }
    var picked by remember { mutableStateOf<LocalDate?>(null) }
    val formats = Theme.formats
    val marks = this[activityMarks]
    val cellShape = this[activityCellShape]
    val holidayColour = Theme.colours.warning.solid
    val tripColour = Theme.colours.info.solid
    val rubyColour = Theme.colours.warning.solid
    val omarColour = Theme.colours.info.solid
    ActivityCalendar(
        activity = activity,
        end = end,
        modifier = Modifier.fillMaxWidth(),
        enabled = this[activityEnabled],
        weeks = this[activityWeeks],
        today = end,
        selected = picked,
        onDayClick = {
            picked = it
            echo("${activity[it] ?: 0} on ${formats.date(it, DateStyle.Medium)}")
        },
        levels = this[activityLevels],
        colours = when (this[activityColours]) {
            "Green" -> ActivityCalendarDefaults.colours(full = Theme.colours.success.solid)
            "Blue" -> ActivityCalendarDefaults.colours(full = Theme.colours.info.solid)
            else -> ActivityCalendarDefaults.colours()
        },
        cellSize = this[activityCellSize],
        cellGap = this[activityCellGap],
        cellShape = if (cellShape == DemoShape.Default) ActivityCalendarDefaults.CellShape else cellShape.or(Theme.shapes.small),
        showMonthLabels = this[activityMonths],
        showWeekdayLabels = this[activityWeekdays],
        legend = this[activityLegend],
        firstDayOfWeek = this[firstDay] ?: formats.conventions.firstDayOfWeek,
        marksFor = if (marks == "None") {
            null
        } else {
            { date, count ->
                val all = marks == "All"
                listOfNotNull(
                    ActivityMark(corner = holidayColour, contentDescription = "Public holiday")
                        .takeIf { (all || marks == "Holidays") && date in holidays },
                    trips[date]?.takeIf { all || marks == "Trips" }
                        ?.let { ActivityMark(icon = Tabler.Outline.Plane, fill = tripColour, contentDescription = it) },
                    ActivityMark(text = "$count", contentDescription = "A busy day")
                        .takeIf { (all || marks == "Busy days") && count >= 8 },
                    ActivityMark(outline = rubyColour, contentDescription = "Ruby").takeIf { marks == "Rings" && count >= 8 },
                    ActivityMark(outline = omarColour, contentDescription = "Omar").takeIf { marks == "Rings" && count >= 8 },
                )
            }
        },
    )
}

// --- EventCalendar ----------------------------------------------------------

/**
 * The view the event calendar opens in; its own switcher changes it too. The
 * week, because the hours, the weeks side by side and how days are laid out
 * all show there.
 */
private val eventCalendarView = Knob.Choice("View", EventCalendarDefaults.Views, initial = CalendarView.Week)

/** How many weeks the week view shows side by side. */
private val eventCalendarWeeks = Knob.Choice("Weeks", listOf(1, 2, 3), initial = 1)

/** How the three-day and week views lay their days out. */
private val eventCalendarDays =
    Knob.Choice("Days", CalendarDaysStyle.entries.toList(), CalendarDaysStyle.Hours, param = "daysStyle")

/** Off, only the all-day events and those a day or longer. */
private val eventCalendarTimed = Knob.Flag("Timed events", initial = true, param = "showTimedEvents")

private val eventCalendarHour = Knob.Size("Hour height", 64.dp, 40.dp..120.dp, param = "hourHeight", step = 4.dp)

/** The step a moved, stretched or new event lands on. */
private val eventCalendarSnap = Knob.Choice(
    "Snap",
    listOf(5.minutes, 15.minutes, 30.minutes, 60.minutes),
    initial = 15.minutes,
    name = { "${it.inWholeMinutes} min" },
    param = "snap",
    write = { "${it.inWholeMinutes}.minutes" },
)

/** How the header offers the views. */
private val eventCalendarSwitcher =
    Knob.Choice("Switcher", CalendarSwitcher.entries.toList(), initial = CalendarSwitcher.Segmented)

/** Off, the calendar has no day view: a day opened shows its week. */
private val eventCalendarDayView = Knob.Flag("Day view", initial = true)
private val eventCalendarEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** A fortnight of a working life, round the demo's today. */
internal fun demoCalendarEvents(today: LocalDate): List<CalendarEvent> {
    fun at(days: Int, hour: Int, minute: Int = 0) = LocalDateTime(today.plus(days, DateTimeUnit.DAY), LocalTime(hour, minute))
    return listOf(
        CalendarEvent(1, "Stand-up", at(0, 9), at(0, 9, 15)),
        CalendarEvent(2, "Design review", at(0, 9), at(0, 10, 30), tone = Tone.Info, location = "Room 4"),
        // Hatched, and said so in its title: not yet confirmed.
        CalendarEvent(3, "Planning (tentative)", at(0, 10), at(0, 11), pattern = FillPattern.Diagonal),
        CalendarEvent(4, "Lunch with Sam", at(0, 12), at(0, 13), tone = Tone.Success, icon = Tabler.Outline.User),
        CalendarEvent(5, "Gym", at(0, 18), at(0, 19), tone = Tone.Neutral),
        CalendarEvent(6, "Perth trip", startDate = today.minus(1, DateTimeUnit.DAY), endDate = today.plus(2, DateTimeUnit.DAY), tone = Tone.Warning, icon = Tabler.Outline.Map),
        CalendarEvent(7, "Dentist", at(1, 15, 30), at(1, 16), tone = Tone.Danger),
        CalendarEvent(8, "Stand-up", at(1, 9), at(1, 9, 15)),
        CalendarEvent(9, "Release", startDate = today.plus(6, DateTimeUnit.DAY), tone = Tone.Accent),
        CalendarEvent(10, "Flight to Sydney", at(7, 22), at(8, 6), tone = Tone.Info, icon = Tabler.Outline.Plane),
        CalendarEvent(11, "Retro", at(-2, 14), at(-2, 15)),
        CalendarEvent(12, "Public holiday", startDate = today.plus(12, DateTimeUnit.DAY), tone = Tone.Warning, editable = false, pattern = FillPattern.Dots),
    )
}

internal val EventCalendarDemo = ComponentDemo(
    slug = "event-calendar",
    name = "EventCalendar",
    summary = "Use an EventCalendar to show what's on and when.",
    knobs = listOf(
        eventCalendarView,
        eventCalendarWeeks,
        eventCalendarDays,
        eventCalendarTimed,
        eventCalendarHour,
        eventCalendarSnap,
        eventCalendarSwitcher,
        eventCalendarDayView,
        eventCalendarEnabled,
    ),
    tall = true,
    code = {
        val weeks = this[eventCalendarWeeks]
        val opening = listOfNotNull(
            "initialView = CalendarView.${this[eventCalendarView]}",
            "initialWeekCount = $weeks".takeIf { weeks > 1 },
        )
        Sample(
            "EventCalendar",
            "state = calendar",
            "events = events",
            "onEventClick = { open(it) }",
            "onCreateRequest = { start, end -> add(start, end) }",
            "onEventMove = { event, start, end -> move(event, start, end) }",
            *listOfNotNull(
                "views = EventCalendarDefaults.Views - CalendarView.Day".takeIf { !this[eventCalendarDayView] },
                "header = { EventCalendarDefaults.Header(it, switcher = CalendarSwitcher.Dropdown) }"
                    .takeIf { this[eventCalendarSwitcher] == CalendarSwitcher.Dropdown },
            ).toTypedArray(),
            before = "val calendar = rememberEventCalendarState(${opening.joinToString()})",
        )
    },
) {
    val switcher = this[eventCalendarSwitcher]
    val views = if (this[eventCalendarDayView]) EventCalendarDefaults.Views else EventCalendarDefaults.Views - CalendarView.Day
    val today = LocalDate(2026, 10, 14)
    val view = this[eventCalendarView]
    val weeks = this[eventCalendarWeeks]
    val calendar = rememberEventCalendarState(initialDate = today, initialView = view, initialWeekCount = weeks)
    LaunchedEffect(view) { calendar.show(view) }
    LaunchedEffect(weeks) { calendar.showWeeks(weeks) }
    // The demo keeps its events, as an app does, and takes the calendar's edits.
    var events by remember { mutableStateOf(demoCalendarEvents(today)) }
    var made by remember { mutableIntStateOf(100) }
    val formats = Theme.formats
    fun replace(event: CalendarEvent, start: LocalDateTime, end: LocalDateTime) {
        events = events.map { if (it.id == event.id) it.copy(start = start, end = end) else it }
    }
    // Its hours scroll, so on a phone it can leave the first controls on the screen.
    val compact = LocalWindowSizeClass.current.width == WindowWidthClass.Compact
    EventCalendar(
        state = calendar,
        events = events,
        now = LocalDateTime(today, LocalTime(11, 20)),
        onEventClick = { echo(it.title) },
        // A day pressed in the month, told and opened, as the calendar opens it by itself.
        onDayClick = {
            echo(formats.date(it, DateStyle.Medium))
            calendar.show(it, CalendarView.Day)
        },
        onTimeClick = { echo("${formats.date(it.date, DateStyle.Medium)} ${formats.time(it.time)}") },
        onCreateRequest = { start, end ->
            // From the month: whole days, midnight to midnight, kept as all-day.
            val wholeDays = start.time == LocalTime(0, 0) && end.time == LocalTime(0, 0) && end.date > start.date
            events = events + if (wholeDays) {
                CalendarEvent(made++, "New event", startDate = start.date, endDate = end.date.minus(1, DateTimeUnit.DAY))
            } else {
                CalendarEvent(made++, "New event", start, end)
            }
            echo(if (wholeDays) "New event on ${formats.date(start.date, DateStyle.Medium)}" else "New event at ${formats.time(start.time)}")
        },
        onEventMove = { event, start, end ->
            replace(event, start, end)
            echo("${event.title} moved")
        },
        onEventResize = { event, start, end ->
            replace(event, start, end)
            echo("${event.title} now ends ${formats.time(end.time)}")
        },
        onEventDelete = { event ->
            events = events.filterNot { it.id == event.id }
            echo("${event.title} deleted")
        },
        enabled = this[eventCalendarEnabled],
        snap = this[eventCalendarSnap],
        hourHeight = this[eventCalendarHour],
        daysStyle = this[eventCalendarDays],
        showTimedEvents = this[eventCalendarTimed],
        views = views,
        header = { EventCalendarDefaults.Header(it, switcher = switcher) },
        modifier = Modifier.fillMaxWidth().height(if (compact) EventCalendarPhoneHeight else EventCalendarDemoHeight),
    )
}

/** Tall enough for a month's six weeks with an event or two each, and a working day's hours. */
private val EventCalendarDemoHeight = 640.dp
private val EventCalendarPhoneHeight = 440.dp

// --- CalendarMonth ----------------------------------------------------------

private val monthMarksToday = Knob.Flag("Mark today", initial = true)
private val monthPastDays = Knob.Flag("Past days off")
private val monthEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val CalendarMonthDemo = ComponentDemo(
    slug = "calendar-month",
    name = "CalendarMonth",
    summary = "Use a CalendarMonth when the pickers don't fit, for example to show three months side by side.",
    knobs = listOf(fares, keepColours, decorationLine, firstDay, monthMarksToday, monthPastDays, monthEnabled),
    needs = mapOf(
        keepColours.needs(fares, true),
    ),
    tall = true,
    code = {
        Sample(
            "CalendarMonth",
            "month = month",
            "isSelected = { it == picked }",
            "onDayClick = { picked = it }",
            *listOfNotNull(
                "isDateSelectable = { it >= today }".takeIf { this[monthPastDays] },
                "today = today".takeIf { this[monthMarksToday] },
                "decorationFor = { day -> fareOn(day) }".takeIf { this[fares] },
            ).toTypedArray(),
            without = withoutDecorations(),
        )
    },
) {
    val decorationFor = demoDecorations(this[fares], this[keepColours])
    val pastDaysOff = this[monthPastDays]
    var picked by remember { mutableStateOf(LocalDate(2026, 6, 18)) }
    CalendarMonth(
        month = Today,
        // A predicate rather than a value, because the same calendar draws a
        // single date and a range and only the caller knows which.
        isSelected = { it == picked },
        onDayClick = { picked = it },
        modifier = Modifier.fillMaxWidth().wrapContentWidth(),
        enabled = this[monthEnabled],
        isDateSelectable = { !pastDaysOff || it >= Today },
        today = if (this[monthMarksToday]) Today else null,
        decorationFor = decorationFor,
        showDecorationLine = decorationFor != null && this[decorationLine],
        firstDayOfWeek = this[firstDay] ?: Theme.formats.conventions.firstDayOfWeek,
    )
}

// --- DatePicker -------------------------------------------------------------

/** Days gone by greyed, which is what a departure date wants: `isDateSelectable`. */
private val datePastDays = Knob.Flag("Past days off", initial = true)
private val dateEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val DatePickerDemo = ComponentDemo(
    slug = "date-picker",
    name = "DatePicker",
    summary = "Use a DatePicker when the calendar should always be visible.",
    knobs = listOf(
        fares,
        keepColours,
        decorationLine,
        firstDay,
        datePastDays,
        calendarChooser,
        calendarArrows,
        calendarToday,
        dateEnabled,
    ),
    needs = mapOf(
        keepColours.needs(fares, true),
    ),
    tall = true,
    code = {
        Sample(
            "DatePicker",
            "value = depart",
            "onValueChange = { depart = it }",
            "today = today",
            *listOfNotNull("isDateSelectable = { it >= today }".takeIf { this[datePastDays] }).toTypedArray(),
            *calendarArguments(),
            without = withoutDecorations(),
        )
    },
) {
    val decorationFor = demoDecorations(this[fares], this[keepColours])
    val pastDaysOff = this[datePastDays]
    var depart by remember { mutableStateOf(LocalDate(2026, 6, 18)) }
    DatePicker(
        value = depart,
        onValueChange = {
            depart = it
            echo("$it")
        },
        // The picker stops at a phone's width; wider, it sits in the middle
        // rather than against the start.
        modifier = Modifier.fillMaxWidth().wrapContentWidth(),
        enabled = this[dateEnabled],
        today = Today,
        isDateSelectable = { !pastDaysOff || it >= Today },
        decorationFor = decorationFor,
        showDecorationLine = decorationFor != null && this[decorationLine],
        previousIcon = if (this[calendarArrows]) Theme.icons.chevronBack else null,
        nextIcon = if (this[calendarArrows]) Theme.icons.chevronForward else null,
        todayIcon = if (this[calendarToday]) Theme.icons.today else null,
        chooserIcon = if (this[calendarChooser]) Tabler.Outline.ChevronDown else null,
        firstDayOfWeek = this[firstDay] ?: Theme.formats.conventions.firstDayOfWeek,
    )
}

// --- DateRangePicker --------------------------------------------------------

private val rangePastDays = Knob.Flag("Past days off")
private val rangeEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val DateRangePickerDemo = ComponentDemo(
    slug = "date-range-picker",
    name = "DateRangePicker",
    summary = "Use a DateRangePicker for days in a row, such as a holiday or a hotel stay.",
    knobs = listOf(
        fares,
        keepColours,
        decorationLine,
        firstDay,
        rangePastDays,
        calendarChooser,
        calendarArrows,
        calendarToday,
        rangeEnabled,
    ),
    needs = mapOf(
        keepColours.needs(fares, true),
    ),
    tall = true,
    code = {
        Sample(
            "DateRangePicker",
            "start = arrive",
            "end = leave",
            "onRangeChange = { start, end -> arrive = start; leave = end }",
            "today = today",
            *listOfNotNull("isDateSelectable = { it >= today }".takeIf { this[rangePastDays] }).toTypedArray(),
            *calendarArguments(),
            without = withoutDecorations(),
        )
    },
) {
    val decorationFor = demoDecorations(this[fares], this[keepColours])
    val pastDaysOff = this[rangePastDays]
    var range by remember {
        mutableStateOf<Pair<LocalDate, LocalDate?>>(
            LocalDate(2026, 6, 9) to LocalDate(2026, 6, 19),
        )
    }
    DateRangePicker(
        start = range.first,
        end = range.second,
        onRangeChange = { start, end -> range = start to end },
        // In the middle of a pane wider than the picker's 308dp.
        modifier = Modifier.fillMaxWidth().wrapContentWidth(),
        enabled = this[rangeEnabled],
        today = Today,
        isDateSelectable = { !pastDaysOff || it >= Today },
        decorationFor = decorationFor,
        showDecorationLine = decorationFor != null && this[decorationLine],
        previousIcon = if (this[calendarArrows]) Theme.icons.chevronBack else null,
        nextIcon = if (this[calendarArrows]) Theme.icons.chevronForward else null,
        todayIcon = if (this[calendarToday]) Theme.icons.today else null,
        chooserIcon = if (this[calendarChooser]) Tabler.Outline.ChevronDown else null,
        firstDayOfWeek = this[firstDay] ?: Theme.formats.conventions.firstDayOfWeek,
    )
}

// --- MultiDatePicker --------------------------------------------------------

/** Three days are chosen to start with, so a limit of three greys the rest at once. */
private val multiMost = Knob.Choice(
    "Most days",
    listOf(null, 3, 5),
    name = { it?.toString() ?: "No limit" },
    param = "maxSelected",
)
private val multiEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val MultiDatePickerDemo = ComponentDemo(
    slug = "multi-date-picker",
    name = "MultiDatePicker",
    summary = "Use a MultiDatePicker when each day is a separate choice, such as the days someone could travel.",
    knobs = listOf(
        multiMost,
        fares,
        keepColours,
        decorationLine,
        firstDay,
        calendarChooser,
        calendarArrows,
        calendarToday,
        multiEnabled,
    ),
    needs = mapOf(
        keepColours.needs(fares, true),
    ),
    tall = true,
    code = {
        Sample(
            "MultiDatePicker",
            "values = suits",
            "onValueChange = { suits = it }",
            "today = today",
            "isDateSelectable = { it >= today && it.dayOfWeek != DayOfWeek.SUNDAY }",
            *calendarArguments(),
            without = withoutDecorations(),
        )
    },
) {
    val decorationFor = demoDecorations(this[fares], this[keepColours])
    // Two neighbours, so the picture shows them as two days and not a stay.
    var suits by remember { mutableStateOf(setOf(LocalDate(2026, 6, 15), LocalDate(2026, 6, 16), LocalDate(2026, 6, 25))) }
    MultiDatePicker(
        value = suits,
        onValueChange = { suits = it },
        modifier = Modifier.fillMaxWidth().wrapContentWidth(),
        enabled = this[multiEnabled],
        today = Today,
        isDateSelectable = { it >= Today && it.dayOfWeek != DayOfWeek.SUNDAY },
        maxSelected = this[multiMost],
        decorationFor = decorationFor,
        showDecorationLine = decorationFor != null && this[decorationLine],
        previousIcon = if (this[calendarArrows]) Theme.icons.chevronBack else null,
        nextIcon = if (this[calendarArrows]) Theme.icons.chevronForward else null,
        todayIcon = if (this[calendarToday]) Theme.icons.today else null,
        chooserIcon = if (this[calendarChooser]) Tabler.Outline.ChevronDown else null,
        firstDayOfWeek = this[firstDay] ?: Theme.formats.conventions.firstDayOfWeek,
    )
}

// --- TimePicker -------------------------------------------------------------

private val twelveHour = Knob.Flag("12-hour")

/** Five to start with, as a planner has: a wheel of sixty is a long way round. */
private val timeMinuteStep = Knob.Choice("Minute step", listOf(1, 5, 15), 5, param = "minuteStep", default = 1)
private val timeInfinite = Knob.Flag("Wrap around", initial = true, param = "infinite")
private val timeNow = Knob.Flag("Now button", initial = true)
private val timeEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

private fun clockOf(time: LocalTime): String = "${time.hour}:${time.minute.toString().padStart(2, '0')}"

private fun writtenTime(time: LocalTime?): String = time?.let { "LocalTime(${it.hour}, ${it.minute})" } ?: "null"

/**
 * A bound on the wheels: none, a time off the five-minute steps, which the
 * minutes start at the step after, and the afternoon, which on a 12-hour clock
 * leaves no morning to offer.
 */
private val earliestTime = Knob.Choice(
    "Earliest",
    listOf(null, LocalTime(9, 7), LocalTime(14, 0)),
    name = { time -> time?.let(::clockOf) ?: "Off" },
    param = "earliest",
    write = { writtenTime(it) },
)

private val latestTime = Knob.Choice(
    "Latest",
    listOf(null, LocalTime(8, 30), LocalTime(17, 0)),
    name = { time -> time?.let(::clockOf) ?: "Off" },
    param = "latest",
    write = { writtenTime(it) },
)

internal val TimePickerDemo = ComponentDemo(
    slug = "time-picker",
    name = "TimePicker",
    summary = "Use a TimePicker when the wheels should always be visible.",
    knobs = listOf(timeMinuteStep, twelveHour, timeInfinite, earliestTime, latestTime, timeNow, timeEnabled),
    code = {
        Sample(
            "TimePicker",
            "value = leaveAt",
            "onValueChange = { leaveAt = it }",
            *listOfNotNull("now = null".takeIf { !this[timeNow] }).toTypedArray(),
        )
    },
) {
    // On the hour, so the minutes either side show the wheel going round.
    var at by remember { mutableStateOf(LocalTime(8, 0)) }
    val step = this[timeMinuteStep]
    val infinite = this[timeInfinite]
    val latest = this[latestTime]
    // The two bounds are set apart, and an earliest past the latest would be a
    // day with no time in it.
    val earliest = this[earliestTime]?.takeIf { latest == null || it < latest }
    val now = this[timeNow]
    val enabled = this[timeEnabled]
    // The 12/24-hour choice is a *convention* rather than a parameter, provided
    // the way an app would provide it — once, for everything below.
    val formats = Theme.formats
    ProvideTokens(
        formats = formats.withConventions(
            formats.conventions.copy(hourCycle = if (this[twelveHour]) HourCycle.H12 else HourCycle.H23),
        ),
    ) {
        TimePicker(
            value = at,
            onValueChange = { at = it },
            enabled = enabled,
            minuteStep = step,
            infinite = infinite,
            earliest = earliest,
            latest = latest,
            now = if (now) TimePickerDefaults::currentTime else null,
        )
    }
}

// --- DateTimePicker ---------------------------------------------------------

private fun writtenDateTime(at: LocalDateTime?): String =
    at?.let { "LocalDateTime(LocalDate(${it.year}, ${it.month.number}, ${it.day}), LocalTime(${it.hour}, ${it.minute}))" } ?: "null"

/** The second is on the day chosen, so the wheels stop at it as well as the calendar. */
private val dateTimeEarliest = Knob.Choice(
    "Earliest",
    listOf(null, LocalDateTime(LocalDate(2026, 6, 16), LocalTime(9, 7)), LocalDateTime(LocalDate(2026, 6, 18), LocalTime(9, 7))),
    name = { at -> at?.let { "${it.day} June, ${clockOf(it.time)}" } ?: "Off" },
    param = "earliest",
    write = { writtenDateTime(it) },
)

private val dateTimeLatest = Knob.Choice(
    "Latest",
    listOf(null, LocalDateTime(LocalDate(2026, 6, 26), LocalTime(17, 0))),
    name = { at -> at?.let { "${it.day} June, ${clockOf(it.time)}" } ?: "Off" },
    param = "latest",
    write = { writtenDateTime(it) },
)

internal val DateTimePickerDemo = ComponentDemo(
    slug = "date-time-picker",
    name = "DateTimePicker",
    summary = "Use a DateTimePicker when the day and the time are one value, such as when to leave.",
    knobs = listOf(
        timeMinuteStep,
        twelveHour,
        timeInfinite,
        dateTimeEarliest,
        dateTimeLatest,
        fares,
        keepColours,
        decorationLine,
        firstDay,
        calendarChooser,
        calendarArrows,
        calendarToday,
        timeNow,
        timeEnabled,
    ),
    needs = mapOf(
        keepColours.needs(fares, true),
    ),
    tall = true,
    code = {
        Sample(
            "DateTimePicker",
            "value = leaveAt",
            "onValueChange = { leaveAt = it }",
            "today = today",
            *calendarArguments(),
            *listOfNotNull("now = null".takeIf { !this[timeNow] }).toTypedArray(),
            without = withoutDecorations(),
        )
    },
) {
    var leave by remember { mutableStateOf(LocalDateTime(LocalDate(2026, 6, 18), LocalTime(8, 0))) }
    val decorationFor = demoDecorations(this[fares], this[keepColours])
    val line = this[decorationLine]
    val step = this[timeMinuteStep]
    val infinite = this[timeInfinite]
    val earliest = this[dateTimeEarliest]
    val latest = this[dateTimeLatest]
    val now = this[timeNow]
    val enabled = this[timeEnabled]
    val arrows = this[calendarArrows]
    val todayButton = this[calendarToday]
    val chooser = this[calendarChooser]
    // The clock is a convention, provided as an app would; see the time picker's.
    val formats = Theme.formats
    val first = this[firstDay] ?: formats.conventions.firstDayOfWeek
    ProvideTokens(
        formats = formats.withConventions(
            formats.conventions.copy(hourCycle = if (this[twelveHour]) HourCycle.H12 else HourCycle.H23),
        ),
    ) {
        DateTimePicker(
            value = leave,
            onValueChange = { leave = it },
            modifier = Modifier.fillMaxWidth().wrapContentWidth(),
            enabled = enabled,
            today = Today,
            decorationFor = decorationFor,
            showDecorationLine = decorationFor != null && line,
            previousIcon = if (arrows) Theme.icons.chevronBack else null,
            nextIcon = if (arrows) Theme.icons.chevronForward else null,
            todayIcon = if (todayButton) Theme.icons.today else null,
            chooserIcon = if (chooser) Tabler.Outline.ChevronDown else null,
            minuteStep = step,
            infinite = infinite,
            // Days before its date are greyed, and on its date the wheels
            // start at its time.
            earliest = earliest,
            latest = latest,
            now = if (now) DateTimePickerDefaults::currentDateTime else null,
            firstDayOfWeek = first,
        )
    }
}

// --- TimeField --------------------------------------------------------------

private val timeFieldLabel = Knob.Words("Label", initial = "Leave at", param = "label")
private val timeFieldSupporting = Knob.Words("Supporting text", param = "supporting")
private val timeFieldError = Knob.Words("Error message", param = "errorMessage")
private val timeFieldEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val TimeFieldDemo = ComponentDemo(
    slug = "time-field",
    name = "TimeField",
    summary = "Use a TimeField for a time in a form.",
    knobs = listOf(timeFieldLabel, timeFieldSupporting, timeFieldError, timeFieldEnabled),
    code = {
        Sample(
            "TimeField",
            "value = leaveAt",
            "onClick = { picking = true }",
            before = """
                var leaveAt by remember { mutableStateOf(LocalTime(8, 15)) }
                var picking by remember { mutableStateOf(false) }

                FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Leave at") {
                    TimePicker(value = leaveAt, onValueChange = { leaveAt = it })
                }
            """,
        )
    },
) {
    var leaveAt by remember { mutableStateOf(LocalTime(8, 15)) }
    var picking by remember { mutableStateOf(false) }
    TimeField(
        value = leaveAt,
        onClick = { picking = true },
        modifier = DateFieldWidth,
        enabled = this[timeFieldEnabled],
        label = this[timeFieldLabel].ifEmpty { null },
        supporting = this[timeFieldSupporting].ifEmpty { null },
        errorMessage = this[timeFieldError].ifEmpty { null },
    )
    // A sheet on a phone, a dialog on anything wider: the same as the date
    // field's. The wheels set the time as they turn, so there is no Cancel.
    FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Leave at") {
        TimePicker(value = leaveAt, onValueChange = { leaveAt = it }, minuteStep = 5)
    }
}

// --- DateField --------------------------------------------------------------

/** One field for each kind of value, all of them opened with a `FieldPicker`. */
private val dateFieldKind = Knob.Choice("Field", listOf("DateField", "DateTimeField", "MultiDateField"))

/**
 * Whether the field starts with no date, so its placeholder shows until a day
 * is picked. A `DateTimeField` always has a value.
 */
private val dateFieldEmpty = Knob.Flag("Starts empty")

/** How a `DateField` writes its date, from "14/03/2026" to the weekday spelled out. */
private val dateFieldStyle = Knob.Choice("Style", DateStyle.entries.toList(), DateStyle.Medium, param = "style")
private val dateFieldLabel = Knob.Words("Label", initial = "Travel date", param = "label")
private val dateFieldPlaceholder =
    Knob.Words("Placeholder", initial = "Select…", param = "placeholder", default = "Select…")
private val dateFieldSupporting = Knob.Words("Supporting text", param = "supporting")
private val dateFieldError = Knob.Words("Error message", param = "errorMessage")

/** Whether a phone's sheet ends in Done rather than a close, for a picker that takes several taps. */
private val dateFieldDone = Knob.Flag("Done on a phone", param = "done")
private val dateFieldEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val DateFieldDemo = ComponentDemo(
    slug = "date-field",
    name = "DateField",
    summary = "Use a DateField for a date in a form.",
    covers = listOf("DateField", "DateTimeField", "MultiDateField", "FieldPicker"),
    knobs = listOf(
        dateFieldKind,
        dateFieldEmpty,
        dateFieldStyle,
        dateFieldLabel,
        dateFieldPlaceholder,
        dateFieldSupporting,
        dateFieldError,
        dateFieldDone,
        dateFieldEnabled,
    ),
    needs = mapOf(
        dateFieldPlaceholder.needs(dateFieldEmpty, true),
    ),
    variations = listOf(dateFieldKind),
    code = {
        val kind = this[dateFieldKind]
        val several = kind == "MultiDateField"
        val picker = when (kind) {
            "DateTimeField" -> "DateTimePicker(value = date, onValueChange = { date = it })"
            "MultiDateField" -> "MultiDatePicker(value = dates, onValueChange = { dates = it })"
            else -> "DatePicker(value = date, onValueChange = { date = it; picking = false })"
        }
        // The picker's own parameter, so it is written on the picker.
        val done = if (this[dateFieldDone]) ", done = true" else ""
        Sample(
            kind,
            if (several) "values = dates" else "value = date",
            "onClick = { picking = true }",
            before = "var picking by remember { mutableStateOf(false) }\n\n" +
                "FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = \"Travel date\"$done) {\n" +
                "    $picker\n}",
            without = when (kind) {
                "DateTimeField" -> setOf("done", "style", "placeholder")
                "MultiDateField" -> setOf("done", "style")
                else -> setOf("done")
            },
        )
    },
) {
    val kind = this[dateFieldKind]
    val empty = this[dateFieldEmpty]
    val enabled = this[dateFieldEnabled]
    val label = this[dateFieldLabel].ifEmpty { null }
    val placeholder = this[dateFieldPlaceholder]
    val supporting = this[dateFieldSupporting].ifEmpty { null }
    val error = this[dateFieldError].ifEmpty { null }
    var date by remember(empty) { mutableStateOf<LocalDate?>(if (empty) null else LocalDate(2026, 6, 18)) }
    var moment by remember { mutableStateOf(LocalDateTime(LocalDate(2026, 6, 18), LocalTime(9, 30))) }
    var several by remember(empty) {
        mutableStateOf(if (empty) emptySet() else setOf(LocalDate(2026, 6, 15), LocalDate(2026, 6, 16)))
    }
    var picking by remember { mutableStateOf(false) }
    when (kind) {
        "DateTimeField" -> DateTimeField(
            value = moment,
            onClick = { picking = true },
            modifier = DateFieldWidth,
            enabled = enabled,
            label = label,
            supporting = supporting,
            errorMessage = error,
        )
        "MultiDateField" -> MultiDateField(
            value = several,
            onClick = { picking = true },
            modifier = DateFieldWidth,
            enabled = enabled,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
        )
        else -> DateField(
            value = date,
            onClick = { picking = true },
            modifier = DateFieldWidth,
            enabled = enabled,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            style = this[dateFieldStyle],
        )
    }
    // All open the same way: a sheet on a phone, a dialog on anything wider.
    FieldPicker(
        visible = picking,
        onDismissRequest = { picking = false },
        title = label ?: "Travel date",
        done = this[dateFieldDone],
    ) {
        when (kind) {
            "DateTimeField" -> DateTimePicker(
                value = moment,
                onValueChange = { moment = it },
                today = Today,
                chooserIcon = Tabler.Outline.ChevronDown,
                minuteStep = 5,
            )
            // Several taps, so it stays open.
            "MultiDateField" -> MultiDatePicker(
                value = several,
                onValueChange = { several = it },
                today = Today,
                isDateSelectable = { it >= Today },
                chooserIcon = Tabler.Outline.ChevronDown,
            )
            else -> DatePicker(
                value = date,
                // A date is picked at one tap, so the picker goes with it.
                onValueChange = { date = it; picking = false },
                today = Today,
                chooserIcon = Tabler.Outline.ChevronDown,
            )
        }
    }
}

// --- WheelPicker ------------------------------------------------------------

/** Odd numbers only: the chosen row is the middle one. */
private val wheelRows = Knob.Choice("Rows shown", listOf(3, 5, 7), 5, param = "visibleItems")
private val wheelRowHeight = Knob.Size("Row height", 40.dp, 28.dp..56.dp, param = "itemHeight", step = 2.dp)

/**
 * Whether the list wraps past its ends.
 *
 * Hours do wrap — 23 is next to 00 — and a picker that stops dead at midnight
 * makes the user scroll the whole way back. Off is right for anything with a
 * real first and last, which is why it is the default.
 */
private val wheelInfinite = Knob.Flag("Wrap around", initial = true, param = "infinite", default = false)
private val wheelEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

internal val WheelPickerDemo = ComponentDemo(
    slug = "wheel-picker",
    name = "WheelPicker",
    summary = "Use a WheelPicker for values in order, where people usually move only a few steps.",
    knobs = listOf(wheelInfinite, wheelRows, wheelRowHeight, wheelEnabled),
    code = {
        Sample(
            "WheelPicker",
            "items = (0..23).toList()",
            "selectedIndex = hour",
            "onSelectedIndexChange = { hour = it }",
            "itemLabel = { it.toString().padStart(2, '0') }",
        )
    },
) {
    // Near the start, so wrapping shows at once: 23 above 00, or nothing.
    var index by remember { mutableStateOf(1) }
    val values = remember { (0..23).map { it.toString().padStart(2, '0') } }
    WheelPicker(
        items = values,
        selectedIndex = index,
        onSelectedIndexChange = { index = it },
        itemLabel = { it },
        modifier = Modifier.widthIn(max = 160.dp),
        enabled = this[wheelEnabled],
        contentDescription = "Hour",
        visibleItems = this[wheelRows],
        itemHeight = this[wheelRowHeight],
        infinite = this[wheelInfinite],
        onSelectedIndexChangeFinished = { echo("Settled on ${values[index]}") },
    )
}

// --- RelativeTimeText -------------------------------------------------------

/** Below nothing it has passed: "4 min ago". */
private val relativeMinutes = Knob.Count("Minutes until", 4, -10..90)

/**
 * Whether the number rolls over as the countdown ticks.
 *
 * The one place a departure board's animation is worth the frames: the digit
 * that changes is the whole content, and a roll says *this just changed* where
 * a silent swap looks like a re-render.
 */
private val relativeAnimate = Knob.Flag("Animate", initial = true, param = "animateValue", default = false)

/** From here down it reads "now". */
private val relativeImminent = Knob.Choice(
    "Now from",
    listOf(30.seconds, 2.minutes, 5.minutes),
    name = { if (it < 1.minutes) "${it.inWholeSeconds} seconds" else "${it.inWholeMinutes} minutes" },
    param = "imminentThreshold",
    write = { if (it < 1.minutes) "${it.inWholeSeconds}.seconds" else "${it.inWholeMinutes}.minutes" },
)
private val relativeColour = colourKnob("Colour", "colour")

internal val RelativeTimeTextDemo = ComponentDemo(
    slug = "relative-time-text",
    name = "RelativeTimeText",
    summary = "Use a RelativeTimeText for how long until something happens, or how long ago it did.",
    knobs = listOf(relativeMinutes, relativeAnimate, relativeImminent, relativeColour),
    code = { Sample("RelativeTimeText", "until = ${this[relativeMinutes]}.minutes") },
) {
    // A duration until, not an instant: the component ticks it down itself, so
    // what a caller hands over is "how long from when this composed".
    RelativeTimeText(
        until = this[relativeMinutes].minutes,
        style = Theme.typography.titleLarge,
        colour = this[relativeColour].or(Color.Unspecified),
        imminentThreshold = this[relativeImminent],
        animateValue = this[relativeAnimate],
    )
}

// --- LocaleFormats ----------------------------------------------------------

/**
 * A language that does not exist, over everything the formats write.
 *
 * Off is the reader's own; the other three are the tests a screen runs before a
 * translator sees it — longer words, right to left with Arabic-Indic digits, and
 * marks stacked above and below every letter.
 */
private val pseudoLocale = Knob.Choice("Pseudo-locale", listOf(null) + PseudoLocale.entries, name = { it?.name ?: "Off" })

private val hourCycle = Knob.Choice("Hour cycle", HourCycle.entries.toList(), HourCycle.H23)

private val dateOrder = Knob.Choice("Date order", DateOrder.entries.toList())

internal val LocaleFormatsDemo = ComponentDemo(
    slug = "locale-formats",
    name = "LocaleFormats",
    summary = "Use LocaleFormats for any date or number you show yourself, so that it matches the components.",
    covers = listOf("LocaleFormats", "PseudoLocalised"),
    knobs = listOf(hourCycle, dateOrder, pseudoLocale),
    code = {
        val mode = this[pseudoLocale]
        val text = "Text(Theme.formats.date(today, DateStyle.Full))\nText(Theme.formats.time(departs))"
        Sample(
            "ProvideTokens",
            """
                formats = formats.withConventions(
                    formats.conventions.copy(
                        hourCycle = HourCycle.${this[hourCycle]},
                        dateOrder = DateOrder.${this[dateOrder]},
                    ),
                )
            """,
            body = if (mode == null) text else "PseudoLocalised(PseudoLocale.$mode) {\n${text.prependIndent("    ")}\n}",
            before = "val formats = Theme.formats",
        )
    },
) {
    val mode = this[pseudoLocale]
    val formats = Theme.formats
    ProvideTokens(
        formats = formats.withConventions(
            formats.conventions.copy(hourCycle = this[hourCycle], dateOrder = this[dateOrder]),
        ),
    ) {
        if (mode == null) FormatsSpecimen() else PseudoLocalised(mode) { FormatsSpecimen() }
    }
}

/** One of everything the formats write, and a phrase from the strings around a count. */
@Composable
private fun FormatsSpecimen() {
    val formats = Theme.formats
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        Text(formats.date(Today, DateStyle.Full))
        Text(formats.dateTime(Today, LocalTime(14, 5)))
        Text(formats.date(Today, DateStyle.Short))
        Text(formats.integer(12_345))
        Text(formats.relativeTime(-5, RelativeUnit.Minute))
        Text(formats.list(listOf("Perth", "Fremantle", "Joondalup"), ListStyle.And))
        Text(
            Theme.strings.pageOfCount(formats.quantity(2), formats.quantity(12)),
            style = Theme.typography.labelSmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val dateTimeDemos = listOf(
    ActivityCalendarDemo,
    EventCalendarDemo,
    CalendarMonthDemo,
    DatePickerDemo,
    DateRangePickerDemo,
    MultiDatePickerDemo,
    TimePickerDemo,
    DateTimePickerDemo,
    TimeFieldDemo,
    DateFieldDemo,
    WheelPickerDemo,
    RelativeTimeTextDemo,
    LocaleFormatsDemo,
)
