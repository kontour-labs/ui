# `DatePicker`

Single date, on weeks that scroll.

<!--sample:DatePickerBasics-->
```kotlin
var travelDate by remember { mutableStateOf<LocalDate?>(null) }

DatePicker(
    value = travelDate,
    onValueChange = { travelDate = it },
    today = LocalDate(2026, 6, 12),
    // Timetables do not go back, so neither does the picker.
    isDateSelectable = { it >= LocalDate(2026, 6, 12) },
)
```

**It stops widening at `CalendarMonthDefaults.MaxWidth`**, a phone's 308dp, with
weeks a little shorter than its days are wide. A wider picker would be larger
but no more legible. Given more room, as with `fillMaxWidth` in a desktop
window, it sits in the middle, its header and its weeks the same width. Give it
less width if you want it narrower.

Until 0.5.7 a `fillMaxWidth` or a `width` stretched the header across all of it
while the weeks stopped at the cap.

### The header

**The arrows either side are there by default.** They are the library's own
chevrons, back and on in the reading direction, so a right-to-left layout swaps
their ends and they still point the way they go. Each scrolls the weeks a month,
to that month's first week. `previousIcon` and `nextIcon` take an app's own
glyphs to match its set, and null leaves a button out.

**The month and year sit in the middle of the calendar**, over the middle of the
grid. The two sides of the header are not the same width, because the end has
the today button as well as the next month's. Where a narrow screen has no room
to centre the title, it moves toward the previous-month arrow just far enough to
clear the buttons, and is never cut short.

**Tapping the month and year opens two wheels**, the same drums
[`TimePicker`](time-picker.md) is made of, and turning one jumps the calendar.
Scrolling a week at a time is right for "next week", but a birthday is hundreds
of weeks away.

```kotlin
DatePicker(
    value = birthday,
    onValueChange = { birthday = it },
    today = today,
    chooserIcon = Tabler.Outline.ChevronDown,
)
```

**`chooserIcon` turns the wheels on**, as well as being the glyph. Pass one and
the header becomes a `Role.Button` with a focus ring and a press state. Leave it
out and the header is only a title. Unlike the arrows it is off by default,
because a popover needs an `OverlayHost` and throws without one, and calendars
are used in tests, previews and pages that have none.

The wheels drive the calendar live, so the weeks behind the popover are already
on the month the drum is showing. They are jumped to, not scrolled through,
while the wheels are up.

**The year drum reaches 120 years either side of wherever the calendar
started.** That point is fixed: a range that followed the visible year would
shift the list under the finger as it moved. It widens if you go outside it, so
the drum always has a row for the month on screen.

A jump is navigation, not selection. Landing on a month whose days are all
outside `isDateSelectable` shows weeks of disabled days.

**A button with a calendar glyph goes back to today.** The header has it
whenever `today` is known. Pressing it brings the calendar to today's month if
it is somewhere else, and then flashes today's date: a colour from the theme
pulses in and out of the day's circle, twice. So it always does something, even
on a month where today is easy to miss. The flash stays inside the circle, so on
a range picker it does not spill into the band when today is in the range.

The library draws that glyph itself, so the button is there with nothing
supplied. `todayIcon` swaps in an app's own to match its icon set, and
`todayIcon = null` leaves it out. The same goes for
[`DateRangePicker`](date-range-picker.md). A
[`CalendarMonth`](calendar-month.md) on its own has no header: the month it
shows is the caller's to change.

### The weeks scroll

**The weeks scroll up and down, six in view, and settle with a week at the
top**, as the [`EventCalendar`](event-calendar.md)'s month does. Every week is
the same height and a day is under its weekday all the way down. The month with
the most of the screen is the one in the header, read out when it changes. The
days of the months either side of it are drawn fainter (not at the high-contrast
tier, where a fainter day would not reach its contrast).

A finger's drag scrolls them and settles on a week. A wheel or a trackpad
scrolls them and stops where it stops. The arrows, the today button, the
chooser's wheels and a `jumpTo` from your code scroll to the month's first week.

A month more than half a year away slides in a screen's height, as the event
calendar's does, so today pressed years away is there as soon as the next month
would be. While the chooser's wheels are turning, and under reduced motion, a
month is jumped to.

**The weeks scroll before the page round them does**, as any list in a
scrolling page does, so a drag that starts on the weeks moves the weeks. Drag
the header, or anything outside the picker, to scroll the page.

It paged sideways a month at a time until 0.5.7. See
[Migrating](../migrating.md#056-to-057).

### What the app has to say about a day

**`decorationFor` gives a day a [`DayDecoration`](calendar-month.md)**: dots
under it, a few characters and an icon, a colour of its own. Use it for a fare
under each day, a trip already booked, a public holiday. Return null for a day
with nothing to say.

<!--sample:DatePickerDecorated-->
```kotlin
var travelDate by remember { mutableStateOf<LocalDate?>(null) }
val fares = remember { mapOf(LocalDate(2026, 6, 15) to 42.0, LocalDate(2026, 6, 16) to 38.0) }
val holidays = remember { setOf(LocalDate(2026, 6, 8)) }
val booked = remember { setOf(LocalDate(2026, 6, 16)) }
val formats = Theme.formats
val cheap = Theme.colours.success.solid
val holiday = Theme.colours.warning.container
val trip = Theme.colours.info.solid

DatePicker(
    value = travelDate,
    onValueChange = { travelDate = it },
    today = LocalDate(2026, 6, 12),
    decorationFor = { day ->
        val fare = fares[day]
        if (fare == null && day !in holidays && day !in booked) {
            null
        } else {
            DayDecoration(
                // The fare under the day, the cheapest in green, and said in
                // words after the date.
                text = fare?.let { formats.currency(it, "AUD") },
                textColour = if (fare != null && fare < 40.0) cheap else Color.Unspecified,
                // A dot for a trip already booked.
                dots = if (day in booked) listOf(trip) else emptyList(),
                // A public holiday in a colour of its own; the chosen day is
                // drawn over it.
                containerColour = if (day in holidays) holiday else Color.Unspecified,
                // Green and blue on the chosen day too, not its ink.
                keepColours = true,
            )
        }
    },
)
```

| Field | What it draws |
|---|---|
| `dots` | A dot under the day for each colour, up to three: one per calendar the day is busy in |
| `text`, `textColour` | Four or five characters under the number, in their colour or the day's muted ink |
| `icon`, `iconColour` | A small glyph on the same line, before the text |
| `containerColour` | The day's circle filled with it, and its number in the ink that reads on it |
| `keepColours` | Every colour kept, on a chosen day and a day that cannot be chosen too |
| `contentDescription` | What a screen reader says after the date, where the text says less than words would: "$42" as "42 dollars" |

**On a chosen day, and on a range's ends, a decoration takes the fill's ink**,
as the number does, so it reads on the fill. In the band between them it keeps
its colours. A day that cannot be chosen greys it. The chosen day and the range
are drawn over the day's own colour, so a fortnight across a holiday still reads
as one range.

`keepColours = true` keeps the colours everywhere. On a chosen day each dot is
ringed and the line sits on a patch of the page's own ground, so a green fare is
still green on the near-black fill. A day's own colour is a ring inside the
fill, or a circle on the band of a range.

**Given decorations, every week is a line taller**, in every month, so the
picker does not change height between a month with fares and one without. The
numbers stay where they were. A picker that only draws dots says
`showDecorationLine = false` and keeps its weeks as they were; text and icons
are then not drawn. `DateRangePicker`, `DateTimePicker` and `CalendarMonth` take
the same two.

### It needs its whole month

**Every month is six weeks tall**, with blank weeks at the end of a shorter one.
Months are four, five or six weeks, and a picker as tall as each would change
height with the month and move a scrolling page. A
[`CalendarMonth`](calendar-month.md) on its own is still as tall as its weeks.

So it has nowhere to put its sixth row in a window shorter than about 400dp, and
a phone turned sideways is 360. **Put it somewhere that scrolls.**

---

## Accessibility

The month header is a polite live region, so a change of month is announced. The
arrows carry "Previous month" and "Next month".

It is also a `Role.Button` labelled "Choose month and year", which is the
keyboard and screen-reader route to the wheels. The wheels inside are
`WheelPicker`s, each in a box named "Month" and "Year".

The grid itself is [`CalendarMonth`](calendar-month.md). Each day is a
`selectable` node with `Role.Button` and
`stateDescription = formats.dateFull(date)` ("Thursday 18 June 2026"), set on
the node that is pressed.

`isDateSelectable` disables a day and doesn't hide it, so the shape of the month
stays readable and an unavailable date is announced as unavailable.

At high contrast the previous, next and today buttons, and the month title when
it opens the chooser, gain the edge every ghost button takes at this tier. The
grid draws today's ring and the focus ring thicker. The wheels take the tier as
[`WheelPicker`](wheel-picker.md) does.

Under reduced motion a new month fades in where the old one was rather than
sliding a third of the calendar's width, and the chooser fades in place rather
than scaling up. A swipe leaves the months where they are, and a swipe past the
line fades the next one in, as the arrows do. The today button's flash pulses a colour in the day at
every setting, which is not movement.
