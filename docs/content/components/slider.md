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

The thumb grows while dragged and settles back with a bounce, and it **stretches
toward whatever is pulling on it** — the finger, while a stepped drag is held
between two notches, and its own destination while it is travelling to one. It
is round again the moment nothing is straining it, and a continuous drag keeps
it round throughout, because a thumb pinned to the finger is not straining
against anything. Each step crossed on a stepped slider fires a tick haptic, so a
user changing a value without looking can feel the detents — which is most of the
point of having steps. A continuous slider has a texture instead: faint grains as
it moves, closer and firmer the faster it goes, and nothing while it is still.

**The steps are marked, unless `showTicks` is false.** Where the count is small it
*is* the point: five ratings, four zoom levels. On a short
track with many steps the marks merge into a dashed line that reads as texture rather
than as information, so turn them off there. The detent is still there either
way — the thumb still resists and still ticks.

**They are bars, and they used to be dots.** A dot on a track shares the track's
own axis, so it can only ever differ from it in colour — which made them hard to
pick out at any size worth drawing. A bar *crosses* the track, which is a
difference in shape, and it stays legible when the two colours are close.

`minorTicks` puts marks **between** the steps, drawn at half height:
four `steps` with one of `minorTicks` is a mark every half step with the halves short.
They are graduations rather than detents — the value still lands on a step — and
they are shorter rather than fainter, so the coarse scale stays readable at a
glance without taking the fine one below the contrast floor. Worth it on a scale
somebody reads a position off; noise on one with many steps already.

**Push past either end and the thumb squashes against it.** A slider that stops
dead at its limit has a boundary the finger cannot feel — the gesture simply
stops answering, which reads as the control having broken rather than as having
finished. The part of the push the clamp refused goes into a rubber band, at
diminishing returns, and comes back as the thumb shortening along the axis of the
push with its leading edge pinned to the wall. It springs back on release, and it
comes home by **narrowing** the rest of the way rather than out through the
full-width capsule it was let go from: letting go unwinds the band and the press
growth at once, so there is nothing in the return that is wider than the thumb
you were holding.

**It gives a fifth of itself, and it stays a capsule doing it.** This is the
control the depth was reported on, twice. It grew at first, which was the wrong
shape entirely: the band was summed into the stretch that makes a thumb reach
toward where it is trying to get to, and at an end stop there is nowhere it is
trying to get to — so the thumb elongated backwards, away from the stop it had
just run into. Then it squashed far too hard. The target was a fraction off the
thumb's *resting* diameter while the thumb being squashed is the one under your
finger, which is half as wide again: 45dp held, against 24 at rest. A quarter off
the latter is an 18dp target, so a full push took 60% of the thumb and turned a
handle into a sliver, where a switch gave 25% for the same gesture and the same
constant.

Measured off the thumb's own width and at a fifth rather than a quarter, a full
push leaves 36dp against the 30 it is tall. It narrows, and it is still a capsule
at the bottom of the push — which is the point rather than a shortfall. A thumb
only becomes an egg once it is narrower than it is tall, and this one would have
to give up a third of itself to get there. A third is not a bit of deformation.

The shape of the squash is [`Switch`](switch.md)'s to explain, because a switch's
thumb rests as a circle and is the shape at its most visible: the end against the
wall keeps that circle and only the free side eases in. Under reduced motion a
slider's thumb does not squash at all: it stops at the end as it is. `Switch` gives the same fraction of itself by the same rule;
`SegmentedControl`'s thumb is a whole segment wide, can never approach a circle,
and keeps its own smaller fraction for a reason [its own page](segmented-control.md)
has.

**The head is the switch's pill**: a circle at rest, and a pill whose round ends
meet its straight sides G2-continuously once it lengthens under the finger —
the theme's `pill` shape, which `Switch`'s track and thumb use. On a square box
that shape has no straight run for its smoothing to ease into and is exactly a
circle, so resting and held are one shape at two lengths. The value's bubble is
the same pill.

**`valueLabel` puts the value above the head while it is held**, keeps it there
for half a second after the finger lifts — so the number just chosen is still
there to read — and then fades it. An arrow key, which moves the value with
nothing held, shows it for the same half second:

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
`valueLabel` is a plain function rather than a composable one — it is called
while drawing, every frame the bubble moves — so `Theme.formats` is read once
outside it and captured, as above.
<!--/compose-->

It is drawn outside the slider's bounds, so the control's size and hit area are
the same with or without it — give it room above, or a clipping parent (a card,
the top of a scroller) will cut the bubble. Off unless given, since most sliders
sit beside a number that already says what they are set to. `RangeSlider` takes
the same, over whichever thumb the finger has — and after it lifts, over the
thumb that moved last.

**Running into either end of the range is reported once**, as a haptic, for as
long as the finger stays against it — trembling there included; backing off
properly and pushing again reports again.
It is the one report a thumb under a finger cannot make for itself.

**A drag holds its step under a trembling finger.** It crosses to the next
step 4dp past the halfway point between the two, not at it, so a finger
wobbling a pixel or two at the halfway point no longer flips the value across
it and back, ticking each time. A press still lands on the step nearest it.
Added for 0.5.12.

**Pass `stateDescription`.** Without it the announcement is a bare percentage,
which is rarely what the number means.

`onValueChangeFinished` fires once on release, for the expensive thing you do
not want to run on every frame of a drag.

**The whole control answers a press**, including the thumb's-radius strip at
either end. The thumb is held back from the ends so it is not clipped there, and
that hold-back used to be layout with the gesture handlers inside it — so the
outer 11dp of every slider was dead to touch, which is precisely where the thumb
sits when the value is at its minimum or maximum. Half the thumb could not be
picked up at either end of the range, on a control that looked entirely
normal.

<!--compose-->
> A disabled slider still exposed `setProgress` to assistive tech, so it could
> not be dragged but could still be moved. The contract suite found it, and now
> checks that `enabled` is honoured on both paths.
<!--/compose-->

**Reach for a `NumberField` instead** when the exact figure matters more than
the relative position — a slider is for "about this much", and nobody sets a
fare to $4.35 by dragging.

---

**Press anywhere and the thumb comes to the finger**, then follows it. A *tap*
springs the thumb across rather than teleporting it; a drag tracks exactly,
because a thumb that eases toward the finger holding it reads as lag.
`RangeSlider` does all of this and the detent easing too.

---

## What it refuses

The start of `valueRange` must be at or below its end. A range built
from two computed bounds can invert when the data behind them is empty or arrives
out of order, and an inverted one has no reading.

<!--compose-->
Worth stating because of where it used to fail. The first thing to touch the
range was `setProgress`, the semantics action — so an inverted range drew a
perfectly ordinary slider, passed every screenshot, and crashed the first time
somebody moved it with a screen reader or an automated accessibility check. It
now fails at the call, for everyone, on the first frame.
<!--/compose-->

<!--svelte-->
In Svelte a range that runs backwards throws as the slider is drawn, on the server
as in the browser.
<!--/svelte-->

**In the theme's shapes.** The head is the theme's `pill`, its track's ends its `capsule`, and its ticks are `pill` dots. Where the pill is squarer than round, the head is that shape at rest and stretched.

<!--compose-->
It is that shape squashed as well: pressed into the end of its track it narrows as a
box rather than as an egg.
<!--/compose-->

## Accessibility

`stateDescription` is the parameter to pass. Without it a slider announces a
fraction — "0.62" — and with it, "62 kilometres per hour". The raw value is
almost never what the user is choosing.

<!--compose-->
`contentDescription` names the control, and it is separate for the reason the two
always are: "Speed" is what it is, "62 km/h" is what it says.

Increment and decrement come from `ProgressBarRangeInfo` and `setProgress`, so
the slider is adjustable without a drag. `steps` makes those increments
meaningful — a continuous slider moves by an arbitrary fraction. On a stepped
slider the arrow keys and `setProgress` land on a step, as a drag does, so a
value set from the keyboard is one the ticks show.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` names the control, and it is separate for the reason the two
always are: "Speed" is what it is, "62 km/h" is what it says.

It is the browser's own `<input type="range">` underneath, so it has a `name` in a
form and a screen reader can adjust it without a drag. The arrow keys move it a
step, or a hundredth of the range without `steps`, Page Up and Page Down a tenth,
and Home and End go to the ends.
<!--/svelte-->

At high contrast the track under the fill becomes `inactive`, the not-yet half of
a pair, a stepped slider's ticks are cut into it in the page's colour, and the
ring round the thumb and the focus ring thicken with the tier.

Under reduced motion the thumb does not grow while it is held, a stepped one
moves from step to step instead of leaning after the finger, a push past either
end no longer squashes it, and the value bubble fades in without growing. A tap
still carries the thumb to its new value, over a short tween with no overshoot.
