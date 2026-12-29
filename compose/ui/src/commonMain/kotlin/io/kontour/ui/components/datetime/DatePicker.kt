package io.kontour.ui.components.datetime

import io.kontour.ui.theme.clipProxy
import io.kontour.ui.a11y.optionalBorder
import io.kontour.ui.a11y.contrastEdge
import io.kontour.ui.motion.sizeSpec
import io.kontour.ui.locale.DateOrder
import io.kontour.ui.locale.DateStyle
import io.kontour.ui.locale.LocaleFormats
import io.kontour.ui.locale.DateTimeConventions
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.foundation.Icon
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.DragClaim
import io.kontour.ui.interaction.FeedbackIntent
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.interaction.rememberDetentTicker
import io.kontour.ui.motion.enterOrFade
import io.kontour.ui.motion.exitOrFade
import io.kontour.ui.overlay.Popover
import io.kontour.ui.theme.Theme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/** What [DatePicker] and [DateRangePicker] take by default. */
object DatePickerDefaults {
    /**
     * Today, in the device's own time zone: the month a picker opens on when
     * neither a value nor `today` says otherwise. It was a fixed 1 January 2026,
     * which was this month once and then quietly became a calendar opening on
     * the past.
     */
    fun currentDate(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
}

/**
 * [start] at the start, [end] at the end, and [middle] centred on the whole row
 * — not on the room left between them.
 *
 * Where centring would run it under the wider side, it moves toward the
 * narrower one just far enough to clear it: on a phone, the month, the year and
 * the chooser's chevron do not fit centred between a previous button on one side
 * and the today and next buttons on the other, and the chevron was cut off.
 * Only when even the whole gap is too small is the middle narrowed to it.
 */
@Composable
private fun CentredBetween(
    modifier: Modifier,
    start: @Composable () -> Unit,
    middle: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    Layout(contents = listOf(start, middle, end), modifier = modifier) { (starts, middles, ends), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val atStart = starts.map { it.measure(loose) }
        val atEnd = ends.map { it.measure(loose) }
        val startWidth = atStart.sumOf { it.width }
        val endWidth = atEnd.sumOf { it.width }
        val gap = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - startWidth - endWidth).coerceAtLeast(0)
        } else {
            Constraints.Infinity
        }
        val inMiddle = middles.map { it.measure(loose.copy(maxWidth = gap)) }
        val middleWidth = inMiddle.sumOf { it.width }
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            maxOf(startWidth, endWidth) * 2 + middleWidth
        }
        val all = atStart + inMiddle + atEnd
        val height = (all.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            var x = 0
            atStart.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
            x = ((width - middleWidth) / 2).coerceIn(startWidth, maxOf(startWidth, width - endWidth - middleWidth))
            inMiddle.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
            x = width - endWidth
            atEnd.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
        }
    }
}

/**
 * How far today's cell is flashed, 0 to 1, from the picker it is in; null in a
 * month with no today button over it. Read in the cell's draw pass, so a flash is
 * a redraw of one cell and nothing else.
 */
internal val LocalTodayFlash = staticCompositionLocalOf<(() -> Float)?> { null }

/**
 * Each pulse of the flash coming in, and going out: in quickly, out a little
 * slower, and the two close together — a blink-blink rather than two separate
 * glows, which is how the slower first version read.
 */
private const val TodayFlashInMillis: Int = 90
private const val TodayFlashOutMillis: Int = 170

/** How many times today pulses: a single one was easy to miss. */
private const val TodayFlashPulses: Int = 2

/**
 * Today pointed at: a colour from the theme pulsed in and out of today's
 * circle twice, by whatever calendar has a way back to today — the date
 * picker's button, the event calendar's. Read through [LocalTodayFlash] in a
 * cell's draw pass, so a flash redraws one cell and recomposes nothing.
 */
@Stable
internal class TodayFlash(private val scope: CoroutineScope) {
    private val amount = Animatable(0f)

    /** How far today is flashed, 0 to 1. */
    fun value(): Float = amount.value

    /** Pulses today, [after] a wait — the time the weeks take to scroll there. */
    fun flash(after: Duration = Duration.ZERO) {
        scope.launch {
            if (after.isPositive()) delay(after)
            amount.snapTo(0f)
            // Twice: once to catch the eye, once to hold it there.
            repeat(TodayFlashPulses) {
                amount.animateTo(1f, tween(TodayFlashInMillis))
                amount.animateTo(0f, tween(TodayFlashOutMillis))
            }
        }
    }
}

/** A [TodayFlash] for this composition. */
@Composable
internal fun rememberTodayFlash(): TodayFlash {
    val scope = rememberCoroutineScope()
    return remember(scope) { TodayFlash(scope) }
}

/** How far a swipe has to go to page, as a share of the calendar's width: the event calendar's paging. */
internal const val SwipeCommitShare: Float = 1f / 3f

/** How fast a swipe has to be moving, when let go, to page however short it was. */
internal val MonthFlick = 400.dp

/**
 * Remembers which month a picker is showing, surviving configuration change.
 *
 * Hoisted rather than internal so a caller can jump the calendar — to the month
 * of a search result, say — without the picker owning navigation it cannot see
 * the reason for.
 */
@Stable
class CalendarNavigationState internal constructor(initialDate: LocalDate) {
    var visibleMonth: LocalDate by mutableStateOf(LocalDate(initialDate.year, initialDate.month, 1))
        internal set

    /**
     * Steps forward or back by whole months.
     *
     * @param months How many months to move by. Negative goes back.
     */
    fun step(months: Int) {
        visibleMonth = if (months >= 0) {
            visibleMonth.plus(months, DateTimeUnit.MONTH)
        } else {
            visibleMonth.minus(-months, DateTimeUnit.MONTH)
        }
    }

    /**
     * Goes to the month [date] is in, its first week at the top. The month
     * already on show too, which may have been scrolled until [date] was off
     * the screen with the month still in the header.
     *
     * @param date Any day in the month to go to.
     */
    fun jumpTo(date: LocalDate) {
        visibleMonth = LocalDate(date.year, date.month, 1)
        asked++
    }

    /** Counts what [jumpTo] has been asked for, as asking for the month on show changes nothing else. */
    internal var asked: Int by mutableIntStateOf(0)
        private set

    /** Whether the weeks are at the top of [visibleMonth], from whoever scrolls them. */
    internal var atMonth: () -> Boolean = { true }
}

/**
 * Remembers a [CalendarNavigationState] opening on the month of [initialDate],
 * kept across configuration change.
 *
 * @param initialDate Any day in the month to open on.
 */
@Composable
fun rememberCalendarNavigationState(initialDate: LocalDate): CalendarNavigationState =
    rememberSaveable(initialDate, saver = CalendarNavigationSaver) { CalendarNavigationState(initialDate) }

/**
 * The month on show, as its first day's epoch day.
 *
 * The month, not [rememberCalendarNavigationState]'s argument: what was saved
 * was the initial date, its own key, so a calendar paged on two months and
 * turned sideways, or scrolled out of a list and back, opened on the month it
 * started on again.
 */
private val CalendarNavigationSaver = Saver<CalendarNavigationState, Long>(
    save = { it.visibleMonth.toEpochDays() },
    restore = { CalendarNavigationState(LocalDate.fromEpochDays(it)) },
)

/**
 * Picks a single date.
 *
 * ```
 * DatePicker(
 *     value = departureDate,
 *     onValueChange = viewModel::setDepartureDate,
 *     today = today,
 *     isDateSelectable = { it >= today },
 * )
 * ```
 *
 * Its weeks scroll up and down, six in view, settling with a week at the top,
 * as the event calendar's month does: the month with most of the screen is the
 * one in the header, and the days of the months either side of it are fainter.
 * The header's arrows scroll a month either way, its today button to today, and
 * its title, given a [chooserIcon], opens two wheels for any month and year.
 * The header is a live region, so a new month is announced rather than leaving
 * a screen-reader user to work out that the weeks moved.
 *
 * It paged sideways a month at a time until 0.5.7, and its weeks scroll now: see
 * Migrating for what that changes.
 *
 * ### It is its weeks tall
 *
 * Six weeks and a header, about 400dp at the default type size, and a phone
 * turned sideways is 360. **Put it somewhere that scrolls.** `Dialog` does, and
 * so does a page that scrolls; a fixed-height box shorter than the picker cuts
 * off its last weeks. Its weeks scroll before the page round it does, as any
 * list in a scrolling page does, so a drag on them moves them and not the page.
 */
@Composable
fun DatePicker(
    /** The day chosen, or null for none yet. */
    value: LocalDate?,
    /** Called with the day when one is chosen. */
    onValueChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether a day can be chosen. Disabled, every day is drawn the way an
     * unselectable one is; the weeks still scroll, so the calendar can be read.
     */
    enabled: Boolean = true,
    /**
     * The day ringed as today, and the one the button back to today goes to.
     * Null rings none.
     */
    today: LocalDate? = null,
    /** Whether a day can be chosen. One that can't is drawn fainter. */
    isDateSelectable: (LocalDate) -> Boolean = { true },
    /**
     * What to draw on a day besides its number: dots under it, a few
     * characters and an icon — a fare, a count — and a colour of its own, each
     * of which can keep its colour on the chosen day. See [DayDecoration].
     */
    decorationFor: ((LocalDate) -> DayDecoration?)? = null,
    /**
     * A line under the numbers for decorations' text and icons, every week a
     * line taller. On
     * whenever there are decorations; off for a picker that only draws dots.
     */
    showDecorationLine: Boolean = decorationFor != null,
    /**
     * The glyphs on the buttons either side of the month, back and on.
     *
     * **There by default**, as the chevrons the library draws for itself, back
     * and forward in the reading direction, so they swap ends in a
     * right-to-left layout and still point the way they go. They were the
     * caller's to supply, and a picker given none had no buttons: it paged by a
     * swipe nobody could see, and on a desktop with a mouse not at all. A
     * month grid with no way to the next month is the kind of picker
     * `SystemIcons` exists to prevent — *"there's no left/right buttons"*, of
     * one in a dialog.
     * Pass an app's own to match its set, or null to leave a button out.
     */
    previousIcon: ImageVector? = Theme.icons.chevronBack,
    /** The arrow on a month, or null for no arrow. */
    nextIcon: ImageVector? = Theme.icons.chevronForward,
    /**
     * The glyph on the button that brings the calendar back to [today]'s month.
     *
     * **There by default**, as a small calendar the library draws itself — reported
     * as wanted in every calendar, and asked for as an icon rather than the word.
     * Pass an app's own to match its set, or null to leave the button out.
     *
     * Shown only while the calendar is somewhere else, and only when [today] is
     * known — which is the whole of when it has anything to do.
     */
    todayIcon: ImageVector? = Theme.icons.today,
    /**
     * Turns the month and year into a button that opens two wheels, drawn with
     * this glyph beside it.
     *
     * The glyph is what says the title is a button: on a touch screen there is
     * no hover to discover a control with, so a title that is also a button and
     * does not say so is a title nobody presses.
     *
     * **Off by default, unlike the arrows**, because null leaves the whole
     * chooser out, not only the glyph. A popover needs
     * an `OverlayHost` and throws without one, and a calendar is an inline
     * component that turns up in tests, previews and pages that have no host at
     * all — so the affordance a caller has not asked for must not be the reason
     * their picker will not render.
     */
    chooserIcon: ImageVector? = null,
    /** Which month is showing, for moving the picker from outside it. */
    navigation: CalendarNavigationState = rememberCalendarNavigationState(
        value ?: today ?: remember { DatePickerDefaults.currentDate() }
    ),
    /** How dates are written. */
    formats: LocaleFormats = Theme.formats,
    /**
     * Where the week starts.
     *
     * Monday by default, which is Australia, most of Europe and the ISO week.
     * North America starts on Sunday and a few calendars start on Saturday.
     *
     * A shortcut, not a second source of truth: it defaults from
     * [DateTimeConventions.firstDayOfWeek], which is where the answer has always
     * lived, and setting it derives a `formats` for the week arithmetic rather
     * than being consulted separately. So an app-wide choice is one field on the
     * token group and a one-off is one argument here — the same arrangement
     * `Theme.strings` and every component's own string parameter already use.
     */
    firstDayOfWeek: DayOfWeek = formats.conventions.firstDayOfWeek,
) {
    CalendarFrame(
        modifier = modifier,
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
            isDateSelectable = isDateSelectable,
            today = today,
            decorationFor = decorationFor,
            lined = showDecorationLine,
            isSelected = { it == value },
            rangePositionOf = null,
            onTap = onValueChange,
            drag = null,
        )
    }
}

/**
 * Picks a start and end date.
 *
 * Selection follows the rule users expect without being told: the first tap sets
 * the start and clears any end, the second sets the end. Tapping a date *before*
 * the current start restarts the range there rather than producing a backwards
 * one — which is what people actually mean when they do it.
 *
 * A range can also be drawn in one gesture, across as many months as it needs:
 *
 * - **With a mouse or a pen**, drag from its first day to its last.
 * - **With a finger**, which scrolls the weeks when it drags, hold the first day
 *   for a moment and then drag; or press the start or the end of a range already
 *   there, which picks it up at once to move it. A tap on one starts a new range.
 * - **Near the top or the bottom** of the weeks, they scroll under the press, so
 *   a range runs on into the months either side.
 *
 * Until 0.5.7 the months paged, and a drag crossed into the next by the header's
 * arrows pressed with another finger, or by holding the handle over an arrow in
 * the month's last day until a ring filled. See Migrating.
 *
 * @param onRangeChange Receives the range so far. The end is null while only a start
 *   has been chosen, so a caller can keep its confirm button disabled.
 */
@Composable
fun DateRangePicker(
    /** The first day, or null for none yet. */
    start: LocalDate?,
    /** The last day, or null where there is only a first so far. */
    end: LocalDate?,
    onRangeChange: (start: LocalDate, end: LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Whether a range can be chosen, by tap or by drag. Disabled, every day is
     * drawn the way an unselectable one is; the weeks still scroll.
     */
    enabled: Boolean = true,
    /**
     * The day ringed as today, and the one the button back to today goes to.
     * Null rings none.
     */
    today: LocalDate? = null,
    /** Whether a day can be chosen. One that can't is drawn fainter. */
    isDateSelectable: (LocalDate) -> Boolean = { true },
    /**
     * What to draw on a day besides its number, as a [DatePicker]'s: see
     * [DayDecoration]. In the band of the range a decoration keeps its colours;
     * on its ends, as on a chosen day, it takes their ink unless it keeps them.
     */
    decorationFor: ((LocalDate) -> DayDecoration?)? = null,
    /** See [DatePicker]. */
    showDecorationLine: Boolean = decorationFor != null,
    /** See [DatePicker]. */
    previousIcon: ImageVector? = Theme.icons.chevronBack,
    /** The arrow on a month, or null for no arrow. */
    nextIcon: ImageVector? = Theme.icons.chevronForward,
    /** See [DatePicker]. */
    todayIcon: ImageVector? = Theme.icons.today,
    /**
     * Turns the month and year into a button that opens two wheels, drawn with
     * this glyph beside it.
     *
     * The glyph is what says the title is a button: on a touch screen there is
     * no hover to discover a control with, so a title that is also a button and
     * does not say so is a title nobody presses.
     *
     * **Off by default, unlike the arrows**, because null leaves the whole
     * chooser out, not only the glyph. A popover needs
     * an `OverlayHost` and throws without one, and a calendar is an inline
     * component that turns up in tests, previews and pages that have no host at
     * all — so the affordance a caller has not asked for must not be the reason
     * their picker will not render.
     */
    chooserIcon: ImageVector? = null,
    /** Which month is showing, for moving the picker from outside it. */
    navigation: CalendarNavigationState = rememberCalendarNavigationState(
        start ?: today ?: remember { DatePickerDefaults.currentDate() }
    ),
    /** How dates are written. */
    formats: LocaleFormats = Theme.formats,
    /**
     * Where the week starts.
     *
     * Monday by default, which is Australia, most of Europe and the ISO week.
     * North America starts on Sunday and a few calendars start on Saturday.
     *
     * A shortcut, not a second source of truth: it defaults from
     * [DateTimeConventions.firstDayOfWeek], which is where the answer has always
     * lived, and setting it derives a `formats` for the week arithmetic rather
     * than being consulted separately. So an app-wide choice is one field on the
     * token group and a one-off is one argument here — the same arrangement
     * `Theme.strings` and every component's own string parameter already use.
     */
    firstDayOfWeek: DayOfWeek = formats.conventions.firstDayOfWeek,
) {
    // The range as it is drawn by a press: see `WeekDrag`. The caller's own
    // range is what is on screen throughout, reported as the press moves.
    val drag = rememberWeekDrag()
    val weekFormats = remember(formats, firstDayOfWeek) { formats.startingOn(firstDayOfWeek) }
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)
    SideEffect {
        drag.onSelect = { from, to -> onRangeChange(from, to) }
        drag.range = { currentStart to currentEnd }
    }
    CalendarFrame(
        modifier = modifier,
        navigation = navigation,
        formats = formats,
        previousIcon = previousIcon,
        nextIcon = nextIcon,
        today = today,
        todayIcon = todayIcon,
        chooserIcon = chooserIcon,
    ) {
        ScrollingWeeks(
            navigation = navigation,
            weeks = rememberWeekScroll(weekFormats, navigation.visibleMonth),
            formats = formats,
            enabled = enabled,
            isDateSelectable = isDateSelectable,
            today = today,
            decorationFor = decorationFor,
            lined = showDecorationLine,
            isSelected = { false },
            rangePositionOf = { date -> rangePosition(date, start, end) },
            onTap = { tapped ->
                when {
                    start == null || end != null -> onRangeChange(tapped, null)
                    tapped < start -> onRangeChange(tapped, null)
                    else -> onRangeChange(start, tapped)
                }
            },
            drag = drag,
        )
    }
}

internal fun rangePosition(date: LocalDate, start: LocalDate?, end: LocalDate?): RangePosition =
    when {
        start == null -> RangePosition.None
        end == null -> if (date == start) RangePosition.StartAndEnd else RangePosition.None
        date == start && date == end -> RangePosition.StartAndEnd
        date == start -> RangePosition.Start
        date == end -> RangePosition.End
        date > start && date < end -> RangePosition.Middle
        else -> RangePosition.None
    }

/**
 * The month and year, and the way back to any other one.
 *
 * A header that is also a control, which is the whole of this: scrolling a week
 * at a time is right for "next week" and hopeless for a birthday, and the two
 * wheels behind it are the same instrument `TimePicker` is made of. It drives
 * [CalendarNavigationState.jumpTo] **live** — the weeks behind the popover jump
 * as the drum turns — because a wheel that only commits on dismiss is a form
 * field, and this is a way of looking around.
 *
 * Only the trigger. The popover it opens is declared against the header's own
 * box in [CalendarFrame], for the two reasons written down there.
 *
 * **`dismissOnScroll` is left at its default**, which is worth writing down
 * because the plan for this said to turn it off: a wheel drag *is* a scroll, and
 * a popover that dismisses on one would take a single frame of the gesture and
 * vanish. Measured, it does not — a notch over the drum never reaches the scrim
 * at all, with the flag either way and with the scrim's own consumed-scroll guard
 * removed as well. The flag's remaining effect here is a scroll *outside* the
 * panel, which is the page moving under the anchor and is what the default is
 * for. Turning it off would have been a constant with nothing behind it.
 */
@Composable
private fun MonthAndYearButton(
    shown: LocalDate,
    formats: LocaleFormats,
    chooserIcon: ImageVector?,
    onOpen: () -> Unit,
) {
    val title = @Composable {
        MonthTitle(shown = shown, formats = formats)
    }

    if (chooserIcon == null) {
        title()
        return
    }

    val interactions = remember { MutableInteractionSource() }
    val shape = Theme.shapes.small

    Row(
        Modifier
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .clip(shape.clipProxy())
            // A ghost button, and edged like one at the enhanced tier.
            .optionalBorder(contrastEdge(), shape)
            .pointerCursor()
            .clickable(
                interactionSource = interactions,
                indication = kontourIndication(shape),
                role = Role.Button,
                onClickLabel = Theme.strings.chooseMonthAndYear,
                onClick = onOpen,
            )
            .padding(horizontal = Theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
    ) {
        title()
        Icon(
            imageVector = chooserIcon,
            contentDescription = null,
            tint = Theme.colours.contentMuted,
            size = Theme.sizing.iconSmall,
        )
    }
}

/**
 * The month and year over the weeks: the month most on screen, read out as a
 * polite live region when it changes, since the weeks scroll silently.
 *
 * It followed a pager until 0.5.7, each month in view as visible as its grid
 * was and as wide as the months between them, so the chooser's arrow travelled
 * with a swipe. The weeks scroll now and the month changes when one has more of
 * the screen than the last, so it is a line of text.
 */
@Composable
private fun MonthTitle(shown: LocalDate, formats: LocaleFormats) {
    val words = formats.monthAndYear(shown)
    Text(
        text = words,
        style = Theme.typography.titleMedium,
        // Two lines at most, and an ellipsis past them: at twice the type in a
        // phone's width the month and year did not fit on one beside the
        // arrows, and a line held to one dropped the year with nothing to say
        // so. Found by `LargeTypeSweepTest` on CI for 0.5.7.
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/**
 * Two drums: every month, and a run of years around the one you opened on.
 *
 * **They hold their own month and year rather than reading the calendar's**, and
 * that is the whole shape of this function. The wheels drive
 * [CalendarNavigationState.jumpTo] live, so a calendar that fed its visible
 * month back in closed a loop: every row the finger crossed changed the
 * argument, recomposed both drums, and handed the year wheel a freshly built
 * list — two hundred and forty-one boxed integers, thrown away a dozen times a
 * second, and `List` is unstable so the wheel could never skip. Seeded once and
 * then written to only by the drums themselves, none of that happens and the
 * grid still follows the finger, because [onPick] is a one-way street.
 *
 * **The range is frozen on the seed**, which is also what that buys. A range
 * derived from a *following* year would shift the list under the finger by
 * exactly as much as the finger had moved and the drum would never arrive
 * anywhere; the widening this used to need — for a calendar paged outside the
 * range while the popover was open, which cannot now happen — is gone with it. A
 * hundred and twenty years either side covers a birthday and a mortgage from the
 * same list, and takes its epoch from the app rather than from whenever this
 * file was written.
 *
 * A jump is navigation and not selection: landing on a month whose days are all
 * unselectable shows a grid of disabled days, which is the correct answer and
 * says more than refusing to go there would.
 */
@Composable
private fun MonthAndYearWheels(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
) {
    val months = remember { Month.entries }
    val formats = Theme.formats
    val from = initial.year - YearsEitherSide
    val to = initial.year + YearsEitherSide
    val years = remember(from, to) { (from..to).toList() }

    var monthRow by remember(initial) { mutableIntStateOf(initial.month.ordinal) }
    var yearRow by remember(initial) { mutableIntStateOf(initial.year - from) }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val month = @Composable {
            Drum(
                description = Theme.strings.month,
                items = months,
                row = { monthRow },
                onRowChange = { monthRow = it; onPick(LocalDate(years[yearRow], months[it], 1)) },
                label = { formats.monthName(it) },
                modifier = Modifier.weight(1f),
            )
        }
        val year = @Composable {
            Drum(
                description = Theme.strings.year,
                items = years,
                row = { yearRow },
                onRowChange = { yearRow = it; onPick(LocalDate(years[it], months[monthRow], 1)) },
                label = { formats.digits(it.toLong()) },
                modifier = Modifier.weight(1f),
            )
        }
        // In the order the reader writes a date: `June 2026`, but `2026年 6月`.
        if (formats.conventions.dateOrder == DateOrder.YearMonthDay) {
            year()
            month()
        } else {
            month()
            year()
        }
    }
}

/**
 * One of the two drums, with its row read *here* rather than where it is kept.
 *
 * `row` is a lambda for one reason: the read is what subscribes, so a read in
 * [MonthAndYearWheels] would recompose both drums every time either of them
 * turned — and turning the year wheel would rebuild the month wheel's twelve
 * rows for a value that had not changed. Read inside this function it
 * invalidates one drum. The same trick, for the same reason, as `CalendarMonth`'s
 * `lean = { … }` and `OverlayAppearance`'s `progress: () -> Float`.
 */
@Composable
private fun <T> Drum(
    description: String,
    items: List<T>,
    row: () -> Int,
    onRowChange: (Int) -> Unit,
    label: (T) -> String,
    modifier: Modifier,
) {
    Box(modifier.semantics { contentDescription = description }) {
        WheelPicker(
            items = items,
            selectedIndex = row(),
            onSelectedIndexChange = onRowChange,
            itemLabel = label,
        )
    }
}

/**
 * How far the year wheel reaches from where the calendar started.
 *
 * Both directions, because a date picker is as often a birthday as a booking and
 * the component cannot tell which it is. Two hundred and forty-one rows is a
 * `LazyColumn` and costs nothing to not look at.
 */
private const val YearsEitherSide = 120

@Composable
internal fun CalendarFrame(
    modifier: Modifier,
    navigation: CalendarNavigationState,
    formats: LocaleFormats,
    previousIcon: ImageVector?,
    nextIcon: ImageVector?,
    today: LocalDate?,
    todayIcon: ImageVector?,
    chooserIcon: ImageVector?,
    body: @Composable () -> Unit,
) {
    val motion = Theme.motion
    var chooserOpen by remember { mutableStateOf(false) }

    /**
     * Today, flashed: 0 to 1 and back when the today button is pressed.
     *
     * The button used to show only while the calendar was on another month, on
     * the grounds that on today's own month it did nothing. It is always there
     * now — reported as wanted — and so it always does something: it brings the
     * calendar to today's month if it is not there, and then it points at the day,
     * pulsing a colour from the theme in and out of it twice. Which is also the answer to
     * "where is today" on a month where the day is easy to miss. Read by the
     * today cell in its draw pass; see `LocalTodayFlash`.
     */
    val todayFlash = rememberTodayFlash()

    /**
     * The month the wheels open on, and then stop hearing about.
     *
     * Keyed on `chooserOpen` so it is read when the popover opens and is a
     * constant for as long as it stays open — which is what lets
     * `MonthAndYearWheels` *skip* while the drum it contains is turning the
     * calendar underneath it. Passing `navigation.visibleMonth` straight down
     * would recompose the wheels on every row crossed for an argument they only
     * ever read once.
     */
    val chooserSeed = remember(chooserOpen) { navigation.visibleMonth }

    Column(
        modifier
            // The header and the weeks are one width, stopping where the grid
            // does — see `CalendarMonthDefaults.MaxWidth` — and centred in
            // whatever the caller gives. Without `wrapContentWidth` a caller's
            // `fillMaxWidth` or `width` fixed the width before the cap could
            // apply, so the header ran the whole width while the days stopped at
            // the cap, its arrows far out past the weeks. Reported for 0.5.7 in
            // a range picker that *"looks like shit"*.
            .wrapContentWidth()
            .widthIn(max = CalendarMonthDefaults.MaxWidth)
            .fillMaxWidth()
    ) {
        // **The popover hangs off the header rather than off the title.**
        //
        // Two reasons, and the first is a layout bug the second would have
        // hidden. `Popover` reports its *parent's* bounds as the anchor, so
        // declaring it beside the title put a fourth child in what was then a
        // `SpaceBetween` row — zero-width, and still enough to take a share of
        // the spacing and pull the title off centre. And jumping live changes the title, "May
        // 2026" and "September 2026" are not the same width, so a popover
        // anchored to it would slide sideways while the drum turned. This box is
        // the full width of the frame and neither of those can reach it.
        Box(Modifier.fillMaxWidth()) {
            // **The month and year in the middle of the calendar**, not in the
            // middle of what is left between the buttons. Spaced between, the
            // title sat off centre as soon as the two sides were not the same
            // width — and they are not: the end has the today button as well as
            // the next month's. Reported as wanting the title centred at the top
            // of every calendar.
            //
            // **No padding of its own above or below.** It had 4dp each way, on
            // top of the slack a 36dp button already has in its 48dp target on
            // a phone, so there was 10dp of nothing over the arrows and 14dp
            // under them: *"i've found there's a bit of excessive padding around
            // date pickers"*. The buttons' height is the floor, so a header with
            // none of them is still a row and not a line of type.
            //
            // The arrows scroll the weeks a month either way since 0.5.7, as the
            // pickers stopped paging: see `ScrollingWeeks`.
            CentredBetween(
                modifier = Modifier.fillMaxWidth().heightIn(min = Theme.sizing.controlHeightSmall),
                start = {
                    if (previousIcon != null) {
                        IconButton(
                            icon = previousIcon,
                            contentDescription = Theme.strings.previousMonth,
                            onClick = {
                                navigation.step(-1)
                            },
                            size = ButtonSize.Small,
                        )
                    }
                },
                middle = {
                    MonthAndYearButton(
                        shown = navigation.visibleMonth,
                        formats = formats,
                        chooserIcon = chooserIcon,
                        onOpen = { chooserOpen = true },
                    )
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xxs),
                ) {
                    if (todayIcon != null && today != null) {
                        IconButton(
                            icon = todayIcon,
                            contentDescription = Theme.strings.returnToToday,
                            onClick = {
                                val travelling = !navigation.atMonth() || navigation.visibleMonth.let {
                                    it.year != today.year || it.month != today.month
                                }
                                navigation.jumpTo(today)
                                // Once the weeks have scrolled there, if they had to.
                                todayFlash.flash(after = if (travelling) motion.default.milliseconds else Duration.ZERO)
                            },
                            size = ButtonSize.Small,
                        )
                    }

                    if (nextIcon != null) {
                        IconButton(
                            icon = nextIcon,
                            contentDescription = Theme.strings.nextMonth,
                            onClick = {
                                navigation.step(1)
                            },
                            size = ButtonSize.Small,
                        )
                    }
                }
            }

            // **Only when the chooser is on**, which is what `chooserIcon` says.
            //
            // A `Popover` needs an `OverlayHost` and throws without one, and a
            // calendar is an inline component that anyone may draw in a test, a
            // preview or a page that has no host at all. Declaring one
            // unconditionally turned "this picker has no month chooser" into
            // "this picker does not render", which is not a trade a default is
            // allowed to make.
            if (chooserIcon != null) {
                Popover(
                    visible = chooserOpen,
                    onDismissRequest = { chooserOpen = false },
                    // A panel two wheels wide, pointing at the middle of a full-width
                    // row, is pointing at nothing in particular — which is the case
                    // `showArrow`'s own documentation names.
                    showArrow = false,
                ) {
                    MonthAndYearWheels(
                        initial = chooserSeed,
                        onPick = navigation::jumpTo,
                    )
                }
            }
        }

        CompositionLocalProvider(
            LocalTodayFlash provides { todayFlash.value() },
            LocalCalendarCuts provides chooserOpen,
        ) {
            body()
        }
    }
}

/**
 * The chosen date, shown as a tappable field.
 *
 * ```
 * var date by remember { mutableStateOf<LocalDate?>(null) }
 * var picking by remember { mutableStateOf(false) }
 *
 * DateField(value = date, onClick = { picking = true }, label = "Post date")
 *
 * FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Post date") {
 *     DatePicker(value = date, onValueChange = { date = it; picking = false })
 * }
 * ```
 *
 * The thing you put on a form, as [TimeField] is for a time: tapping it is
 * expected to open a [DatePicker] in a [FieldPicker], a sheet on a phone and a
 * dialog on anything wider, as the other fields' pickers open. Kept apart from the
 * picker so the picker never has to know how it is being presented, and so the
 * form is one tap target rather than a text field with a calendar button beside
 * it that both open the same thing.
 *
 * @param value The date chosen, or `null` for none yet, when [placeholder]
 *   is shown, as a [DatePicker] takes one.
 * @param onClick Called when the field is pressed, to open the picker.
 * @param label What is written over the field, and what a screen reader calls
 *   it.
 * @param placeholder What it says while there is no date.
 * @param supporting A line under the field, as a [TextField][io.kontour.ui.components.text.TextField]'s:
 *   what the date is for, or what it has to be.
 * @param errorMessage In place of [supporting], in the error colour, the
 *   field's edge in it too, and said with the field: *"Choose a date after
 *   today"*.
 * @param style How the date is written: `DateStyle.Medium`, "14 Mar 2026" in
 *   English, by default; `Full` adds the weekday.
 * @param formats How the date is written.
 */
@Composable
fun DateField(
    value: LocalDate?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String = Theme.strings.select,
    supporting: String? = null,
    errorMessage: String? = null,
    style: DateStyle = DateStyle.Medium,
    formats: LocaleFormats = Theme.formats,
    interactionSource: MutableInteractionSource? = null,
) {
    PickerField(
        text = value?.let { formats.date(it, style) },
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        label = label,
        interactionSource = interactionSource,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
    )
}
