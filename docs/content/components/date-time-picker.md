# `DateTimePicker`

**A [`DatePicker`](date-picker.md) and a [`TimePicker`](time-picker.md), as one
value.** It has the scrolling weeks with their header, chooser and marks, and
the hour and minute wheels on the reader's own clock. Each is as it is on its
own, except for the wheels' width. A day tapped keeps the time, and a wheel
turned keeps the day.

<!--sample:DateTimePickerBasics-->
```kotlin
var leaveAt by remember { mutableStateOf(LocalDateTime(LocalDate(2026, 6, 12), LocalTime(8, 15))) }

// One value, a day and a time: a day tapped keeps the time, and a wheel
// turned keeps the day.
DateTimePicker(
    value = leaveAt,
    onValueChange = { leaveAt = it },
    today = LocalDate(2026, 6, 12),
    isDateSelectable = { it >= LocalDate(2026, 6, 12) },
    minuteStep = 5,
)
```

<!--sample:DateTimePickerBasics-->
```svelte
<script lang="ts">
	import { compareDates, DateTimePicker, type LocalDateTime } from '@kontour-labs/ui';

	const today = { year: 2026, month: 6, day: 12 };
	let leaveAt = $state.raw<LocalDateTime>({ ...today, hour: 8, minute: 15 });
</script>

<!-- One value, a day and a time: a day pressed keeps the time, and a wheel turned keeps the day. -->
<DateTimePicker bind:value={leaveAt} {today} isDateSelectable={(date) => compareDates(date, today) >= 0} minuteStep={5} />
```

The calendar's parameters (`today`, `isDateSelectable`, `decorationFor`, the
icons, `navigation` and `firstDayOfWeek`) mean what they mean on the
`DatePicker`, and `minuteStep` and `infinite` what they mean on the
`TimePicker`. The clock, 12-hour or 24, comes from
[`LocaleFormats`](locale-formats.md) as the time picker's does.

**An earliest and a latest**, as dates and times: `earliest` and `latest`. Days
outside them cannot be chosen, like the days `isDateSelectable` refuses. On the
bound's own day the wheels stop at its time, as a `TimePicker`'s do at its
`earliest` and `latest`. On the days between they are whole. A day tapped with a
time before the earliest moves the time forward to it, and a value outside the
bounds is moved to the nearest one.

```kotlin
// Leave no sooner than now: earlier days are refused, and today the wheels
// start at the next five minutes.
DateTimePicker(
    value = leaveAt,
    onValueChange = { leaveAt = it },
    minuteStep = 5,
    earliest = DateTimePickerDefaults.currentDateTime(),
)
```

```svelte
<script lang="ts">
	import { currentDateTime, DateTimePicker } from '@kontour-labs/ui';

	// Leave no sooner than now: earlier days are refused, and today the wheels
	// start at the next five minutes.
	const now = currentDateTime();
	let leaveAt = $state.raw(now);
</script>

<DateTimePicker bind:value={leaveAt} minuteStep={5} earliest={now} />
```

<!--svelte-->
In Svelte `value` is a [plain object](date-time.md) with the date and the time in it. With
a `name` the picker sends it in a form as `2026-06-18T08:15`.
<!--/svelte-->

The hour and minute wheels go round, as the time picker's do, unless
`infinite` is off. The day stays as it is when the hours pass midnight, because
a wheel that moved it would scroll the calendar while the reader was using the
wheels.

**Now** is under the wheels, as on the time picker, both beside the calendar and
in the popover described below. The wheels scroll to the time now, and the day
becomes today, the calendar scrolling to it, or tomorrow when the time rounds past
midnight. Where `isDateSelectable` refuses tomorrow, the wheels stop at the last
step of today instead: 23:55 by fives. `now` is the function it reads, the
device's own clock by default, and `null` hides the button.

<!--compose-->
The default is `DateTimePickerDefaults.currentDateTime()`.
<!--/compose-->

<!--svelte-->
In Svelte the default is `currentDateTime`.
<!--/svelte-->

**Each change, and then the settled one.** `onValueChange` hears every change: a
day tapped, and each row a wheel turns past. `onValueChangeFinished` hears a
change once it has settled, so put a save or a request there. A day settles as
soon as it is tapped, and a wheel once it comes to rest.

**Side by side, or the calendar with a row for the time.** The two sit next to
each other, centred together, wherever the calendar at 40dp a day, a small gap
and the wheels fit across. The calendar takes whatever is left, up to its
widest. The wheels are measured, so the room needed depends on the clock and the
type size:

| Clock | Side by side from, default type | From, larger type (1.3×) | Narrower |
| --- | --- | --- | --- |
| 24-hour | 390dp | 406dp | Calendar, and a time row under it |
| 12-hour, with am/pm | 453dp | 476dp | Calendar, and a time row under it |

So given a large phone's whole width, 393dp and up, a 24-hour clock shows the
wheels beside the calendar. Narrower, as on any phone with a 12-hour clock, it
is laid out as an iOS inline picker is. The calendar is across the width, up to
its widest. Under it is one row, with **Time** at its start and the chosen time
in a pill at its end, lined up with the calendar's edges. The row is one control
high, about 44dp, so the date and the time both show at once at any width the
calendar does.

Pressing the pill opens the same wheels, with **Now**, in a small popover
anchored to it, and tints the pill while they are open. They set the time as
they turn, as beside the calendar, and a tap outside, back or Escape puts them
away. The popover is a [`Popover`](popover.md), so it needs an
[`OverlayHost`](overlay-host.md) to open into, as a menu does. It scales from
its pill as it fades, and under reduced motion it only fades.

<!--svelte-->
In Svelte, with no `OverlayHost` the row still says the time, and pressing it does nothing.
What the server draws is arranged by the same widths, so the picker doesn't change as the
page loads.
<!--/svelte-->

Only the width the picker is given decides, never its height, so nothing changes
arrangement as a page scrolls or a sheet is dragged. The calendar keeps its
month through a change of arrangement. The wheels never go under the calendar,
because that takes up too much height. The picker still needs its whole month,
so put it somewhere that scrolls, as a date picker does.

The wheels here are as wide as their widest number, with the same room either
side as the day period's wheel has. They are not the time picker's 72dp, so that
the two fit side by side on a phone.

`isDateSelectable` turns days away, not times. It won't refuse a time earlier
today than now: only the caller knows whether now is the floor.

---

## Accessibility

It reads as the two pickers do. The month header is a live region that announces
each month scrolled to. Each day says its full date and whether it can be chosen.
The wheels are named "Hour", "Minute" and, on a 12-hour clock, "AM or PM", each
reporting its centred value as its state.

Where the time is a row under the calendar, its pill is a button that says "Time"
and then the time ("Time, 8:15 pm, button") and can be expanded and collapsed.
Opened from the keyboard, the focus goes to the hour wheel in the popover, which the
arrows and typing turn as a [`TimePicker`](time-picker.md)'s do. When it closes the
focus comes back to the pill.

Set `minuteStep` here where you can, as on the time picker: at 1 the minute
wheel has sixty stops to swipe across.

At high contrast and under reduced motion each half does what it does on its
own. See [`DatePicker`](date-picker.md#accessibility) and
[`TimePicker`](time-picker.md#accessibility).
