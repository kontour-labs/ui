# `Slider`

<!--sample:SliderBasics-->
```kotlin
var walkSpeed by remember { mutableStateOf(4f) }

Slider(
    value = walkSpeed,
    onValueChange = { walkSpeed = it },
    valueRange = 2f..7f,
    steps = 4,
    showTicks = true,
    // Without this the announcement is a bare percentage, which is not the
    // number the user is choosing.
    stateDescription = { "${it.roundToInt()} km/h" },
)
```

<!--sample:SliderBasics-->
```svelte
<script lang="ts">
	import { Slider } from '@kontour-labs/ui';

	let walkSpeed = $state(4);
</script>

<!--
	Without `stateDescription` the announcement is a bare percentage, which is not
	the number the reader is choosing.
-->
<Slider
	aria-label="Walking speed"
	bind:value={walkSpeed}
	valueRange={[2, 7]}
	steps={4}
	showTicks
	stateDescription={(it) => `${it} km/h`}
/>
```

The thumb grows while dragged and settles back with a bounce. It stretches
toward whatever is pulling on it: the finger, while a stepped drag is held
between two notches, or its own destination, while it is travelling to one.
Otherwise it is round, and through a continuous drag it is a pill that keeps its length.

Each step crossed on a stepped slider fires a tick haptic, so a user can feel
the steps without looking. A continuous slider has a texture instead: faint
grains as it moves, closer and firmer the faster it goes, and nothing while it
is still.

**The steps are marked, unless `showTicks` is false.** The marks help where the
count is small: five ratings, four zoom levels. On a short track with many steps
they merge into a dashed line, so turn them off there. The thumb still resists
and still ticks either way.

**The marks are bars that cross the track.** A dot would share the track's own
axis and could only differ from it in colour. A bar differs in shape, so it
stays legible when the two colours are close.

`minorTicks` puts marks between the steps, drawn at half height. Four `steps`
with one of `minorTicks` is a mark every half step, with the halves short. They
are graduations only: the value still lands on a step. They are shorter and not
fainter, so the coarse scale stays readable at a glance and the fine one keeps
its contrast. Use them on a scale somebody reads a position off. On one with
many steps already, they are noise.

**Push past either end and the thumb squashes against it.** A slider that
stopped dead at its limit would seem to have broken. The part of the push past
the limit goes into a rubber band, at diminishing returns, and the thumb
shortens along the axis of the push with its leading edge pinned to the wall. On
release it springs back, narrowing the rest of the way: it is never wider on the
way home than the thumb you were holding.

**It gives a fifth of its own width, and stays a capsule.** The width is the
thumb's as you hold it, which is half as wide again as at rest: 45dp held,
against 24 at rest. A full push leaves 36dp against the 30 it is tall. A thumb
becomes an egg only once it is narrower than it is tall, and this one would have
to give up a third of itself to get there.

[`Switch`](switch.md) explains the shape of the squash: the end against the wall
keeps its circle and only the free side eases in. `Switch` gives the same
fraction of itself by the same rule. `SegmentedControl`'s thumb is a whole
segment wide and keeps its own smaller fraction, which [its own
page](segmented-control.md) covers. Under reduced motion a slider's thumb does
not squash at all: it stops at the end as it is.

**The head is the theme's `pill` shape**, which `Switch`'s track and thumb use.
It is a circle at rest, and a pill once it lengthens under the finger, with
round ends that meet its straight sides G2-continuously. On a square box that
shape is exactly a circle, so resting and held are one shape at two lengths. The
value's bubble is the same pill.

**`valueLabel` puts the value above the head while it is held.** It stays for
half a second after the finger lifts, so the number just chosen can be read, and
then fades. An arrow key, which moves the value with nothing held, shows it for
the same half second:

```kotlin
val formats = Theme.formats
Slider(
    value = volume,
    onValueChange = { volume = it },
    valueLabel = { formats.percent(it.toDouble()) },
)
```

<!--sample:SliderWithValueLabel-->
```svelte
<script lang="ts">
	import { Slider, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
	let volume = $state(0.4);
</script>

<Slider aria-label="Volume" bind:value={volume} valueLabel={(it) => theme.formats.percent(it)} />
```

<!--compose-->
`valueLabel` is a plain function, not a composable one, because it is called
while drawing, every frame the bubble moves. So read `Theme.formats` once
outside it and capture it, as above.
<!--/compose-->

It is drawn outside the slider's bounds, so the control's size and hit area are
the same with or without it. Give it room above, or a clipping parent (a card,
the top of a scroller) will cut the bubble. It is off unless given, since most
sliders sit beside a number that already says what they are set to.
`RangeSlider` takes the same, over whichever thumb the finger has and, after it
lifts, over the thumb that moved last.

**Running into either end of the range is reported once**, as a haptic, for as
long as the finger stays against it, even if it trembles there. Backing off
properly and pushing again reports again.

**A drag holds its step under a trembling finger.** It crosses to the next step
4dp past the halfway point between the two, so a finger wobbling a pixel or two
at the halfway point doesn't flip the value back and forth, ticking each time. A
press still lands on the step nearest it. Added for 0.5.12.

**Pass `stateDescription`.** Without it the announcement is a bare percentage,
which is rarely what the number means.

`onValueChangeFinished` fires once on release. Use it for expensive work you do
not want to run on every frame of a drag.

**The whole control answers a press**, including the strip at either end that is
as wide as the thumb's radius. The thumb is held back from the ends so it is not
clipped there, but the 11dp outside it still takes a touch, so the thumb can be
picked up by either half at the minimum and the maximum.

<!--compose-->
> `enabled` is honoured on both paths: a disabled slider can't be dragged, and
> it doesn't expose `setProgress` to assistive tech either.
<!--/compose-->

**Use a `NumberField` instead** when the exact figure matters more than the
relative position. A slider is for "about this much": nobody sets a fare to
$4.35 by dragging.

---

**Press anywhere and the thumb comes to the finger**, then follows it. A tap
springs the thumb across. A drag tracks the finger exactly, because a thumb that
eased toward the finger holding it would read as lag. `RangeSlider` does all of
this and the detent easing too.

---

## What it refuses

The start of `valueRange` must be at or below its end. A range built from two
computed bounds can invert when the data behind them is empty or arrives out of
order.

<!--compose-->
An inverted range fails at the call, on the first frame, so you see it before
anyone moves the slider or runs a screen reader's `setProgress` action.
<!--/compose-->

<!--svelte-->
In Svelte a range that runs backwards throws as the slider is drawn, on the
server and in the browser.
<!--/svelte-->

**In the theme's shapes.** The head is the theme's `pill`, its track's ends its
`capsule`, and its ticks are `pill` bars. Where the pill is squarer than round,
the head is that shape at rest and stretched.

<!--compose-->
It is that shape squashed as well: pressed into the end of its track it narrows
as a box and not as an egg.
<!--/compose-->

## Accessibility

`stateDescription` is the parameter to pass. Without it a slider announces a
fraction, "0.62". With it, "62 kilometres per hour". The raw value is almost
never what the user is choosing.

<!--compose-->
`contentDescription` names the control, and is separate from `stateDescription`:
"Speed" is what it is, "62 km/h" is what it says.

Increment and decrement come from `ProgressBarRangeInfo` and `setProgress`, so
the slider is adjustable without a drag. `steps` makes those increments
meaningful, since a continuous slider moves by an arbitrary fraction. On a
stepped slider the arrow keys and `setProgress` land on a step, as a drag does.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` names the control, and is separate from
`stateDescription`: "Speed" is what it is, "62 km/h" is what it says.

It is the browser's own `<input type="range">` underneath, so it has a `name` in a
form and a screen reader can adjust it without a drag. The arrow keys move it a
step, or a hundredth of the range without `steps`, Page Up and Page Down a tenth,
and Home and End go to the ends.
<!--/svelte-->

At high contrast the track under the fill becomes `inactive`, and a stepped
slider's ticks are cut into it in the page's colour. The ring round the thumb
and the focus ring thicken with the tier.

Under reduced motion the thumb does not grow while it is held, and a stepped one
moves from step to step instead of leaning after the finger. A push past either
end does not squash it, and the value bubble fades in without growing. A tap
still carries the thumb to its new value, over a short tween with no overshoot.
