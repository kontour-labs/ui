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

It drags as a [`Slider`](slider.md) does, with the same feel at each step. The
filled band runs between the thumbs, not from the start of the track, because
the band is the value.

<!--compose-->
**The two thumbs are two things to a screen reader.** One node cannot express
two values, since a `ProgressBarRangeInfo` has a single `current`. So each thumb
is its own adjustable node, and each one's range is bounded by the other.
"Adjust to maximum" on the start thumb lands as far as a finger could take it,
pushing the other thumb ahead of it.
<!--/compose-->

<!--svelte-->
**The two thumbs are two things to a screen reader.** In Svelte each is a range
input of its own, because one can't say two values. It goes as far as a finger could
take it, pushing the other thumb ahead of it, and no further.
<!--/svelte-->

### Two states worth knowing about

**A closed range** (0.5 to 0.5, both thumbs on the same pixel) is what "no
filter set yet" looks like. Distance alone cannot say which thumb you grabbed,
and picking the wrong one would open the range in the wrong direction. So the
direction of the first drag decides. The catalog has a closed range to try.

**Crossing pushes.** Dragging the start thumb past the end one pushes the end
thumb along in front of it, stopping only at the end of the track. So the thumb
under your finger always goes where your finger goes. The range never swaps: if
it inverted under the finger, the user would have to drag twice to fix it.

The pushed thumb lags a little and stretches while it lags. The moment the two
meet is felt as a soft knock, lighter than an end stop, once per meeting.
Pushing on is the same meeting. Parting and meeting again is another.

**A pushed thumb stays where it was pushed.** Reverse the drag and it holds its
place while the thumb that pushed it comes back. The two separate from the
moment the finger turns round.

**A finger on each thumb drags both.** Each finger is a drag of its own, so both
ends of a range can be set in one gesture: spread to widen it, pinch to narrow
it. Two fingers put down together each take the thumb on their own side, even
when both land beside the same thumb. A thumb a finger is holding is not pushed:
brought together, the two meet and stop there. Each held thumb shows its value
label, moved apart if the two would overlap. `onValueChangeFinished` runs once,
when the last finger lifts.

**A press picks a thumb but does not move it yet.** Tap the track and the nearer
thumb comes to you, the way a single [`Slider`](slider.md)'s does. But a press
that has not travelled yet might be the start of a drag, and a pixel either side
of the midpoint picks a different thumb. So the move waits until the gesture is
clearly a tap or a drag.

**`minDistance`** is the narrowest the range may be, in the units of
`valueRange`: a departure window of "no less than twenty minutes". Both thumbs
respect it, from a drag and from assistive tech alike, and each thumb's
announced range ends where a finger would have to stop. A minimum wider than the
range itself is clamped to the span, so it asks for the whole track.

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

**Use two `Slider`s instead** only if the two values are independent. If one
must not exceed the other, they are a range, and two sliders cannot enforce that
between them.

**`showTicks` marks the steps** along the bar, and is on for a stepped range. A
continuous one has nothing to mark, so nothing is drawn. Leave it on when the
steps matter to the reader: whole hours, a fare band. Turn it off when they are
only there to keep the value tidy.

**On a stepped range, a drag holds its step under a trembling finger.** It
crosses to the next step 4dp past the halfway point between the two, so a finger
wobbling a pixel or two at the halfway point doesn't flip the value back and
forth, ticking each time. A press still moves the nearer thumb to the step
nearest it. Added for 0.5.12.

---

## What it refuses

The start of `valueRange` must be at or below its end, for the same
reason as [`Slider`](slider.md)'s.

<!--compose-->
An inverted range fails at the call, and not later in the `setProgress`
semantics action that only assistive technology uses.
<!--/compose-->

`minDistance` is clamped to what the track can hold, not refused. A caller
asking for more separation than the range contains gets the whole track.

## Accessibility

<!--compose-->
The two thumbs are two nodes, each with its own `contentDescription`:
`startContentDescription` and `endContentDescription`. Without them a screen
reader announces two identical sliders and the user cannot tell which end they
are moving.
<!--/compose-->

<!--svelte-->
In Svelte each thumb is a slider named by `startLabel` or `endLabel`, which are
"Range start" and "Range end" unless you say more. The `aria-label` is what the
range is of. Without names that say more, the user has to work out what they are
the start and the end of. In a form, `startName` and `endName` are what the two
are sent as.
<!--/svelte-->

`stateDescription` turns the range into something speakable: "9:00 to 17:00",
not "0.375, 0.708". It takes the whole range, so it can describe the pair as one
idea.

Both thumbs are adjustable from a screen reader's increment and decrement
actions, so the range is reachable without a drag.

At high contrast the track outside the range becomes `inactive`, and a stepped
slider's ticks are cut into it in the page's colour. The rings round the thumbs
and the focus ring thicken with the tier.

Under reduced motion a held thumb does not grow, and a stepped one moves from
step to step instead of leaning after the finger. A push past either end does
not squash it, and the value bubble fades in without growing. A tap still
carries the nearer thumb to its new value, over a short tween with no overshoot.
