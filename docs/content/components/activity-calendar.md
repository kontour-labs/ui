# `ActivityCalendar`

*Also on this page: `ActivityLevels`, `ActivityCalendarColours`, `ActivityMark`.*

<!--sample:ActivityCalendarBasics-->
```kotlin
var picked by remember { mutableStateOf<LocalDate?>(null) }

// A year to today, a shade a day. Point at a day, long-press it or reach it
// with the arrow keys to see its count; tap it to pick it.
ActivityCalendar(
    activity = tripsByDay,
    end = LocalDate(2026, 6, 5),
    today = LocalDate(2026, 6, 5),
    selected = picked,
    onDayClick = { picked = it },
)
```

<!--sample:ActivityCalendarBasics-->
```svelte
<script lang="ts">
	import { ActivityCalendar, type LocalDate } from '@kontour-labs/ui';

	let picked = $state<LocalDate | null>(null);
</script>

<!--
	A year to today, a shade a day. Point at a day, press and hold it or reach it
	with the arrow keys to see its count; press it to pick it.
-->
<ActivityCalendar
	aria-label="Trips"
	activity={tripsByDay}
	end={{ year: 2026, month: 6, day: 5 }}
	today={{ year: 2026, month: 6, day: 5 }}
	selected={picked}
	onDayClick={(day) => (picked = day)}
/>
```

`ActivityCalendar` shows a year of something at a glance, like GitHub's
contribution graph. Each cell is a day, each column a week, and each cell is
shaded by how much happened that day. Month names run along the top, Mon, Wed
and Fri down the side, and a legend from "Less" to "More" sits underneath.
Turn all three off for a quiet strip of cells on a profile:

```kotlin
ActivityCalendar(
    activity = days,
    end = today,
    showMonthLabels = false,
    showWeekdayLabels = false,
    legend = ActivityLegend.None,
    colours = ActivityCalendarDefaults.colours(full = Theme.colours.info.solid),
)
```

```svelte
<ActivityCalendar
	aria-label="Trips"
	activity={days}
	end={today}
	showMonthLabels={false}
	showWeekdayLabels={false}
	legend="none"
	colours={{ full: 'info.solid' }}
/>
```

<!--svelte-->
In Svelte `activity` is an object of counts by date, `{ '2026-06-05': 4 }`, and a day left
out had nothing. The other dates are [plain objects](date-time.md).
<!--/svelte-->

**The legend** is `ActivityLegend.Steps` by default: "Less", a small square of
every shade, "More". The squares are 10dp whatever size the cells are, so the
key doesn't read as another row of days. `ActivityLegend.Gradient` draws one bar
blended through the same shades instead, for a scale that is a quantity and not
a few kinds of day. It runs from empty at the start side, so it mirrors right to
left. `ActivityLegend.None` leaves it out.

## The range

The calendar is `weeks` columns, 53 by default, so it holds every day of the
last year in whole weeks. **The last column holds `end` and stops at it**, so it
is as long as the week has been so far. `start` leaves out the days before it,
for an account a few months old. Each column starts on `firstDayOfWeek`, which
comes from the reader's locale through `formats`.

The library never reads the clock, so `end` and `today` are yours to pass. Most
screens pass the same date for both. `today` gets an inner ring.

## Shades

`levels` decides how a day's count becomes a shade:

- **Quantiles**, the default, is GitHub's rule. The days with
  any activity are split into equal-sized groups, one per shade. A busy year and
  a quiet one both use every shade, and the shades say which days were busier
  than the others, not by how much.
- **Thresholds** start each shade at a fixed count, such as 1, 3, 6 and 9. Use it
  for a count that means something on its own: ten thousand steps is a good day
  whatever the rest of the year was like.

<!--compose-->
They are `ActivityLevels.Quantiles` and `ActivityLevels.Thresholds(listOf(1, 3, 6, 9))`.
<!--/compose-->

<!--svelte-->
In Svelte `levels` is `'quantiles'` or the list of counts, `[1, 3, 6, 9]`.
<!--/svelte-->

`colours` blends four shades from `empty` to `full`. The first shade starts a little
way along, so a day with one of something is plainly not a day with none. Pass
`full` for a colour of your own, such as GitHub's green, and `levels` for more or
fewer shades. For shades that don't blend, give a list of your own, where the first
colour is "nothing".

<!--compose-->
`ActivityCalendarDefaults.colours()` makes the blend, and `ActivityCalendarColours`
takes a list.
<!--/compose-->

<!--svelte-->
In Svelte `colours` is an object with only what you change. Its `levels` is a number of
shades to blend, or the list.
<!--/svelte-->

## Size

Cells fit the width available, between 20dp and 28dp, **so every day is a target
of at least 24dp with its gap**, the least WCAG asks of something to pick. A
width that would need smaller cells scrolls sideways instead, and opens on the
most recent week. A year on a phone shows its last three months or so, and
scrolls back through the rest.

`cellSize` fixes the size. Make it smaller for an overview that has to fit a
year and is not for picking from. `cellGap` and `cellShape` set the spacing and
the corners. The default shape is a small squircle, the library's own corner.
Pass the theme's `pill` shape for dots.

## Marks

<!--sample:ActivityCalendarMarks-->
```kotlin
val holiday = Theme.colours.warning.solid
// A mark draws on a day as well as its shade — a folded corner, an icon, a
// count spelled out — and says in words what it means, for the tooltip and
// the screen reader, which cannot see a corner. A day can have several.
ActivityCalendar(
    activity = tripsByDay,
    end = LocalDate(2026, 6, 5),
    marksFor = { date, count ->
        listOfNotNull(
            ActivityMark(corner = holiday, description = "Public holiday").takeIf { date in publicHolidays },
            flights[date]?.let { ActivityMark(icon = Tabler.Outline.Plane, description = it) },
            ActivityMark(text = "$count").takeIf { count >= 10 },
        )
    },
)
```

<!--sample:ActivityCalendarMarks-->
```svelte
<script lang="ts">
	import { ActivityCalendar, type ActivityMark, type LocalDate } from '@kontour-labs/ui';
	import { IconPlane } from '@tabler/icons-svelte-runes';

	const pad = (it: number) => String(it).padStart(2, '0');

	function marksFor({ year, month, day }: LocalDate, count: number) {
		const date = `${year}-${pad(month)}-${pad(day)}`;
		const marks: ActivityMark[] = [];
		if (publicHolidays.includes(date)) marks.push({ corner: 'warning.solid', description: 'Public holiday' });
		if (flights[date]) marks.push({ icon: IconPlane, description: flights[date] });
		if (count >= 10) marks.push({ text: `${count}` });
		return marks;
	}
</script>

<!--
	A mark draws on a day as well as its shade: a folded corner, an icon, a count
	spelled out. It says in words what it means, for the tooltip and the screen
	reader, which can't see a corner. A day can have several.
-->
<ActivityCalendar aria-label="Trips" activity={tripsByDay} end={{ year: 2026, month: 6, day: 5 }} {marksFor} />
```

`marksFor` draws on a day as well as its shade. An `ActivityMark` can have any
of these, together:

- **`corner`**: a dog-ear, the cell's top end corner folded over in a colour. For
  a kind of day: a holiday, a payday.
- **`icon`** or **`text`**: a glyph, or a few characters written small, in the
  middle of the cell, in whichever of light and dark reads on it. For one
  particular day: a flight, a count too big to leave to a shade.
- **`dot`** and **`outline`**: a dot under the middle, a ring inside the edge.
- **`fill`**: the cell's colour in place of its shade.

**A day can have several marks.** `marksFor` returns a list, so a payday that is
also a public holiday is two marks, not a third kind of mark that means both.
They share the cell:

| Part | With more than one |
|---|---|
| `corner` | Each folds a different corner: top end, then top start, bottom end, bottom start |
| `dot` | In a row under the middle, smaller the more there are, up to four |
| `icon` | Two side by side, a little smaller; three or more, the first and how many more ("+2") |
| `text` | The first, and only on a day with no icon |
| `outline` | A second ring inside the first |
| `fill` | The first |

**Say what a mark means in `description`**, because a corner or an icon is
drawn, not announced. It follows the day's count in the tooltip and in its
week's words for a screen reader: "4 activities on Friday, 5 June 2026. Public
holiday". Several are joined as a list in the reader's language: "Public holiday
and Ferry to Rottnest".

The marks are drawn in the same pass as the shades, so a year of them costs no
more than a year without.

## Picking and reading a day

With `onDayClick`, tapping a day picks it, and `selected` draws a ring round the
picked day. Every day can show its count in a tooltip, however it is reached:

| Input | Shows the count | Picks |
|---|---|---|
| Mouse | Resting on a cell, then from cell to cell as it moves | A click |
| Touch | A long press, then from day to day as the finger slides | A tap, or lifting after a slide |
| Keyboard | The cursor's day | Enter or Space |

**On touch, a long press slides.** The tooltip follows the finger a day at a
time, with a tick for each, and lifting picks the day under it, so a finger
does not have to land exactly on a cell to pick it. Slide off the grid before
lifting to pick nothing.

On the keyboard a calendar with `onDayClick` is one stop in the Tab order. Up and
Down move a day, Left and Right a week (mirrored right to left), and Home and End go
to the first and last day. The cursor scrolls itself into view. `describe` says what
a day's count means, in its tooltip and to a screen reader. By default it is "3
activities on Friday, 5 June 2026", from the theme's strings.

## Not a `CalendarMonth`

`CalendarMonth` is a month for choosing a date, with big targets and one month
at a time. This calendar is a year for reading: small cells, a lot of days at
once, and a pattern you see before you look at any single day. Picking a day
here is for showing that day's detail somewhere else.

---

**A cell is a rounded square no rounder than the theme's `extraSmall`**, so a
square theme's cells are square.

<!--compose-->
`ActivityCalendarDefaults.CellShape` reads the theme, so it can only be read in a
composable.
<!--/compose-->

## Accessibility

<!--compose-->
**A screen reader moves through the calendar a week at a time.** Each week is
one node, named by the day it starts ("Week of 1 Jun 2026"), followed by what
happened on each day that had anything. A quiet week says so once. A node per
day would be 371 stops to swipe through a year.

The weeks are read in the order they happened, whichever side the grid starts
on. A week holding the picked day announces as selected. When the calendar has
`onDayClick`, each week carries an action per day to pick it.
<!--/compose-->

<!--svelte-->
In Svelte a calendar with `onDayClick` is a `grid`. Each week is a row named by the day it
starts ("Week of 1 Jun 2026"), and each day a cell that says its count and its date. The
picked day is announced as selected and today as the current date. Tab stops at one day
and the arrow keys go to the others, so a year is not 371 stops.

Without `onDayClick` there is nothing to press, so it is a list with an item for each
week: the week, and then each day that had anything. The arrow keys do nothing there, and
where the weeks scroll, Tab stops at them so that the keyboard can scroll them.

Give it an `aria-label` that says what is counted, such as "Trips".
<!--/svelte-->

The shades are never the only way to read a count. The tooltip and the
announcement both say it in words, so a reader who can't tell the shades apart still
gets every number. The legend is hidden from screen readers for the same
reason: it explains the colours, and the words don't need it.

The month and weekday names come from the theme's formats, in the reader's language.
"Less", "More", the day's count and "Week of" come from the theme's strings and
can be translated. The count takes its plural form from the reader's language
too.

At high contrast every day's cell, and every swatch in the legend or its blended
bar, takes the tier's edge, so an empty day and the lightest shade are still
visible squares. The rings for today, the hovered day, the picked day, the
keyboard's focus and a mark are all drawn from the theme's sizing, and thicken with the
tier. The scrolling weeks do not fade at the edges.

Under reduced motion the keyboard's cursor brings its day into view at once
instead of scrolling to it, and the tooltip fades in over its day instead of
growing out of it. Sliding after a long press follows the finger at every
setting.
