# `DateRangePicker`

Start and end, with a continuous run between them.

<!--sample:DateRangePickerBasics-->
```kotlin
var start by remember { mutableStateOf<LocalDate?>(null) }
var end by remember { mutableStateOf<LocalDate?>(null) }

// `end` arrives null on the first tap and filled on the second, so the
// caller can show a half-picked range rather than waiting for both.
DateRangePicker(
    start = start,
    end = end,
    onRangeChange = { from, to -> start = from; end = to },
    today = LocalDate(2026, 6, 12),
)
```

<!--sample:DateRangePickerBasics-->
```svelte
<script lang="ts">
	import { DateRangePicker, type LocalDate } from '@kontour-labs/ui';

	let start = $state<LocalDate | null>(null);
	let end = $state<LocalDate | null>(null);
</script>

<!-- `end` is null after the first press and there after the second, so a half-picked range can be shown. -->
<DateRangePicker bind:start bind:end today={{ year: 2026, month: 6, day: 12 }} />
```

**The first tap sets the start and clears any end, and the second sets the
end.** Tapping before the current start restarts the range there, so a range is
never backwards.

**A range can also be drawn in one gesture**, in either direction and across as
many months as it needs. From the 20th back to the 16th chooses the 16th to the
20th. The range on screen is your own throughout: `onRangeChange` hears it as
the press moves, and the band fills each day at once as the press reaches it.
Each day reached is a tick in the hand.

- **A mouse** draws one by dragging from its first day. It doesn't scroll the weeks
  by dragging, so the drag is the range.
- **A finger** scrolls the weeks when it drags up or down. To draw a range, set
  off across from the first day, which starts at once, or hold the day still for
  a quarter of a second and then drag any way. **Or press the start or the end
  of a range already there**, which picks that end up at once to move it, with
  the other end staying put: no hold, and the weeks do not scroll under it. A
  hold or a pick-up is felt with the long-press haptic as it takes, and each day
  the range's end passes with a tick.
- **Near the top or the bottom of the weeks**, they scroll under the press,
  faster the nearer it is, so a range runs on into the months either side.

**Across a week the range follows the press day by day. Down, it waits.** A
thumb often sags a few pixels below a day's middle, so the range moves to
another week only once the press is a quarter of a week past the edge of the one
it is in.

**The range stops at the last day it may have.** A press on a day
`isDateSelectable` turns down leaves the range where it was. Days between its
ends that it may not have, such as a weekend in a run of weekdays, are still in
the band, with their numbers greyed.

<!--compose-->
A pen draws a range as a mouse does.
<!--/compose-->

<!--svelte-->
In Svelte a pen is treated as a finger, because the browser scrolls with both.
<!--/svelte-->

Dragging is never the only way to reach a range, because both ends can be
tapped. See the accessibility note below.

**The weeks scroll**, six in view, as on
[`DatePicker`](date-picker.md#the-weeks-scroll), so a range across a month's end is
one band. The header's calendar glyph brings them back to today and flashes the day,
as on [`DatePicker`](date-picker.md#the-header).

**The month header opens two wheels**, as it does on
[`DatePicker`](date-picker.md#the-header), because a range six months out is a
long scroll otherwise.

<!--compose-->
Until 0.5.7 the months paged sideways, and a drag crossed into the next by the
header's arrows. See [Migrating](../migrating.md#056-to-057).
<!--/compose-->

<!--svelte-->
In Svelte `bind:start` and `bind:end` keep yours in step, and `onRangeChange` hears both.
`startName` and `endName` are what a form sends them under, as `2026-06-18`.
<!--/svelte-->

## Decorations in a range

`decorationFor` and `showDecorationLine` are a
[`DatePicker`](date-picker.md#what-the-app-has-to-say-about-a-day)'s. In the band
between the range's ends a decoration keeps its colours, so a fare in green is still
green. On the ends it takes their ink, unless it keeps its colours there too with
`keepColours`. Today's ring stays a circle inside the band.

---

## Accessibility

Everything on [`DatePicker`](date-picker.md) applies to the grid.

The range is announced through each day's own state, with no separate summary,
so a user reviewing the selection hears it by moving across the days. After its
date, the first day says the theme's string `rangeStart`, a day inside says
`inRange`, and the last says `rangeEnd`: "Range start", "In range", "Range end"
in English. A start with no end yet, or a range of one day, says it is the
start. Where the range matters as a whole, put it in the prose beside the
picker: "18 to 22 June".

`onRangeChange` fires with a null end on the first tap. Show the half-picked
range and don't wait for both, or a screen reader user gets no confirmation that
the first tap did anything.

At high contrast the range's two ends stay `primary` fills and the days between
them take the enhanced scheme's tint and label colour. The band itself gains no
edge, and today's ring thickens with the tier. The days of the months either
side are not faded there, as they are at the standard tier.

Under reduced motion the arrows, the today button and the chooser jump to their
month instead of scrolling there, and a tapped end's fill arrives without its
overshoot. A drag is left alone: the range follows the press at every setting.

Not everyone can hold a finger still to start a drag, or move a range's end
under a finger. Tapping the two ends reaches every range a drag does, and so does
choosing each from the keyboard.
