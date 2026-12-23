# `WheelSelect`

**A field that opens into a wheel.** Closed, it is a field like a
[`Select`](select.md)'s, with the same frame, label, helper and error. Tap it and a
[`WheelPicker`](wheel-picker.md) grows out of it, above and below, with the value in
the middle row where the field's value was. The value changes as each row reaches the
middle.

<!--sample:WheelSelectBasics-->
```kotlin
var passengers by remember { mutableStateOf(2) }

// A tap opens the wheel over the field; a drag up or down on the closed
// field turns it straight away, and it folds back once it comes to rest.
WheelSelect(
    value = passengers,
    options = (1..9).toList(),
    onValueChange = { passengers = it },
    label = "Passengers",
)
```

<!--sample:WheelSelectBasics-->
```svelte
<script lang="ts">
	import { WheelSelect } from '@kontour-labs/ui';

	let passengers = $state(2);
</script>

<!-- A press opens the wheel over the field. A drag up or down on the closed field turns it at once, and it closes when it comes to rest. -->
<WheelSelect bind:value={passengers} options={[1, 2, 3, 4, 5, 6, 7, 8, 9]} label="Passengers" />
```

### Two ways in

**A tap opens it, and it stays open.** Turn it, tap a row to bring it to the
middle, and close it by tapping the value in the middle, tapping anywhere else,
or going back.

**A drag turns it straight away.** Put a finger on the closed field and move it up or
down. The wheel opens around the finger and follows it, with the same tick at each
row, the same give at either end and the same fling onto a row as when a finger is on
the drum itself.

Once no finger is on it and the drum is at rest, it waits a moment, so the value it
landed on can be read among its neighbours, then folds back into the field. **A finger
back on the wheel within that moment keeps it open** for another flick, as many as a
long list needs, and the wait starts again after the last. A tap that catches the drum
still turning stops it on the row in the middle and does not choose it.

The drag is quicker for someone who knows what they want. The tap is easier to find.

**The drag takes the page's scroll.** A vertical drag that starts on the field turns
the wheel instead of scrolling the page, as a slider's sideways drag stays with the
slider inside a pager. That can be wrong in a long scrolling form. With
`dragToPick` off the field opens only on a tap.

<!--svelte-->
In Svelte only up and down is the wheel's. A finger that sets off sideways is still the
page's.
<!--/svelte-->

### When to use it

Use it instead of a `Select` when the options are an ordered run, such as a count, a
size or a duration, and the usual change is a step or two either way. A list of
unrelated names reads better as a menu, and a long one as a [`Combobox`](combobox.md).

`infinite` wraps the wheel round, for something cyclic such as minutes or
months. The `WheelPicker` page says why a list of names should not wrap.

**Where it opens** depends on the room around it. The open wheel is as wide as the
field. Where there is room above and below, it opens about the field, with the chosen
row where the field's value was and its rows either side.

Near the top or the foot of the window it opens away from that edge instead, below or
above, as a [`Select`](select.md)'s menu picks its side. The value stays on the field,
and the rest of the wheel runs to the side with room. Half of the next row shows on
the other side, fading out, to say the wheel goes on that way too. Only where neither
side has room does it move off the field to fit. A drag on the field turns it the same
however it opened.

Like every select it is outlined by default, and the `Plain` variant takes the box
away: see [`Select`](select.md).

It shares `SelectState` with `Select`, so an app can open or close it from
elsewhere.

**`onValueChange` follows every row the wheel turns past**, which is what the field
shows. Put a save, a request or a toast in `onValueChangeFinished`, which comes once
the wheel has stopped: a flick through twenty stops is one call, not twenty. A value
set by the caller does not call it.

<!--svelte-->
In Svelte the field is the browser's own `<select>` until the page's JavaScript has loaded,
so it works from the start. With a `name` it sends what `optionValue` says of the option
chosen.
<!--/svelte-->

---

## Accessibility

<!--compose-->
The closed field is a `Role.DropdownList` named by its `label` and announcing the
current value, like a `Select`'s.
<!--/compose-->

<!--svelte-->
In Svelte the closed field is a `combobox` named by its `label` and announcing the
current value, like a `Select`'s. It says that it opens a dialog, which is the panel
the wheel is in.
<!--/svelte-->

The open wheel is a `WheelPicker`, and announces its
value the same way. The drag is only a shortcut for a finger. A screen reader opens
the wheel by activating the field, and works it as any other wheel.

From the keyboard the field turns the value itself, open or closed, as a select does
on a desktop. Up and Down move a row, Page Up and Page Down a wheel's face, and Home
and End go to the first and last. Escape folds an open wheel. The wheel in the panel
follows and takes no focus of its own, so Tab goes on to the next field and not into a
panel that folds itself away.

At high contrast the field's frame thickens with the tier, as every field's
does. The open wheel's panel takes the overlay border, and its selection band
takes the edge the `WheelPicker` gains at that tier.

Under reduced motion the wheel does not grow out of the field: it appears at full
height and fades in, and folds away by fading out. It still turns under the finger and
settles on a row, with a short settle and no overshoot at the ends.
