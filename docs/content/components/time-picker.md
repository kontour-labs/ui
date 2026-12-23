# `TimePicker`

**It uses wheels, not a clock dial.** In a transit app the value is almost
always being adjusted ("leave at 8:15 instead of 8:00"). A wheel gets there in
one flick, where a dial needs two precise drags.

<!--sample:TimePickerBasics-->
```kotlin
var departAt by remember { mutableStateOf(LocalTime(8, 15)) }

// Five-minute steps, because a timetable has no use for 08:17.
TimePicker(value = departAt, onValueChange = { departAt = it }, minuteStep = 5)
```

<!--sample:TimePickerBasics-->
```svelte
<script lang="ts">
	import { TimePicker, type LocalTime } from '@kontour-labs/ui';

	let departAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
</script>

<!-- Five-minute steps, because a timetable has no use for 08:17. -->
<TimePicker bind:value={departAt} minuteStep={5} />
```

On a 12-hour clock a day period appears as a third wheel. It goes before the
time where the locale writes it there, as Korean and Japanese do. That comes
from [`LocaleFormats`](locale-formats.md), not a parameter. So does what sits
between the hour and the minute (`.` in Finnish), and the digits.

`onValueChange` follows every row a wheel passes. `onValueChangeFinished` comes
once a wheel has come to rest, so put a save or a request there. A `value`
between two of `minuteStep`'s rows is put on the row after it, and reported: 9:52
by fives opens on 9:55. Past the hour's last row it is put on that one, so 9:58
opens on 9:55 too and stays in its hour.

**Now, under the wheels.** A small button scrolls the wheels to the time now,
rounded to the nearest `minuteStep`. They turn through the rows to get there, so
the reader sees where the time went, and `onValueChangeFinished` comes once they
arrive. `now` is the clock it reads, the device's own by default. Pass `null` for
no button on a picker whose time has nothing to do with the present.

<!--compose-->
The default is `TimePickerDefaults.currentTime()`.
<!--/compose-->

<!--svelte-->
In Svelte the default is `currentTime`. `value` is `{ hour, minute }`, on a 24-hour clock
whatever is shown, and with a `name` the picker sends it in a form as `08:15`.
<!--/svelte-->

**An earliest and a latest.** `earliest` keeps the wheels from being turned
before a time, and `latest` after one: *leave at* no sooner than now, *arrive
by* no sooner than now and the quickest way there. The wheels have no rows past
them, so a finger turning towards one stops there, with the same give as the end
of a wheel that does not go round.

```kotlin
// No sooner than now: the hours start at this one, and on this hour the
// minutes start at the next step.
TimePicker(
    value = leaveAt,
    onValueChange = { leaveAt = it },
    minuteStep = 5,
    earliest = TimePickerDefaults.currentTime(),
)
```

```svelte
<script lang="ts">
	import { currentTime, TimePicker } from '@kontour-labs/ui';

	// No sooner than now: the hours start at this one, and on this hour the
	// minutes start at the next step.
	const now = currentTime();
	let leaveAt = $state.raw(now);
</script>

<TimePicker bind:value={leaveAt} minuteStep={5} earliest={now} />
```

The hour wheel starts at the earliest's hour. On that hour the minute wheel
starts at the first step at or after its minute, and it opens up again once the
hour moves past it. 9:07 by fives is 9:10, and a time with seconds in it is
after its minute. A bounded wheel goes round only while it has all its rows, so
the hours stop at the bounds' hours. On a 12-hour clock they read 12 to 11. The
day period greys the half of the day the bounds do not reach, and a drag onto it
turns back.

A `value` outside the bounds is moved to the nearest one and reported. So is the
value when the bounds move past it, as an earliest of *now* does. **Now** turns
no further than the bounds. A latest before the earliest leaves only the
earliest. It doesn't throw, because a bound worked out from the clock can cross
the other.

**The wheels go round, as a clock does.** Past :59 comes :00 and past 23 comes
0, with no end to reach: 23:30 to half past midnight is one row on, not
twenty-three back. On a 12-hour clock the day period turns with the hour, so 11
PM turned on is 12 AM, as an iOS picker's does. Only the wheel goes round: the
minutes passing :00 leave the hour as it is. Turning `infinite` off gives each
wheel its ends back.

---

## Accessibility

The three wheels are named "Hour", "Minute" and "AM or PM", because a wheel with
no name announces a number and nothing about what the number is.

Each wheel reports its centred value as its state, so moving it says the new
value.

Each wheel is a stop for the keyboard, hour then minute then AM or PM, and turns
from it as a [`WheelPicker`](wheel-picker.md) does. Up and Down turn it a row,
round the end of the clock as a finger takes it. Page Up and Page Down turn it a
face, Home and End go to the first and last rows, and typing goes to a row: "45"
on the minute wheel. A screen reader can turn each one too, as an adjustable
control.

With `earliest` or `latest`, the keys and a screen reader have the wheels' rows
and no others. Home is the earliest, an arrow at a bound stays there, and the
range a screen reader adjusts starts and ends at the bounds.

Set `minuteStep` where you can. At the default of 1 the minute wheel has sixty
stops, which is sixty announcements to cross by swipe.

At high contrast the band behind each wheel's chosen row takes the tier's edge,
and the rows either side stay legible: they fade to no less than 0.6 of the ink,
where the standard tier takes them down to 0.2.

Under reduced motion the wheels still turn under the finger and settle on the
nearest row when it lets go. With `infinite` off, a tap on a row above or below the
band puts it there at once. A wheel that goes round turns to it over a short tween.

<!--compose-->
A value set from code puts the drum straight on it at every setting.
<!--/compose-->

<!--svelte-->
In Svelte a value set from code turns a wheel that goes round to its row, over the same
short tween, and puts one with ends straight on it.
<!--/svelte-->
