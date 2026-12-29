package io.kontour.ui.components.datetime

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.graphics.vector.ImageVector
import io.kontour.ui.foundation.Text
import io.kontour.ui.locale.LocaleFormats
import io.kontour.ui.locale.monthBeforeDay
import io.kontour.ui.locale.shortDay
import io.kontour.ui.theme.Strings
import io.kontour.ui.theme.Theme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/**
 * Picks several separate days: every day that suits, out of which one will be
 * settled on later.
 *
 * ```
 * var suits by remember { mutableStateOf(emptySet<LocalDate>()) }
 *
 * MultiDatePicker(
 *     values = suits,
 *     onValuesChange = { suits = it },
 *     today = today,
 *     // Nothing past, and not a day the workshop is closed.
 *     isDateSelectable = { it >= today && it.dayOfWeek != DayOfWeek.SUNDAY },
 *     maxSelected = 5,
 * )
 * ```
 *
 * A [DatePicker] holding a set: the same header, arrows, today button and
 * month-and-year wheels, the same scrolling weeks and decorations. **A tap
 * toggles one day**, and there is no drag, because the days are not a run and a
 * drag has no keyboard equivalent. Chosen days stay chosen across months.
 *
 * **Every chosen day is its own circle**, a lone day's shape, even beside
 * another chosen one. The days are alternatives, "Monday or Tuesday", and a band
 * joining neighbours would say "Monday to Tuesday", which is what a
 * [DateRangePicker] is for.
 *
 * Under the weeks, a line says what is chosen, "2 days chosen: Mon 14 and Tue 15
 * Dec", and once [maxSelected] is reached, why the other days have stopped
 * taking taps: "Up to 5 days". The total is said there rather than inside the
 * grid, as a range's is.
 *
 * Added in 0.5.11, for a booking that asks which days suit and calls back to
 * confirm one.
 *
 * It is its weeks tall, as a [DatePicker] is: put it somewhere that scrolls.
 *
 * @param values The days chosen, in any order.
 * @param onValuesChange Receives the whole set after each tap.
 * @param isDateSelectable Whether a day can be chosen. A day that can't stays
 *   on screen, greyed, and is announced as unavailable, so the shape of the
 *   month still reads. A chosen day can always be tapped to clear it.
 * @param maxSelected The most days that can be chosen, or `null` for no limit.
 *   Once reached, the days not chosen stop taking taps and are announced as
 *   unavailable until one is cleared.
 * @param decorationFor What to draw on a day besides its number, as a
 *   [DatePicker]'s: see [DayDecoration].
 */
@Composable
fun MultiDatePicker(
    values: Set<LocalDate>,
    onValuesChange: (Set<LocalDate>) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether a day can be chosen or cleared. Disabled, every day is drawn the
     * way an unselectable one is; the weeks still scroll.
     */
    enabled: Boolean = true,
    /**
     * The day ringed as today, and the one the button back to today goes to.
     * Null rings none.
     */
    today: LocalDate? = null,
    isDateSelectable: (LocalDate) -> Boolean = { true },
    maxSelected: Int? = null,
    decorationFor: ((LocalDate) -> DayDecoration?)? = null,
    /** See [DatePicker]. */
    showDecorationLine: Boolean = decorationFor != null,
    /** See [DatePicker]. */
    previousIcon: ImageVector? = Theme.icons.chevronBack,
    /** The arrow on a month, or null for no arrow. */
    nextIcon: ImageVector? = Theme.icons.chevronForward,
    /** See [DatePicker]. */
    todayIcon: ImageVector? = Theme.icons.today,
    /** See [DatePicker]: off by default, because the wheels need an `OverlayHost`. */
    chooserIcon: ImageVector? = null,
    /** Which month is showing, for moving the picker from outside it. */
    navigation: CalendarNavigationState = rememberCalendarNavigationState(
        values.minOrNull() ?: today ?: remember { DatePickerDefaults.currentDate() }
    ),
    /** How dates are written. */
    formats: LocaleFormats = Theme.formats,
    /** See [DatePicker]. */
    firstDayOfWeek: DayOfWeek = formats.conventions.firstDayOfWeek,
) {
    require(maxSelected == null || maxSelected > 0) { "maxSelected is the most days that can be chosen: at least one, or null" }
    val full = maxSelected != null && values.size >= maxSelected
    val strings = Theme.strings
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        CalendarFrame(
            modifier = Modifier,
            navigation = navigation,
            formats = formats,
            previousIcon = previousIcon,
            nextIcon = nextIcon,
            today = today,
            todayIcon = todayIcon,
            chooserIcon = chooserIcon,
        ) {
            val weekFormats = remember(formats, firstDayOfWeek) { formats.startingOn(firstDayOfWeek) }
            ScrollingWeeks(
                navigation = navigation,
                weeks = rememberWeekScroll(weekFormats, navigation.visibleMonth),
                formats = formats,
                enabled = enabled,
                // A chosen day always takes its tap, to clear it: one that has
                // since become unselectable, a day gone past, would otherwise be
                // stuck in the set. A day not chosen stops taking them once the
                // set is full, and is greyed and announced as unavailable then,
                // as any day that can't be chosen is.
                isDateSelectable = { it in values || (!full && isDateSelectable(it)) },
                today = today,
                decorationFor = decorationFor,
                lined = showDecorationLine,
                isSelected = { it in values },
                // No range: every chosen day is drawn as a lone one.
                rangePositionOf = null,
                onTap = { tapped -> onValuesChange(if (tapped in values) values - tapped else values + tapped) },
                drag = null,
            )
        }
        // What is chosen, and why no more can be, in prose rather than inside
        // the grid, as a range's length is.
        val chosen = if (values.isEmpty()) {
            strings.noDaysChosen
        } else {
            strings.daysChosen(formats.quantity(values.size), writeDays(values.sorted(), formats))
        }
        // The limit on a line of its own rather than joined on with ". ", which
        // is English's way of ending a sentence and not every language's. A
        // polite live region, so a screen reader hears the count after each
        // tap, and hears why the other days went unavailable when they did.
        Text(
            if (full) chosen + "\n" + strings.upToDays(formats.quantity(maxSelected)) else chosen,
            style = Theme.typography.bodySmall,
            colour = if (enabled) Theme.colours.contentMuted else Theme.colours.contentDisabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Theme.spacing.sm)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/**
 * The chosen days, shown as a tappable field, as [DateField] is for one day.
 *
 * ```
 * MultiDateField(values = suits, onClick = { picking = true }, label = "Days that suit")
 *
 * FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Days that suit", done = true) {
 *     // Several taps, so the picker stays open until Done.
 *     MultiDatePicker(values = suits, onValuesChange = { suits = it }, today = today)
 * }
 * ```
 *
 * The days are written as a list, "Mon 14 and Tue 15 Dec", and when they don't
 * fit on the field's line, as many as do and how many more: "Mon 14, Tue 15 and
 * 2 more". A screen reader hears every one.
 *
 * Unlike a [DatePicker] in a [FieldPicker], a tap on a day does not close it,
 * because choosing several days takes several taps. Give the [FieldPicker]
 * `done = true` so a phone's sheet has a Done button as well as its close.
 *
 * @param values The days chosen; empty shows [placeholder].
 * @param onClick Called when the field is pressed, to open the picker.
 * @param label What is written over the field, and what a screen reader calls
 *   it.
 * @param placeholder What it says while no days are chosen.
 * @param supporting A line under the field: what the days are for, or what they
 *   have to be.
 * @param errorMessage What is wrong with them, in place of [supporting].
 * @param formats How dates are written.
 */
@Composable
fun MultiDateField(
    values: Set<LocalDate>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String = Theme.strings.select,
    supporting: String? = null,
    errorMessage: String? = null,
    formats: LocaleFormats = Theme.formats,
    interactionSource: MutableInteractionSource? = null,
) {
    val strings = Theme.strings
    val sorted = remember(values) { values.sorted() }
    val shortened = remember(sorted, formats, strings) { shortenedDays(sorted, formats, strings) }
    PickerField(
        text = shortened.firstOrNull(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        label = label,
        interactionSource = interactionSource,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        shorter = shortened.drop(1),
    )
}

/**
 * [days] written as a list, longest first and then each one day shorter with
 * the rest counted: "Mon 14, Tue 15 and Wed 16 Dec", "Mon 14, Tue 15 and 1
 * more", "Mon 14 and 2 more". Empty for no days. The field shows the first that
 * fits on its line.
 */
internal fun shortenedDays(days: List<LocalDate>, formats: LocaleFormats, strings: Strings): List<String> {
    if (days.isEmpty()) return emptyList()
    return (days.size downTo 1).map { shown ->
        val rest = days.size - shown
        if (rest == 0) {
            writeDays(days, formats)
        } else {
            formats.list(dayNames(days.take(shown), formats) + strings.countMore(formats.quantity(rest)))
        }
    }
}

/** [days], sorted, as a list: "Mon 14 and Tue 15 Dec". Empty for none. */
internal fun writeDays(days: List<LocalDate>, formats: LocaleFormats): String =
    if (days.isEmpty()) "" else formats.list(dayNames(days, formats))

/**
 * Each of [days], sorted, as its weekday and day, with the month written once
 * for each run of days in it, in the locale's order: after the run's last day
 * where the day comes first, "Mon 14 and Tue 15 Dec", and on its first where
 * the month does, "Mon, Dec 14 and Tue, 15", "12月14日月、15日火". The year is
 * written too, once a run, when the days go into more than one.
 */
internal fun dayNames(days: List<LocalDate>, formats: LocaleFormats): List<String> {
    val monthFirst = formats.monthBeforeDay
    val years = days.map { it.year }.distinct().size > 1
    return days.mapIndexed { index, day ->
        val runStarts = index == 0 || days[index - 1].month != day.month || days[index - 1].year != day.year
        val runEnds = index == days.lastIndex || days[index + 1].month != day.month || days[index + 1].year != day.year
        val month = if (monthFirst) runStarts else runEnds
        formats.shortDay(day, month = month, year = month && years)
    }
}
