# `CalendarMonth`

The reusable month grid. It has no say in how selection works.

<!--sample:CalendarMonthBasics-->
```kotlin
var selected by remember { mutableStateOf(LocalDate(2026, 6, 18)) }

// The grid on its own, with no header and no paging — for a screen that
// shows three months at once, or supplies its own navigation.
CalendarMonth(
    month = LocalDate(2026, 6, 1),
    isSelected = { it == selected },
    onSelectedChange = { selected = it },
    today = LocalDate(2026, 6, 12),
)
```

<!--sample:CalendarMonthBasics-->
```svelte
<script lang="ts">
	import { CalendarMonth, sameDate, type LocalDate } from '@kontour-labs/ui';

	let selected = $state<LocalDate>({ year: 2026, month: 6, day: 18 });
</script>

<!-- The grid on its own, with no header and no scrolling, for a page that shows three months at once, or has its own way between them. -->
<CalendarMonth
	month={{ year: 2026, month: 6, day: 1 }}
	isSelected={(date) => sameDate(date, selected)}
	onSelectedChange={(date) => (selected = date)}
	today={{ year: 2026, month: 6, day: 12 }}
/>
```

**It takes selection as predicates, not as a value.** So one grid serves single,
range and multi-select without knowing which it is in.

Range endpoints get a rounded cap and the interior stays square, so a run reads
as continuous and not as a row of separate pills.

**It is the size of a phone's calendar wherever it is.** A cell is a seventh of the
width up to 44dp, the size the type scale is right for, and the grid stops widening
there, at 308dp. In a desktop window it is the size it is on a phone, and its digits
and weekday initials stay on the type scale. A week is as tall as a day is wide, up
to 40dp, so six of them stack no taller than they need to. A chosen day is a circle
as tall as its week.

**`decorationFor` draws what the app has to say about a day** as a
[`DayDecoration`](#daydecoration): dots, a few characters and an icon, a colour of
its own. The [`DatePicker`](date-picker.md#what-the-app-has-to-say-about-a-day) page
has what each field does and how its colours sit on a chosen day and a range.

**Today's ring is a circle wherever today is**, inside a range too. A lone
chosen day is the same shape.

**Dragging a range extends one band.** Only the end the finger is moving travels,
leaning toward the finger between days. While the finger is down the grid draws the
band itself, so it runs right up to the leaning end and flows to another week when
the end snaps there. See [`DateRangePicker`](date-range-picker.md). Right to left,
the columns and the band mirror with the layout.

A drag stays within the month. For one that runs on into the next, use a
`DateRangePicker`, whose weeks scroll under it.

<!--svelte-->
In Svelte `onDragSelect` hears the day the drag began on and then the one it has reached,
so the first may be the later of the two. A finger starts a drag by setting off across, or
by holding a day for a moment, since up and down scrolls the page.
<!--/svelte-->

---

## `DayDecoration`

What a calendar draws on a day besides its number. Every field is optional:
`dots`, up to three colours; `text` and `textColour`, and `icon` and
`iconColour`, which share the line under the number; `containerColour`, the day's
own fill; `keepColours`, which keeps every colour on a chosen day and on one that
cannot be chosen; and `contentDescription`, read after the date in place of
`text`.

## Accessibility

<!--compose-->
Each day is a `selectable` node with `Role.Button` and a full-date
`stateDescription`. Both are set on the node that receives the press, not on the
decorative fill behind it.
<!--/compose-->

<!--svelte-->
In Svelte the month is a `grid` and each day a real `<button>` in it, named by its full
date, then its place in a range, then its decoration. A chosen day is announced as
selected and today as the current date. A day that can't be chosen is a disabled button.

**It is one stop for the keyboard.** The arrow keys go from day to day and week to week,
passing over days that can't be chosen, and Home and End go to the ends of the week. Enter
or Space chooses. Page Up and Page Down do nothing here, because another month is the
page's to show.
<!--/svelte-->

The grid on its own has no month header, so a screen has to supply one. Without
it a reader sees "18" with no way to tell which month they are in.

<!--svelte-->
In Svelte the grid is named by its month, "June 2026", unless you give it an `aria-label`.
<!--/svelte-->

`onDragSelect` is a gesture with no keyboard equivalent, so some users cannot
choose a range that can only be dragged. Let them tap the two end dates as well,
as [`DateRangePicker`](date-range-picker.md) does.

At high contrast today's ring and the focus ring are drawn thicker. A range's middle
days are marked by the accent tint and their label colour alone: they gain no edge
at this tier.

Under reduced motion a chosen day's fill grows in over a short tween without its
bounce, and colours fade as they do at every setting. A cap dragged across the
grid follows the finger at every setting. Changing the month is the host's job,
and a [`DatePicker`](date-picker.md) jumps to it.
