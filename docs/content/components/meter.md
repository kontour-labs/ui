# `Meter`

<!--sample:MeterBasics-->
```kotlin
val formats = Theme.formats
// A battery across the page: bands along the scale, a thumb at the reading,
// and the label above it.
Meter(
    value = 62f,
    valueRange = 0f..100f,
    modifier = Modifier.fillMaxWidth(),
    indicator = GaugeIndicator.Thumb,
    majorTicks = 5,
    tickLabel = { formats.percent(it / 100.0) },
    colours = MeterDefaults.colours(
        indicator = ScaleColours.bands {
            band(from = 0f, colour = Theme.colours.danger.solid)
            band(from = 20f, colour = Theme.colours.warning.solid)
            band(from = 40f, colour = Theme.colours.success.solid)
        },
    ),
    contentDescription = "Battery",
    stateDescription = { "${it.roundToInt()} percent charged" },
) {
    +"62%"
    label("Battery")
}

// A tank up the page, a needle pointing at the level and the reading beside it.
Meter(
    value = 340f,
    valueRange = 0f..500f,
    orientation = MeterOrientation.Vertical,
    thickness = 16.dp,
    indicator = GaugeIndicator.Needle,
    majorTicks = 6,
    minorTicks = 1,
    tickLabel = { "${it.roundToInt()}" },
    contentDescription = "Water tank",
    stateDescription = { "${it.roundToInt()} litres" },
) {
    +"340 L"
}
```

<!--sample:MeterBasics-->
```svelte
<script lang="ts">
	import { Meter, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
</script>

<!-- A battery across the page: bands along the scale, a thumb at the reading,
	and the label above it. -->
<Meter
	value={62}
	valueRange={[0, 100]}
	indicator="thumb"
	majorTicks={5}
	tickLabel={(it) => theme.formats.percent(it / 100)}
	colours={{
		indicator: {
			bands: [
				{ from: 0, colour: 'danger.solid' },
				{ from: 20, colour: 'warning.solid' },
				{ from: 40, colour: 'success.solid' },
			],
		},
	}}
	aria-label="Battery"
	stateDescription={(it) => `${Math.round(it)} percent charged`}
	label="Battery"
>
	62%
</Meter>

<!-- A tank up the page, a needle pointing at the level and the reading beside it. -->
<Meter
	value={340}
	valueRange={[0, 500]}
	orientation="vertical"
	thickness={16}
	indicator="needle"
	majorTicks={6}
	minorTicks={1}
	tickLabel={(it) => `${Math.round(it)}`}
	aria-label="Water tank"
	stateDescription={(it) => `${Math.round(it)} litres`}
>
	340 L
</Meter>
```

A reading on a straight scale: the [`Gauge`](gauge.md), laid flat. **Display
only** — a meter says what something *is*, and a screen reader hears it as a
progress reading. For a value the user sets, use a [`Slider`](slider.md).

It does everything the gauge does, and the parameters mean the same things
wherever they can:

- **The fill runs from `origin` to the reading**, coloured along the *scale* by a
  `ScaleColours` — one colour, a gradient or bands — so the part of the track at 80%
  is the same colour whether the fill stops there or carries on.
- **What marks the value** — `GaugeIndicator.None`, `Needle`, `Thumb` (a ringed
  disc on the track), or `NeedleAndThumb`. The needle is a small triangle beside
  the track pointing at the reading, like a caret on a ruler — from the side the
  ticks are not on, so it never sits among their labels; with a thumb, it points
  at the thumb. `needleLength` is how tall the triangle stands off the track, in
  track thicknesses: 0.6 by default, and never less than 5dp, so it reads as a
  caret rather than a flag. `needleMatchesFill` paints it in the colour
  of the band the reading is in.
- **Ticks** — `majorTicks` counts both ends, `minorTicks` sit between each pair,
  `tickLabel` writes the major ones. `tickPlacement` says which side of the track
  they go on: `Inside` is the content's side, between it and the track;
  `Outside`, the default for a meter, is the far side, so the label sits against
  the bar and the scale reads underneath it.
- **`thickness` and `cap`**, as on the gauge. The thumb and the needle scale with
  the thickness.
- **`animateValue`** — a new reading travels there on the theme's gentle spring, or is
  drawn there when it is off and under reduced motion.

<!--compose-->
The reading is read in the draw and placement passes, so a meter that is not moving
does no work.
<!--/compose-->

<!--svelte-->
In Svelte `colours` is an object with only the ones you change. Its `indicator` is a
colour, a list of them for a gradient, or `{ bands: [{ from, colour }] }`.
<!--/svelte-->

## Orientation

`MeterOrientation.Horizontal`, the default, runs across the page and **fills the
width it is given**. `Vertical` runs up the page and fills from the bottom — a
thermometer, a tank — and is 160dp tall, unless it is
given another height.

**A horizontal meter mirrors.** It fills from the start of the line, so right to
left it fills from the right: a bar is read the way the text runs. That is the one
thing a dial does not do. A vertical meter fills upward either way, and its content
and its ticks swap sides with the text.

## Content at the reading

<!--sample:MeterAtTheReading-->
```kotlin
// The label rides along with the reading, on a capsule of its own.
Meter(
    value = 0.35f,
    modifier = Modifier.fillMaxWidth(),
    contentPlacement = MeterContentPlacement.AtValue,
    showContentBackground = true,
    contentDescription = "Download",
) {
    +"35%"
}

// A balance either side of zero: the fill runs from the middle out.
Meter(
    value = -12f,
    valueRange = -50f..50f,
    origin = 0f,
    modifier = Modifier.fillMaxWidth(),
    indicator = GaugeIndicator.Needle,
    majorTicks = 3,
    tickLabel = { if (it == 0f) "0" else "${it.roundToInt()}" },
    contentPlacement = MeterContentPlacement.AtValue,
    contentDescription = "Balance",
) {
    +"−12"
}
```

<!--sample:MeterAtTheReading-->
```svelte
<script lang="ts">
	import { Meter } from '@kontour-labs/ui';
</script>

<!-- The label rides along with the reading, on a capsule of its own. -->
<Meter value={0.35} contentPlacement="atValue" showContentBackground aria-label="Download">35%</Meter>

<!-- A balance either side of zero: the fill runs from the middle out. -->
<Meter
	value={-12}
	valueRange={[-50, 50]}
	origin={0}
	indicator="needle"
	majorTicks={3}
	tickLabel={(it) => `${Math.round(it)}`}
	contentPlacement="atValue"
	aria-label="Balance"
>
	−12
</Meter>
```

The readout is a figure and what it is of — "62%" and "Battery" — and
sits in one place by default, `MeterContentPlacement.Fixed`: above a horizontal
meter, the full width of it, the caption at the start and the figure at the end;
beside a vertical one on the end side, centred along it, the figure over the
caption. With `AtValue` it **rides along with the reading**,
centred on it and kept inside the meter's ends, so a label near either end stops
at the edge rather than hanging off it. It moves with the animated reading, so it never lags the fill.

`showContentBackground` sits the content on a translucent capsule of the
theme's surface, as it does on the gauge, which turns a label at the reading into a
tag. The `contentBackground` of its `colours` changes its colour.

## Colour bands

Zones on the scale, exactly as on the
[gauge](gauge.md#colour-bands): each band runs from its `from` until the
next starts, the values are in the meter's own units, and whatever no band covers
is the meter's own colour. `smoothing` blends the edges. A battery:

```kotlin
colours = MeterDefaults.colours(
    indicator = ScaleColours.bands {
        band(from = 0f, colour = Theme.colours.danger.solid)
        band(from = 20f, colour = Theme.colours.warning.solid)
        band(from = 40f, colour = Theme.colours.success.solid)
    },
)
```

```svelte
colours={{
	indicator: {
		bands: [
			{ from: 0, colour: 'danger.solid' },
			{ from: 20, colour: 'warning.solid' },
			{ from: 40, colour: 'success.solid' },
		],
	},
}}
```

## The fill's origin

The fill runs from `origin`, the start of the range unless it is moved. A reading
that goes either side of a centre — a balance, a trim, a difference from a target —
fills outward from wherever `origin` is put, in whichever direction the reading is.

---

**`cap` defaults to the theme's `lineCap`**, round unless the theme says otherwise, and the ticks end as the track does. The thumb is a dot in the theme's `pill`.

## Accessibility

<!--compose-->
One node, merged, reported as a progress reading over `valueRange` — so a screen
reader says where in the range it is. Give it a `contentDescription` naming what is
measured and a `stateDescription` that says the value the way a person would: "62
percent charged", "340 litres".
<!--/compose-->

<!--svelte-->
In Svelte it is a `meter`, so a screen reader says what it measures and where the
reading is. Its name is its `aria-label`, or its `label` where that is a string.
Give it a `stateDescription` that says the value the way a person would: "62 percent
charged", "340 litres".
<!--/svelte-->

The ticks and their labels are part of the picture, so they are not read one by
one.

<!--compose-->
The content is merged into the one node, so a label in it is read with the reading
rather than as a separate stop.
<!--/compose-->

A meter is not a control. If it opens something, put it in a clickable
[`Card`](card.md).

At high contrast the track becomes `inactive`, the not-yet half of a pair, so the
fill and the part it has not reached stay apart, and the ticks and the ring round
the thumb thicken with the tier.

Under reduced motion a new reading is drawn where it lands rather than travelling
there, as it is with `animateValue` off.
