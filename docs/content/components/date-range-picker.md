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

**It follows the rule users expect without being told**: the first tap sets the
start and clears any end, the second sets the end, and tapping before the
current start *restarts* the range there rather than producing a backwards one.

**A range can also be drawn in one gesture**, in either direction — from the
20th back to the 16th chooses the 16th to the 20th — and across as many months
as it needs. The range on screen is your own throughout: `onRangeChange` hears
it as the press moves, and the band fills each day as the press reaches it, at
once rather than fading in behind it. Each day reached is a tick in the hand.

- **A mouse or a pen** draws one by dragging from its first day: neither
  scrolls the weeks by dragging, so the drag is the range.
- **A finger** scrolls the weeks when it drags up or down, so it sets off
  across from the first day, which draws a range at once, or holds the day
  still for a quarter of a second first and then drags any way. **Or it presses the
  start or the end of a range already there**, which picks that end up at once
  to move it, the other end staying put: no hold, and the weeks do not scroll
  under it. A hold or a pick-up is felt with the long-press haptic as it
  takes, and each day the range's end passes with a tick.
- **Near the top or the bottom of the weeks**, they scroll under the press,
  faster the nearer it is, so a range runs on into the months either side.

**Across a week the range follows the press day by day; down, it waits.** A
thumb sagging a few pixels below a day's middle is not a decision, so the range
moves to another week only once the press is a quarter of a week past the edge
of the one it is in.

**Over days it may not have, the range stops at the last it may**: a press on a
day `isDateSelectable` turns down leaves the range where it was. The days
between its ends it may not have, a weekend in a run of weekdays, are still in
the band, with their numbers greyed.

Dragging is never the *only* way to reach a range. Both ends can be tapped, which
is what makes the gesture safe to offer: see the accessibility note below.

**The weeks scroll**, six in view, as on [`DatePicker`](date-picker.md#the-weeks-scroll),
so a range across a month's end is one band. The header's calendar glyph brings
them back to today and flashes the day, as on
[`DatePicker`](date-picker.md#the-header).

**The month header opens two wheels**, as it does on
[`DatePicker`](date-picker.md#the-header) and for the
same reason — a range six months out is a long scroll otherwise.

Until 0.5.7 the months paged sideways, and a drag crossed into the next by the
header's arrows pressed with a second finger, or by holding the handle over an
arrow in the month's last day until a ring round it filled. See
[Migrating](../migrating.md#056-to-057).

## Decorations in a range

`decorationFor` and `showDecorationLine` are a [`DatePicker`](date-picker.md#what-the-app-has-to-say-about-a-day)'s.
In the band between the range's ends a decoration keeps its colours — a fare in
green is still green — and on the ends it takes their ink, unless it keeps its
colours there too with `keepColours`. They used to go to the band's ink, which
read as grey. Today's ring stays a circle inside the band.

---

## Accessibility

Everything on [`DatePicker`](date-picker.md) applies to the grid.

The range is the addition, and it is announced through each day's own state
rather than as a separate summary — so a user reviewing the selection hears it by
moving across the days. After its date, the first day says
`Theme.strings.rangeStart`, a day inside says `inRange`, and the last says
`rangeEnd`: "Range start", "In range", "Range end" in English. A start with no
end yet, or a range of one day, says it is the start. Where the range matters as a whole, put it in the prose
beside the picker: "18 to 22 June" as `Text` is more use than a fourteenth
announcement inside the grid.

`onRangeChange` fires with a null end on the first tap. Show the half-picked
range rather than waiting for both, or a screen reader user gets no confirmation
that the first tap did anything.

At high contrast the range's two ends stay `primary` fills and the days between
them take the enhanced scheme's tint and label colour; the band itself gains no
edge, and today's ring thickens with the tier. The days of the months either
side are not faded there, as they are at the standard tier.

Under reduced motion the arrows, the today button and the chooser jump to their
month rather than scrolling there, and a tapped end's fill arrives without its
overshoot. A drag is left alone: the range follows the press at every setting.

A drag with a finger starts with a hold, which not everyone can make, and
a range's end picked up by a finger moves under it; tapping the two ends
reaches every range a drag does.
