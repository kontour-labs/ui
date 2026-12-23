# `RangeSlider`

<!--sample:RangeSliderBasics-->
```kotlin
var window by remember { mutableStateOf(7f..19f) }

RangeSlider(
    value = window,
    onValueChange = { window = it },
    valueRange = 0f..24f,
    steps = 23,
    startContentDescription = "Earliest departure",
    endContentDescription = "Latest departure",
    stateDescription = { "${it.start.roundToInt()}:00 to ${it.endInclusive.roundToInt()}:00" },
)
```

<!--sample:RangeSliderBasics-->
```svelte
<script lang="ts">
	import { RangeSlider } from '@kontour-labs/ui';

	let hours: readonly [number, number] = $state([7, 19]);
</script>

<RangeSlider
	aria-label="Depart between"
	bind:value={hours}
	valueRange={[0, 24]}
	steps={23}
	startLabel="Earliest departure"
	endLabel="Latest departure"
	stateDescription={([from, to]) => `${from}:00 to ${to}:00`}
/>
```

Shares [`Slider`](slider.md)'s drag accumulator and detent feel. The filled band
runs **between** the thumbs rather than from the start of the track, because the
band *is* the value.

<!--compose-->
**The two thumbs are two things to a screen reader.** One node cannot express
two values — a `ProgressBarRangeInfo` has a single `current` — so each thumb is
its own adjustable node, and each one's range is bounded by the other. "Adjust
to maximum" on the start thumb lands as far as a finger could take it — pushing the other
thumb ahead of it — rather than inverting the range or stopping somewhere a
finger would not have stopped.
<!--/compose-->

<!--svelte-->
**The two thumbs are two things to a screen reader.** In Svelte each is a range
input of its own, because one can't say two values. It goes as far as a finger could
take it, pushing the other thumb ahead of it, and no further.
<!--/svelte-->

### Two states worth knowing about

**A closed range** (0.5 to 0.5, both thumbs on the same pixel) is what "no
filter set yet" looks like, and it is the state a range slider gets stuck in.
Distance alone cannot say which thumb you grabbed, and picking the wrong one
opens the range in the direction the user did not ask for. The direction of the
first drag decides instead. There is one in the catalog for this reason.

**Crossing pushes.** Dragging the start thumb past the end shoves the end thumb
along in front of it and keeps going, stopping only at the end of the track. It
used to stop dead against its neighbour, which jams the control at exactly the
moment the user is asking for the narrowest range there is and breaks the one
promise a drag makes — that the thing under your finger goes where your finger
goes. The range still never *swaps*: a range that inverts under the finger is one
the user has to drag twice to fix. The pushed thumb lags a little and stretches
while it lags, so being shoved looks like being shoved — and the moment the two
meet is felt, as a soft knock lighter than an end stop, once per meeting: shoving
on is the same meeting, and parting and meeting again is another.

**A shoved thumb stays shoved.** Reverse the drag and it holds its ground while
the thumb that pushed it comes back — the two separate from the moment the finger
turns round, rather than travelling home together.

**A finger on each thumb drags both.** Each finger is a drag of its own, so
the two ends of a range can be set in one gesture — spread to widen it, pinch to
narrow it. Two fingers put down together each take the thumb on their own side,
even when both land beside the same thumb. A thumb a finger is holding is not
pushed: brought together, the two meet and stop there, as two fingers pinching
anything do, rather than one shoving the other out from under its finger. Each
held thumb shows its value label, moved apart if the two would overlap, and
`onValueChangeFinished` runs once, when the last finger lifts.

**A press picks a thumb; it does not move one.** Tap the track and the nearer
thumb comes to you, the way a single [`Slider`](slider.md)'s does. But a press
that has not travelled yet might be the start of a drag, and with two thumbs a
pixel either side of the midpoint picks a *different* one — so answering on the
press sent whichever thumb you were not aiming at across the track. The move
waits until the gesture has said which it is.

**`minDistance`** is the narrowest the range may be, in the units of
`valueRange`. A departure window of "no less than twenty minutes" is a real
requirement and there was no way to say it. Both thumbs respect it, from a drag
and from assistive tech alike — each thumb's announced range ends where a finger
would have to stop. A minimum wider than the range itself is clamped to the
span, so it asks for the whole track rather than inverting the arithmetic.

```kotlin
RangeSlider(
    value = window,
    onValueChange = { window = it },
    valueRange = 0f..24f,
    minDistance = 1f,
    steps = 23,
)
```

<!--sample:RangeSliderMinDistance-->
```svelte
<script lang="ts">
	import { RangeSlider } from '@kontour-labs/ui';

	let hours: readonly [number, number] = $state([7, 19]);
</script>

<RangeSlider aria-label="Depart between" bind:value={hours} valueRange={[0, 24]} minDistance={1} steps={23} />
```

**Reach for two `Slider`s instead** only if the two values are genuinely
independent. If one must not exceed the other, they are a range, and two sliders
cannot enforce that between them.

**`showTicks` marks the steps** along the bar, and is on for a stepped range. A
continuous one has nothing to mark, and it draws nothing there.
Leave it on when the steps are the point — whole hours, a fare band — and turn
it off when they are only there to keep the value tidy.

**On a stepped range, a drag holds its step under a trembling finger.** It crosses to the next
step 4dp past the halfway point between the two, not at it, so a finger
wobbling a pixel or two at the halfway point no longer flips the value across
it and back, ticking each time. A press still moves the nearer thumb to the step nearest it.
Added for 0.5.12.

---

## What it refuses

The start of `valueRange` must be at or below its end, for the same
reason as [`Slider`](slider.md)'s.

<!--compose-->
It has the same history too: the crash it used to
cause came out of the `setProgress` semantics action, which is a path only
assistive technology takes.
<!--/compose-->

`minDistance` is not in that category — it is clamped to what the track can hold
rather than refused, because a caller asking for more separation than the range
contains has said something meaningful, and giving them the whole track is a
reasonable reading of it.

## Accessibility

<!--compose-->
Two thumbs, two nodes, each with its own `contentDescription` —
`startContentDescription` and `endContentDescription`. Without them a screen
reader announces two identical sliders and the user cannot tell which end they
are moving.
<!--/compose-->

<!--svelte-->
In Svelte each thumb is a slider named by `startLabel` or `endLabel`, which are
"Range start" and "Range end" unless you say more, and the `aria-label` is what the range is of.
Without names that say more, the user has to work out what they are the start and
the end of. In a form, `startName` and `endName` are what the two are sent as.
<!--/svelte-->

`stateDescription` turns the range into something speakable: "9:00 to 17:00"
rather than "0.375, 0.708". It takes the whole range, so it can describe the pair
as one idea.

Both thumbs are adjustable from a screen reader's increment and decrement
actions, so the range is reachable without a drag.

At high contrast the track outside the range becomes `inactive`, the not-yet half
of a pair, a stepped slider's ticks are cut into it in the page's colour, and the
rings round the thumbs and the focus ring thicken with the tier.

Under reduced motion a held thumb does not grow, a stepped one moves from step to
step instead of leaning after the finger, a push past either end no longer
squashes it, and the value bubble fades in without growing. A tap still carries
the nearer thumb to its new value, over a short tween with no overshoot.
