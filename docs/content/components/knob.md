# `Knob`

<!--sample:KnobBasics-->
```kotlin
var volume by remember { mutableStateOf(40f) }
val formats = Theme.formats

Knob(
    value = volume,
    onValueChange = { volume = it },
    valueRange = 0f..100f,
    steps = 9,
    contentDescription = "Volume",
    stateDescription = { formats.percent(it / 100.0) },
) {
    +formats.integer(volume.roundToInt())
}
```

<!--sample:KnobBasics-->
```svelte
<script lang="ts">
	import { Knob, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
	let volume = $state(40);
</script>

<Knob
	aria-label="Volume"
	bind:value={volume}
	valueRange={[0, 100]}
	steps={9}
	stateDescription={(it) => theme.formats.percent(it / 100)}
>
	{theme.formats.integer(volume)}
</Knob>
```

<!--compose-->
The face carries a readout, as a [`Gauge`](gauge.md)'s middle does: `+"40"` is the
figure, in `titleMedium`, and `label("dB")` what it is of, small and muted under it.
<!--/compose-->

<!--svelte-->
In Svelte the face carries a readout, as a [`Gauge`](gauge.md)'s middle does: what is
between the tags is the figure, in `titleMedium`, and `label="dB"` is what it is of,
small and muted under it.
<!--/svelte-->

A dial the user turns: a value on an arc, set by turning a raised face with a
notch on it. It is the input half of [`Gauge`](gauge.md) and draws the same
scale. A [`Slider`](slider.md) needs a line of room and a knob needs a square.
Use a knob where settings sit in a grid (an equaliser, a mixer, a synth's
panel), or where the thing being set is itself a turn.

**It can be turned or dragged, as GarageBand's knobs can.** Go round the knob
and it turns with the finger's angle, so a finger that grabbed the notch keeps
it under the finger. Drag it in a line and it becomes a slider along that line's
axis, up and down or across, 200dp for the whole range whatever the knob's size.

**Which way a drag turns it depends on the notch.** A drag pulls the notch the
way it moves it round the arc. At the end of the scale, low on the right,
dragging up pulls it back towards zero. High on the right, dragging down pulls
it on round. GarageBand's knobs do the same, clockwise to a drag down their
right-hand side, but read it under the finger. Here it is read at the notch,
because a finger covers most of a small knob.

Where a drag runs straight across the arc at the notch, as up and down do with
the notch at the top, it pulls neither way, and up or right is more. The same
rule applies to a pull into the end the value is already at, so a drag at either
end always moves it.

**The direction holds for the gesture.** Carried on, a drag keeps turning the
knob the way it started, past the top and round. Brought back, it turns back.

**A circle and a line are told apart by their shape.** A finger going round
curves, its heading turning as fast as it sweeps round the middle. A finger
going in a line does not curve. Each gesture starts undecided: it follows the
two readings where they agree and holds still where they disagree. Within the
first 12dp or so it decides, then makes up what it held, so it never goes the
wrong way first and nothing is lost. A drag that carries on into a circle
becomes a turn, and a turn stays one until the finger lifts. Near the middle,
where an angle is noise, it is always a drag.

None of it mirrors in a right-to-left layout. The dial fills clockwise
everywhere, like a gauge, so a drag pulls the notch the same way in both
directions, and right is still more.

**Thrown, it spins.** Let go while moving quickly, 400dp a second or more, round
the knob or along the drag, and it carries on through its steps, slowing, and
stops at an end if it reaches one. Under reduced motion it stops where it was
let go.

`steps` works as it does on a slider: it is the number of stops between the
ends, each with a tick mark outside the track. Zero turns smoothly.

<!--compose-->
**Its fill is coloured like a gauge's.** `KnobDefaults.colours(indicator = …)`
takes a `ScaleColours`: one colour, a gradient along the scale, or bands at
values in the knob's own units. For bands, write
`ScaleColours.bands { band(from = 0f, colour = green); band(from = 0.9f, colour = red) }`.
They are hard-edged unless given a `smoothing`, and the theme's `primary` shows
wherever no band reaches. See [`Gauge`](gauge.md#colour-bands).
<!--/compose-->

<!--svelte-->
**Its fill is coloured like a gauge's.** In Svelte `colours={{ indicator: … }}`
takes a colour, a list of them for a gradient along the scale, or bands at
values in the knob's own units. For bands, write
`{ bands: [{ from: 0, colour: 'success.solid' }, { from: 0.9, colour: 'danger.solid' }] }`.
They are hard-edged unless given a `smoothing`, and the theme's `primary` shows
wherever no band reaches. See [`Gauge`](gauge.md#colour-bands).
<!--/svelte-->

**Stepped, it holds each step as a slider does.** Dragged between two steps, the
notch and the fill lean from the step they are on toward the finger, 0.45 of the
way, as a slider's thumb does. Crossing to the next step, they carry on from
where they had got to. Let go, spun to a stop or moved with the keyboard, the
knob springs onto its step. Under reduced motion it sits on its step.

**Felt as well as seen.** It ticks for each step passed, turned or spinning.
Without steps it has a slider's texture, firmer the faster it turns and fading
as a spin slows. Running into either end is reported once, as on every slider.

The drag belongs to the round face and track. A finger landing in the square's
corners is the page's, so a knob in a scrolling column does not stop it
scrolling.

**Tap the face to type a value**, when a turn is too coarse for the number
wanted. The readout becomes a field in its own style, holding the value with all
of it selected, over a decimal keyboard. Done, Enter or tapping away sets it. It
is read in the reader's own digits and decimal separator, kept inside
`valueRange` and put on the nearest step. Something that is not a number leaves
the value as it was, and Escape puts it back. An `editable` of false turns it
off.

The field holds the value itself, in `valueRange`'s units, to as many places as
a step needs. If the readout shows something else, such as a 0 to 1 volume
written as a percentage, the field would offer a number the reader never saw.
Give such a knob the range its readout shows, 0 to 100 as above, or don't let it
be typed. On iOS the decimal keyboard has no Done key, so the value is set when
the field loses focus.

<!--svelte-->
In Svelte a knob with no figure between its tags can't be typed into: there is no
readout to become the field.
<!--/svelte-->

---

## Accessibility

<!--compose-->
It is operated like a [`Slider`](slider.md), and announced like one: a progress
reading over `valueRange` with its steps. Assistive technology adjusts it
through the same `setProgress` action, which is withheld while the knob is
disabled.
<!--/compose-->

<!--svelte-->
In Svelte it is an `<input type="range">` underneath, as a [`Slider`](slider.md) is,
so a screen reader can adjust it and a form can send it.
<!--/svelte-->

**From the keyboard**, once focused, the arrow keys move a step (or a hundredth
of the range without steps), Page Up and Page Down a tenth, and Home and End go
to the ends. Enter or Space opens the value for typing, and Enter sets it and
hands focus back to the knob. The focus ring is round, like the knob. Assistive
technology gets the field as an action, "Edit value" (the theme's string
`editValue`).

<!--compose-->
Give it a `contentDescription` naming what it sets, and a `stateDescription` for a
value that is not a percentage.
<!--/compose-->

<!--svelte-->
In Svelte give it an `aria-label` naming what it sets, and a `stateDescription` for a
value that is not a percentage.
<!--/svelte-->

At high contrast the track under the fill becomes `inactive`, and the face's
rim, the ticks and the focus ring thicken with the tier.

Under reduced motion a thrown knob stops where it was let go, and a stepped one
sits on its step: it doesn't lean toward the finger between steps, or spring
onto one when it is let go.
