# `Timeline`

*Also on this page: `TimelineItem`, `TimelineNodeGroup`, `HorizontalTimeline`, `TimelineColours`, `TimelineLabelPlacement`.*

<!--sample:TimelineBasics-->
```kotlin
Timeline {
    TimelineItem {
        +"Perth Underground"
        supporting { +"08:14 · Platform 2" }
    }
    TimelineItem {
        +"Elizabeth Quay"
        supporting { +"08:21 · Platform 1" }
    }
    // The last item draws no connector below it, because there is nothing
    // for it to connect to.
    TimelineItem(filled = false, connector = ConnectorStyle.None) {
        +"Perth Busport"
        supporting { +"08:29 · Stand 24" }
    }
}
```

<!--sample:TimelineBasics-->
```svelte
<script lang="ts">
	import { Timeline, TimelineItem } from '@kontour-labs/ui';
</script>

<Timeline>
	<TimelineItem label="Perth Underground" supporting="08:14 · Platform 2" />
	<TimelineItem label="Elizabeth Quay" supporting="08:21 · Platform 1" />
	<!-- The last item draws no connector below it, because there is nothing for it to connect to. -->
	<TimelineItem label="Perth Busport" supporting="08:29 · Stand 24" filled={false} connector="none" />
</Timeline>
```

`Timeline` lays its `TimelineItem`s out in a vertical sequence, such as a journey's
itinerary.

<!--compose-->
An item says what it is the way a list row does. `+"Perth Busport"` is the stop, in
`titleSmall`. `supporting { +"08:29 · Stand 24" }` is the detail under it, smaller
and muted. `overline { }` is a line above, and `trailing { }` a value at the end of
the stop's line, or under the detail across a `HorizontalTimeline`. `label { }`
takes any composable for the stop. A leg between two stops, such as a walk, can be
`supporting` alone.
<!--/compose-->

<!--svelte-->
In Svelte an item says what it is with the props a list row has. `label` is the
stop, in `titleSmall`. `supporting` is the detail under it, smaller and muted.
`overline` is a line above, and `trailing` a value at the end of the stop's line, or
under the detail across a `HorizontalTimeline`. Each is a string or a snippet, for
anything else. A leg between two stops, such as a walk, can be `supporting` alone.
<!--/svelte-->

**The connector is drawn to the full height of its row**, whatever that is. A
fixed-height connector would leave gaps against tall rows and overshoot short ones.

**`connector` says what kind of leg follows.** `Solid` is a ride, `Dashed` a walk,
and `Dotted` a wait, such as a transfer window or an estimate nobody has committed
to. `None` ends the rail. A dot is as wide as the connector, so a 4dp train segment
and a 2dp walk get dots in proportion.

**Every style reaches the bottom of its row.** The dots and the dashes are spaced to
fit the run they have. There is a dot on each end, and the pitch between dots
stretches by under half a diameter so that a whole number of them fit. The dashes
keep their length and the gap between them changes.

`loading` puts a spinner where the node's dot would be, for the step a
timeline is waiting on: a train with no platform yet, a payment being taken. The
connector below it is unchanged, because only that one step is in doubt. The spinner
stands on the same line as every other node, so the rail does not bend around it. It
is drawn at `connectorWidth`, the same weight as the hollow dot it replaces.

**`icon` puts a small icon inside the dot**: a train, a walk, a flag at the end. If
`nodeSize` is smaller than 20dp, that item's dot grows to it. The others keep their
size, and the rail still clears each by the same gap.

On a solid dot the icon takes whichever of light or dark reads on it. Inside a
hollow one it takes the ring's colour. `iconColour` sets it instead, for an icon
that says something in its own colour: pick one that holds 3:1 against the dot, in
both schemes. A `loading` item shows its spinner and no icon. The icon is drawn, not
announced, as the dot is, so say what it means in the item's words. Across a
`HorizontalTimeline` it is the same.

**A `TimelineNodeGroup` is one item standing for several stops.** Its node is a
few nodes bunched along the rail, up to three however many it stands for, and its
words say how many: "Show 10 past stops". It is one item to the rail and to
`progress`, whose halo goes round the whole stack, and it takes the same content and
connector as a `TimelineItem`. Across a `HorizontalTimeline` the stack runs across.
A [`TimelineList`](timeline-list.md#node-groups) has the same.

## Progress

`progress` says how far along a timeline the journey is, counted in items: 0 at the
first, 1 at the second, 1.5 halfway along the leg between the second and the third.
Everything up to there takes the progress colour, and everything after it the
rail's.

- **At an item**, its node gets a halo that swells and fades, over and over, while
  the journey is there.
- **Between two**, the leg it is on turns faint and a band sweeps its whole length,
  from one item to the next and again. It is the same band a `StepProgress` step
  shows while it is working. It runs the whole leg however far along it the journey
  is, in full colour over the faint leg, so it is visible
  whatever colour the leg is, the rail's or its own.

`progressMotion` shows that leg with arrows instead of a band, the way a route map
shows which way a line runs. `TimelineMotion.Arrow` sends one at a time along the
whole leg towards the next item. `TimelineMotion.Arrows` moves a run of them along
it together, like an escalator. Either way the leg is faint underneath, as under the
band. Each arrow grows in as it leaves the stop behind and fades out as it reaches
the next.

Under reduced motion the arrows stand still on the part of the leg still to cover,
with the part travelled drawn in full, so they still say which way the journey is
going.

**A journey back.** `progressReversed` runs the journey from the last item
towards the first, a return trip on the same stops. `progress` is still counted from
the first item. At 1.5 reversed, the third item onwards is reached, the leg
between the second and third is travelled from the third's end, and the band or
arrows run back up it. When you turn it round while the arrows move, they stop where
they are, turn in place on the same bouncy spring as the library's chevrons, and set
off the other way, and a leg split between two rows turns as one.

Under reduced motion the halo holds still and there is no band. The leg the journey
is on is coloured as far as it has got instead.

An item's own `nodeColour` or `connectorColour` keeps its colour whatever the
progress. Leave them out to take `colours`, which are the same `TimelineColours` a
`TimelineList` takes. Items count in the order they are laid out, so one that is in
something else or added between two others takes its place in the count.

## Across the page

<!--sample:HorizontalTimelineBasics-->
```kotlin
// The same items, laid across: each node at its item's start, the content
// under it, and the connector running on to the next.
HorizontalTimeline {
    TimelineItem {
        +"Ordered"
        supporting { +"Mon 3" }
    }
    TimelineItem {
        +"Packed"
        supporting { +"Tue 4" }
    }
    TimelineItem(connector = ConnectorStyle.Dashed) {
        +"On its way"
        supporting { +"Wed 5" }
    }
    TimelineItem(filled = false, connector = ConnectorStyle.None) {
        +"Delivered"
        supporting { +"Thu 6, expected" }
    }
}
```

<!--sample:HorizontalTimelineBasics-->
```svelte
<script lang="ts">
	import { HorizontalTimeline, TimelineItem } from '@kontour-labs/ui';
</script>

<!--
	The same items, laid across: each node at its item's start, the words under
	it, and the connector running on to the next.
-->
<HorizontalTimeline>
	<TimelineItem label="Ordered" supporting="Mon 3" />
	<TimelineItem label="Packed" supporting="Tue 4" />
	<TimelineItem label="On its way" supporting="Wed 5" connector="dashed" />
	<TimelineItem label="Delivered" supporting="Thu 6, expected" filled={false} connector="none" />
</HorizontalTimeline>
```

`HorizontalTimeline` lays the same `TimelineItem`s across the page, for a handful of
stages read at a glance: an order's progress, a short trip. Each item puts its node
at its start with the content under it, and its connector runs to the item's end
edge, where the next node begins. The connectors are the same three styles, and
every one of them reaches the next node here too.

Each item is as wide as its content, up to about 200dp, past which its text wraps.
**`equalWidths`** makes every item as wide as the widest, or an even share of
the width when that is more. Use it when the spacing between stages should not
depend on how long their names are. When the items are wider than the screen, the
timeline scrolls sideways. Right to left, the first stage is at the right.

<!--compose-->
`scrollState` lets you bring the current stage into view.

It is not a `Row`, and its items get no `RowScope`. They are measured inside a
scroller, where a `weight` would have to share an unbounded width. For even spacing,
use `equalWidths`.

An item across is two parts, its node on the rail and its content under it. **An
item's `modifier` is its content's**: a click or a width applies to the words, not
the rail.
<!--/compose-->

<!--svelte-->
In Svelte `bind:scroller` is the element that scrolls, for bringing the current
stage into view: `scroller.children[0].children[2].scrollIntoView({ inline: 'center' })`.
One that has more than fits can be scrolled from the keyboard.
<!--/svelte-->

`progress` works across as it does down, with the first stage moved in far
enough that its pulse is not cut off at the edge.

`labelPlacement` puts the items' content `Below` the rail, the default, or `Above`
it, for a timeline that sits along the bottom of something. With **`Alternating`**
the labels take turns, the first under the rail and the next over it. Each label
only has to clear the next one on its own side, two stages on, so more stages fit
across a phone before any has to wrap or the timeline has to scroll. Every node
stays on one line whichever side its label is. A screen reader still reads the
stages in order, not all the ones above the rail first.

---

**In the theme's shapes.** A stop's dot, its halo and its loading spinner are in the
theme's `pill`. A rail's ends are its line cap. Both are round by default and
square in a square theme.

## Accessibility

<!--compose-->
The timeline is a `Column` and its items are read top to bottom, which is the order
they mean. A `HorizontalTimeline` is read start to end, the same order. Nothing here
adds a role, because a journey is content and not a control.
<!--/compose-->

<!--svelte-->
In Svelte the timeline is an `<ol>` and each item an `<li>`, so a screen reader says
how many there are and which one it is on. A `HorizontalTimeline` is the same list,
read in the same order.
<!--/svelte-->

The connectors and nodes are drawn, not announced, so the text has to carry the
sequence. "08:14 Perth Underground" then "08:21 Elizabeth Quay" reads as an
itinerary. Two rows saying only the platform do not.

Where it matters that a step is complete or pending, put it in the words and not
only in `filled`. The node's fill is colour and shape, and neither is announced.

The same goes for `loading`. A spinner says nothing to a screen reader, so write
"Walking, 4 min" or "Finding a platform" in the item's own text. `progress` is drawn
too, so say where the journey is in words as well: "Arrived", "Next stop: Elizabeth
Quay".

At high contrast, on a timeline with `progress`, the stops not yet reached are
hollow and the halo round the current stop is a solid ring, not a wash. Connectors
and rings default to `borderWidthStrong`, so they thicken with the tier unless an
item sets its own `connectorWidth`.

Under reduced motion the halo holds still and no band travels. The leg the journey
is on is coloured as far as it has got instead. Arrows, if asked for, stand still
where they are. A `loading` item's spinner keeps turning, with its breathing
stilled.
