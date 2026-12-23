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

A dial the user turns: a value on an arc, set by turning a raised face with a notch
on it. The input half of [`Gauge`](gauge.md), drawing the same scale. Where a
[`Slider`](slider.md) wants a line, a knob wants a square, and it earns it where
settings sit in a grid — an equaliser, a mixer, a synth's panel — or where the
thing being set is itself a turn.

**Turned or dragged, the way GarageBand's knobs are.** Go round the knob and it
turns with the finger's angle — a finger that grabbed the notch keeps it under the
finger. Drag it in a line instead and it becomes a slider along that line's axis,
up and down or across, 200dp for the whole range whatever the knob's size.

**Which way a drag turns it depends on the notch.** A drag pulls the notch the way
it moves it round the arc: at the end of the scale, low on the right, dragging up
pulls it back towards zero; high on the right, dragging down pulls it on round. That
is GarageBand's rule — its knobs turn clockwise to a drag down their right-hand side
— read at the notch rather than under the finger, because the notch is where the
knob is and a finger covers most of a small one. Where a drag runs straight across
the arc at the notch, as up and down do with the notch at the top, it pulls neither
way and the ordinary rule decides: up or right is more. So does a pull into the end
the value is already at, so a drag at either end always moves it.

**The direction holds for the gesture.** Carried on, a drag keeps turning the knob
the way it started, past the top and round — *"if it starts as dragging up, then we
probably want to pull the knob up, but then keep pulling it in the same
direction"*. Brought back, it turns back.

**A circle and a line are told apart by their shape.** A finger going round curves,
its heading turning as fast as it sweeps round the middle, and a finger going in a
line does not curve at all. Each gesture starts undecided, following the two readings
where they agree and holding still where they disagree, and within the first 12dp or
so it decides — then makes up what it held, so it never goes the wrong way first and
nothing is lost. A drag that carries on into a circle becomes a turn; a turn stays
one until the finger lifts. Near the middle, where an angle is noise, it is always a
drag.

None of it mirrors in a right-to-left layout. The dial fills clockwise everywhere,
like a gauge, so the way a drag pulls the notch is the same in both directions, and
so is the ordinary rule's right.

**Thrown, it spins.** Let go while moving quickly — 400dp a second or more, round
the knob or along the drag, whichever the gesture was — and it carries on, slowing,
through its steps, and stops at an end if it reaches one. The spinning-wheel feel.
Under reduced motion it stops where it was let go.

`steps` works as it does on a slider: how many stops between the ends, each with a
tick mark outside the track. Zero turns smoothly.

<!--compose-->
**Its fill is coloured like a gauge's**: `KnobDefaults.colours(indicator = …)` takes
a `ScaleColours` — one colour, a gradient along the scale, or bands at values in
the knob's own units, `ScaleColours.bands { band(from = 0f, colour = green);
band(from = 0.9f, colour = red) }`, hard-edged unless given a `smoothing`, with the
theme's `primary` wherever no band reaches. See
[`Gauge`](gauge.md#colour-bands).
<!--/compose-->

<!--svelte-->
**Its fill is coloured like a gauge's.** In Svelte `colours={{ indicator: … }}` takes
a colour, a list of them for a gradient along the scale, or bands at values in the
knob's own units, `{ bands: [{ from: 0, colour: 'success.solid' }, { from: 0.9,
colour: 'danger.solid' }] }`, hard-edged unless given a `smoothing`, with the theme's
`primary` wherever no band reaches. See [`Gauge`](gauge.md#colour-bands).
<!--/svelte-->

**Stepped, it has the slider's detents.** Dragged between two steps, the notch and
the fill lean from the step they are on toward the finger — 0.45 of the way, as
a slider's thumb does, so it reads as held by the step rather
than following freely — and crossing to the next step they carry on from where they
had got to. Let go, spun to a stop or moved with the keyboard, the knob springs onto
its step rather than appearing there. It used to go from step to step in a frame:
*"can we add the detent-like behaviour that the slider has, so it animates in
stepped mode?"*. Under reduced motion it sits on its step.

**Felt as well as seen.** A tick per step passed, turned or spinning — or,
without steps, a slider's texture, firmer the faster it turns and fading as a spin
slows — and one report on running into either end, the same end stop every slider
has.

The drag belongs to the round face and track. A finger landing in the square's
corners is the page's, so a knob in a scrolling column does not stop it scrolling.

**Tap the face to type a value**, for when a turn is too coarse for the number
wanted — asked for from a phone as *"tap value to edit"*. The readout becomes a
field in its own style, holding the value with all of it selected, over a decimal
keyboard. Done, Enter or tapping away sets it: read in the reader's own digits and
decimal separator, kept inside `valueRange` and put on the nearest step. Something
that is not a number leaves the value as it was; Escape puts it back.
An `editable` of false turns it off.

The field holds **the value itself**, in `valueRange`'s units, to as many places as
a step needs. So a readout that shows something else — a 0 to 1 volume written as a
percentage — would offer a number the reader never saw: give such a knob the range
its readout shows, 0 to 100 as above, or don't let it be typed. On iOS the decimal
keyboard has no Done key, so the value is set when the field loses focus.

<!--svelte-->
In Svelte a knob with no figure between its tags can't be typed into: there is no
readout to become the field.
<!--/svelte-->

---

## Accessibility

<!--compose-->
It is operated like a [`Slider`](slider.md), and announced like one: a progress
reading over `valueRange` with its steps, adjustable by assistive technology through
the same `setProgress` action — withheld while disabled, so an inert-looking knob
cannot be moved from under the user.
<!--/compose-->

<!--svelte-->
In Svelte it is an `<input type="range">` underneath, as a [`Slider`](slider.md) is,
so a screen reader can adjust it and a form can send it.
<!--/svelte-->

**From the keyboard**, once focused: the arrow keys move a step (or a hundredth of
the range without steps), Page Up and Page Down a tenth, Home and End to the ends.
Enter or Space opens the value for typing, and Enter sets it and hands focus back
to the knob. The focus ring is round, like the knob. Assistive technology gets the
field as an action, "Edit value" (the theme's string `editValue`).

<!--compose-->
Give it a `contentDescription` naming what it sets, and a `stateDescription` for a
value that is not a percentage.
<!--/compose-->

<!--svelte-->
In Svelte give it an `aria-label` naming what it sets, and a `stateDescription` for a
value that is not a percentage.
<!--/svelte-->

At high contrast the track under the fill becomes `inactive`, the not-yet half of
a pair, and the face's rim, the ticks and the focus ring thicken with the tier.

Under reduced motion a thrown knob stops where it was let go, and a stepped one
sits on its step: it neither leans toward the finger between steps nor springs
onto one when it is let go.
