# `Gauge`

<!--sample:GaugeBasics-->
```kotlin
// An engine's speed: a needle over a gradient, labelled ticks inside the arc.
Gauge(
    value = 8_500f,
    valueRange = 0f..10_000f,
    indicator = GaugeIndicator.Needle,
    majorTicks = 6,
    minorTicks = 1,
    tickLabel = { "${(it / 1000).roundToInt()}K" },
    colours = GaugeDefaults.colours(
        indicator = ScaleColours.gradient(listOf(Color(0xFFFF5C9E), Color(0xFF7C5CFF))),
    ),
    contentDescription = "Engine speed",
    stateDescription = { "${it.roundToInt()} revolutions a minute" },
) {
    +"8.5k"
    label("RPM")
}

// A thermostat: a thumb on a thicker arc, the reading in the middle.
Gauge(
    value = 40f,
    valueRange = 0f..100f,
    thickness = 20.dp,
    indicator = GaugeIndicator.Thumb,
    majorTicks = 11,
    tickPlacement = GaugeTickPlacement.Outside,
    contentDescription = "Humidity",
) {
    +"40"
    label("% humidity")
}
```

<!--sample:GaugeBasics-->
```svelte
<script lang="ts">
	import { Gauge } from '@kontour-labs/ui';
</script>

<!-- An engine's speed: a needle over a gradient, labelled ticks inside the arc. -->
<Gauge
	value={8500}
	valueRange={[0, 10_000]}
	indicator="needle"
	majorTicks={6}
	minorTicks={1}
	tickLabel={(it) => `${Math.round(it / 1000)}K`}
	colours={{ indicator: ['#ff5c9e', '#7c5cff'] }}
	aria-label="Engine speed"
	stateDescription={(it) => `${Math.round(it)} revolutions a minute`}
	label="RPM"
>
	8.5k
</Gauge>

<!-- A thermostat: a thumb on a thicker arc, the reading in the middle. -->
<Gauge
	value={40}
	valueRange={[0, 100]}
	thickness={20}
	indicator="thumb"
	majorTicks={11}
	tickPlacement="outside"
	aria-label="Humidity"
	label="% humidity"
>
	40
</Gauge>
```

A reading on a dial: a value on an arc, open at the bottom. **Display only** — a
gauge says what something *is*. For a dial the user turns, use
[`Knob`](knob.md), which draws the same scale.

Everything about the picture is a parameter, because a gauge is where an app's
personality shows in a number:

- **How far round** — `sweepAngle`, 270° by default, centred on the gap at the
  bottom. 180 is a half-dial; 360 is a ring.
- **How thick, and how its ends are cut** — `thickness` and `cap`.
- **One colour, a gradient, or bands** — the `indicator` of its `colours`, which is a
  `ScaleColours`. Whichever it is, the colours run
  along the **scale**, not the fill: a colour means a value, so the part of the arc
  at 80% is the same colour whether the fill ends there or carries on. The round
  cap at the start of the scale stays the first colour, with no seam where a
  gradient comes back round.
- **What marks the value** — `GaugeIndicator.None` (the fill alone), `Needle` (a
  tapered needle on a hub, the speedometer), `Thumb` (a disc on the arc, the
  thermostat), or `NeedleAndThumb`, the needle pointing at a thumb: the value
  marked where it is read and pointed at from the middle, for a dial read from
  across a room.
- **The needle's length and colour** — `needleLength` is a share of the room
  between the hub and the innermost thing on the scale: the labels, the ticks, or
  the arc when neither is inside it. 0.8, the default, stops clear of them; 1
  reaches them; more crosses them, as far as the arc's outer edge. Its colour is
  the `needle` of its `colours`, or, with `needleMatchesFill`, the fill's
  colour at the reading — the band it points into, changing as it crosses one.
- **Ticks** — `majorTicks` counts both ends, so 0, 2K, … 10K is six; `minorTicks`
  sit between each pair; `tickLabel` writes the major ones; `tickPlacement` puts
  them inside the arc or outside it. Outside leaves the middle to the content.
- **The middle** — the readout: a figure, and a label for what it
  is of, the figure in `displaySmall` on a dial of 160dp or more with the middle to
  itself and `titleLarge` on a smaller one or under a needle's hub, the caption
  small and muted under it. Either can be more than words: an icon, a figure in two
  weights. Centred, or under the hub when there is a needle.
  `showContentBackground` sits it on a translucent capsule, so a needle sweeping
  past the reading goes under it rather than through it — the theme's surface at
  85% by default, or the `contentBackground` of its `colours`. The capsule
  reaches out round the reading rather than taking room from it, and the tick
  labels are drawn above it, so in a narrow middle it never hides the scale.

<!--compose-->
The `colours` come from `GaugeDefaults.colours(…)`, and a `ScaleColours` is
`solid(colour)`, `gradient(listOf(…))` or `bands { band(from = …, colour = …) }`. In the
middle, `+"8.5k"` is the figure and `label("RPM")` what it is of; `value { … }` and
`label { … }` take any composable.
<!--/compose-->

<!--svelte-->
In Svelte `colours` is an object with only the ones you change. Its `indicator` is a
colour, a list of them for a gradient, or `{ bands: [{ from, colour }] }`. The figure
is what goes between the tags, and `label` is a string or a snippet.
<!--/svelte-->

## Colour bands

<!--sample:GaugeColourBands-->
```kotlin
// Zones on a tachometer, in revolutions — the gauge's own units, so the scale
// is only said once. Green to 6,000, amber to 8,000, red to the end, and the
// needle in the colour of the zone it points at.
Gauge(
    value = 7_200f,
    valueRange = 0f..10_000f,
    indicator = GaugeIndicator.Needle,
    needleLength = 1f,
    needleMatchesFill = true,
    colours = GaugeDefaults.colours(
        indicator = ScaleColours.bands {
            band(from = 0f, colour = Theme.colours.success.solid)
            band(from = 6_000f, colour = Theme.colours.warning.solid)
            band(from = 8_000f, colour = Theme.colours.danger.solid)
        },
    ),
    contentDescription = "Engine speed",
)

// The same zones blended at their edges.
Gauge(
    value = 7_200f,
    valueRange = 0f..10_000f,
    colours = GaugeDefaults.colours(
        indicator = ScaleColours.bands(smoothing = 0.6f) {
            band(from = 0f, colour = Theme.colours.success.solid)
            band(from = 6_000f, colour = Theme.colours.warning.solid)
            band(from = 8_000f, colour = Theme.colours.danger.solid)
        },
    ),
    contentDescription = "Engine speed",
)

// A comfort band that stops short: 20 to 24 degrees is green, and the scale
// either side of it is the gauge's own colour.
Gauge(
    value = 22f,
    valueRange = 10f..30f,
    colours = GaugeDefaults.colours(
        indicator = ScaleColours.bands {
            band(from = 20f, until = 24f, colour = Theme.colours.success.solid)
        },
    ),
    contentDescription = "Room temperature",
)
```

<!--sample:GaugeColourBands-->
```svelte
<script lang="ts">
	import { Gauge } from '@kontour-labs/ui';

	// The gauge's own units, so the scale is only said once. Green to 6,000,
	// amber to 8,000, red to the end.
	const zones = [
		{ from: 0, colour: 'success.solid' },
		{ from: 6000, colour: 'warning.solid' },
		{ from: 8000, colour: 'danger.solid' },
	] as const;
</script>

<!-- Zones on a tachometer, in revolutions, and the needle in the colour of the
	zone it points at. -->
<Gauge
	value={7200}
	valueRange={[0, 10_000]}
	indicator="needle"
	needleLength={1}
	needleMatchesFill
	colours={{ indicator: { bands: zones } }}
	aria-label="Engine speed"
/>

<!-- The same zones blended at their edges. -->
<Gauge
	value={7200}
	valueRange={[0, 10_000]}
	colours={{ indicator: { bands: zones, smoothing: 0.6 } }}
	aria-label="Engine speed"
/>

<!-- A comfort band that stops short: 20 to 24 degrees is green, and the scale
	either side of it is the gauge's own colour. -->
<Gauge
	value={22}
	valueRange={[10, 30]}
	colours={{ indicator: { bands: [{ from: 20, until: 24, colour: 'success.solid' }] } }}
	aria-label="Room temperature"
/>
```

Zones on the scale — a tachometer's green, amber and red, a thermometer's comfort
band — are bands. Each has a `from` and a `colour`, and runs from its
value until the next band starts, and the last to the end of the scale. **The values
are in the gauge's own units** — revolutions, degrees — and the gauge places them on
its `valueRange` when it draws, so the scale is said once, on the gauge, and the
bands never repeat it. They can be given in any order.

**Whatever no band covers is the gauge's own colour** — the theme's `primary`, as an
unbanded gauge is. That is the scale before the first band starts, if it starts
after the scale does, and the gap after a band given an `until`: green from 20
until 24 is a comfort zone with the plain scale either side of it. A band's `until` never reaches past the next band's start; the later start wins.

`smoothing` blends each edge: 0, the default, is a hard edge, one colour and then
the next; 1 leaves each band its own colour only at its middle and blends the rest
of the way to its neighbours. A blend never reaches past halfway into either side,
so a narrow band keeps its colour at its middle however smooth the rest.

`needleMatchesFill` paints the needle, and its hub, in the fill's colour at the
reading, so it says which band the value is in as well as where: it changes as the
needle crosses a hard edge and blends through a smoothed one.

The same `ScaleColours` colours a [`Knob`](knob.md)'s fill, in the knob's units.

## The fill's origin

The fill runs from `origin`, which is the start of the range unless it is moved: a
reading that goes either side of a centre — a balance, a trim — fills outward from
wherever `origin` is put.

A new `value` travels there on the theme's gentle spring, or is drawn there with
`animateValue` off and under reduced motion.

<!--compose-->
The value is read in the draw pass, so a gauge that is not moving does no work and a
moving one only redraws.
<!--/compose-->

**It does not mirror.** A dial reads clockwise everywhere, the way a clock does; a
bar mirrors, and a dial is not a bar bent round.

---

**`cap` defaults to the theme's `lineCap`**, round unless the theme says otherwise, and the ticks end as the arc does. The thumb is a dot in the theme's `pill`. The dial itself stays an arc in any theme: it is a dial.

## Accessibility

<!--compose-->
One node, merged, reported as a progress reading over `valueRange` — so a screen
reader says where in the range it is. Give it a `contentDescription` naming what is
measured, and a `stateDescription` that says the value the way a person would:
"8,500 revolutions a minute" rather than "85 percent".
<!--/compose-->

<!--svelte-->
In Svelte it is a `meter`, so a screen reader says what it measures and where the
reading is. Its name is its `aria-label`, or its `label` where that is a string.
Give it a `stateDescription` that says the value the way a person would: "8,500
revolutions a minute" rather than "85 percent".
<!--/svelte-->

The ticks and their labels are part of the picture, so they are not read one by
one — the reading is the value, not the scale.

A gauge is not a control. If it opens something, put it in a
clickable [`Card`](card.md).

At high contrast the default track becomes `inactive`, so the part of the scale
the fill has not reached is set apart from it, and the ticks and the thumb's
ring are drawn from `Sizing` and thicken with the tier.

Under reduced motion a new value is drawn where it lands rather than travelling
there, whatever `animateValue` says.
