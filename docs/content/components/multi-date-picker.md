# `MultiDatePicker`

*Also on this page: `MultiDateField`.*

Several separate days, each one an alternative. A booking asks "which days suit
you?": the customer taps every day that does, and someone calls back to settle
on one.

<!--sample:MultiDatePickerBasics-->
```kotlin
val today = LocalDate(2026, 12, 11)
val full = remember { setOf(LocalDate(2026, 12, 17)) }
var suits by remember { mutableStateOf(emptySet<LocalDate>()) }

// Every day that suits; the workshop calls to settle on one of them.
MultiDatePicker(
    values = suits,
    onValuesChange = { suits = it },
    today = today,
    // Nothing past, not a Sunday, and not a day that is already full.
    isDateSelectable = { it >= today && it.dayOfWeek != DayOfWeek.SUNDAY && it !in full },
    decorationFor = { if (it in full) DayDecoration(text = "Full") else null },
    maxSelected = 5,
)
```

<!--sample:MultiDatePickerBasics-->
```svelte
<script lang="ts">
	import { dayOfWeek, isoDate, MultiDatePicker, sameDate, type LocalDate } from '@kontour-labs/ui';

	const today: LocalDate = { year: 2026, month: 12, day: 11 };
	const full: LocalDate = { year: 2026, month: 12, day: 17 };
	let suits = $state<readonly LocalDate[]>([]);
</script>

<!-- Every day that suits; the workshop calls to settle on one of them.
     Nothing past, not a Sunday, and not a day that is already full. -->
<MultiDatePicker
	bind:values={suits}
	{today}
	isDateSelectable={(date) => isoDate(date) >= isoDate(today) && dayOfWeek(date) !== 'sunday' && !sameDate(date, full)}
	decorationFor={(date) => (sameDate(date, full) ? { text: 'Full' } : null)}
	maxSelected={5}
/>
```

**A tap toggles one day.** There is no drag, as a
[`DateRangePicker`](date-range-picker.md) has: the days are not a run, and a drag
has no keyboard equivalent. Chosen days stay chosen as the weeks scroll into other
months.

**Every chosen day is its own circle**, the shape of a lone chosen day, even
beside another one. Monday and Tuesday here means either, not both, and a band
joining them would read as a two-day stay, which is what a range is for.

**Days that can't be chosen stay on screen, greyed**, as in a
[`DatePicker`](date-picker.md), so the shape of the month still reads, and a
screen reader hears that they are unavailable. A chosen day can always be
tapped to clear it, even one that has since become unselectable.

**`maxSelected`** sets the most days there can be. Once that many are chosen,
the rest stop taking taps and are greyed until one is cleared, and the line
under the weeks says why: "Up to 5 days".

**The line under the weeks says what is chosen**, "2 days chosen: Mon 14 and
Tue 15 Dec", written with the theme's formats and its string `daysChosen`. The
month is written once for each run of days in it.

Everything else is a `DatePicker`'s: the header's arrows, the today button, the
month-and-year wheels behind `chooserIcon`, the scrolling weeks, and
`decorationFor`, whose decorations keep their colours on a chosen day only
with `keepColours`.

<!--svelte-->
In Svelte `values` is a list of [plain objects](date-time.md) in any order, and what the
picker gives back is in date order. With a `name` a form is sent each day under it, as
`2026-12-14`.
<!--/svelte-->

## In a form: `MultiDateField`

For a form with no room for a month, as [`DateField`](date-field.md) is for one
day. It opens a `MultiDatePicker` in a `FieldPicker`:

<!--sample:MultiDateFieldBasics-->
```kotlin
var suits by remember { mutableStateOf(emptySet<LocalDate>()) }
var picking by remember { mutableStateOf(false) }

MultiDateField(values = suits, onClick = { picking = true }, label = "Days that suit")

// Several taps, so the picker stays open, and a phone's sheet ends in Done.
FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Days that suit", done = true) {
    MultiDatePicker(values = suits, onValuesChange = { suits = it }, today = LocalDate(2026, 12, 11))
}
```

<!--sample:MultiDateFieldBasics-->
```svelte
<script lang="ts">
	import { FieldPicker, MultiDateField, MultiDatePicker, type LocalDate } from '@kontour-labs/ui';

	let suits = $state<readonly LocalDate[]>([]);
	let picking = $state(false);
</script>

<MultiDateField values={suits} onclick={() => (picking = true)} label="Days that suit" />

<!-- Several presses, so the picker stays open, and a phone's sheet ends in Done. -->
<FieldPicker bind:visible={picking} title="Days that suit" done>
	<MultiDatePicker bind:values={suits} today={{ year: 2026, month: 12, day: 11 }} />
</FieldPicker>
```

The field writes the days as a list, and when they don't fit on its line, as
many as do and how many more: "Mon 14, Tue 15 Dec and 2 more". A screen reader
hears every day.

A tap on a day doesn't close the picker, as a `DatePicker`'s can, because
choosing several days takes several taps. Set `done` on the `FieldPicker`,
so that on a phone its sheet ends in Done. A close button would look as if it
threw the taps away. A dialog has Done either way.

---

## Accessibility

Everything on [`DatePicker`](date-picker.md) applies to the grid.

Each day says that it is selected when it is chosen, and a tap that toggles it
announces its new state. Chosen neighbours say nothing about a range, because they
aren't one.

The total isn't read inside the grid. It is in the line under the weeks, "2 days
chosen: Mon 14 and Tue 15 Dec", which a screen reader reaches after the last
week. That line is a polite live region, so it is also read after each tap. When
`maxSelected` is reached it says why on a line of its own, "Up to 5 days".

At high contrast the chosen days are `primary` fills with the enhanced scheme's
ink, and today's ring thickens with the tier. Under reduced motion a chosen
day's fill grows in without its overshoot, and the arrows, the today button and
the chooser jump to their month instead of scrolling there.

## In other languages

The days are written in the locale's own order and words, from its date
patterns: "Mon 14 and Tue 15 Dec" in British English, "Mon, Dec 14 and Tue, 15"
in American, "Mo., 14. und Di., 15. Dez." in German, "12月14日月、15日火" in
Japanese. The month is written once for each run of days in it, on the first
day where the locale puts the month first and on the last where it puts it
after, and the year joins it only when the days go into more than one.

The words around them are the theme's strings: `daysChosen`, `noDaysChosen`,
`upToDays` and `countMore` ("and 2 more"), each a plural, with "No days chosen"
apart from the count because most languages' plurals have no case for none.
