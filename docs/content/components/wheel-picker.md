# `WheelPicker`

**It can be dragged with a mouse.** On a desktop a list answers only touch and the
scroll wheel. That is right for a list and wrong for a drum, which people take
hold of and turn.

<!--sample:WheelPickerBasics-->
```kotlin
val platforms = remember { listOf("Platform 1", "Platform 2", "Platform 3") }
var index by remember { mutableStateOf(1) }

WheelPicker(
    items = platforms,
    selectedIndex = index,
    onSelectedIndexChange = { index = it },
    itemLabel = { it },
)
```

<!--sample:WheelPickerBasics-->
```svelte
<script lang="ts">
	import { WheelPicker } from '@kontour-labs/ui';

	const platforms = ['Platform 1', 'Platform 2', 'Platform 3'];
	let index = $state(1);
</script>

<WheelPicker items={platforms} bind:selectedIndex={index} aria-label="Platform" />
```

A scrolling drum, for any list of values. `TimePicker` is three of these.

**The ends give.** A drum that stopped dead at its first or last row would seem
to have broken. Pushed past an end, the drum follows the finger a row or so
further, each pixel moving it less than the last, and springs back when the
finger lifts. A flick that reaches an end carries on into the same give and
bounces back. Neither selects anything: the stretch is only drawn, and the
caller hears nothing of it.

<!--svelte-->
In Svelte the drum is the browser's own scroller, so a finger, a trackpad and a mouse's
wheel turn it with the momentum the reader is used to. What a finger feels at an end is the
browser's too. The give described here is for a mouse's drag, and for a drag that began on
a [`WheelSelect`](wheel-select.md)'s field.
<!--/svelte-->

Set `infinite` and there are no ends. Choose it by whether the values
wrap: hours and months do, a list of countries does not.

**The value is the row in the band**, which is the row whose centre is nearest
the drum's.

**Tapping a row you can see turns the drum to it**, on both kinds, so a mouse
user doesn't have to drag it by exactly two rows. **A tap on a drum that is
still turning catches it** on the row in the middle, whichever row the finger is
on, as a hand on a spinning wheel would.

The container handles the tap, and the rows are not targets of their own. Making
each row one would turn a 24-hour drum into 24 stops for a
screen reader and a keyboard, where the control should be one value with a state
description.

That turn is silent. It crosses every row on the way, but no finger crossed
them, so there is no buzz per row.

**Use a [`Select`](select.md) instead** inside a form. A drum is right when the
value is one of a long ordered run and the user is adjusting it. A select is
right when they are choosing from a list.

**When it stops.** `onSelectedIndexChange` follows every row the drum passes.
`onSelectedIndexChangeFinished` comes once it has come to rest after the reader
turned it: a flick and its settle, or a tapped row turning in. Put anything that
should happen once there. Setting `selectedIndex` from code does not call it.

---

## What it refuses

`visibleItems` must be odd, so a row can sit in the centre. `itemHeight` must be
greater than zero. Anything else throws.

Every position on the drum is derived by dividing by the row height, so none
would give NaN and a picker that could not be scrolled.

An empty `items` list is not refused: it draws nothing, as a list that has not
loaded should.

## Accessibility

The wheel reports the centred item as its value, so a screen reader announces what
the picker has settled on and not the scroll position.

<!--compose-->
The value is its `stateDescription`.
<!--/compose-->

<!--svelte-->
In Svelte it is a `spinbutton`, with the row's words as its value. Give it an `aria-label`,
because "14" says nothing about what it is fourteen of.
<!--/svelte-->

**It is one stop for the keyboard, and turns from it.** Up and Down turn it a
row back or on, round the ends of an `infinite` drum and stopping at the ends of
one that has them. Page Up and Page Down turn it a drum's face of rows, and Home
and End go to the first and last. Typing turns to the next row that begins with
what was typed, letters typed together being one word: "17" on an hour drum is
five in the afternoon.

Each key turns the drum as a tapped row does, so the rows are seen to go by,
`onSelectedIndexChange` hears each, and `onSelectedIndexChangeFinished` hears it
come to rest once. A drum that is clicked takes the keys. It draws its focus
ring only when the focus came from the keyboard: inside the band, round the row
the keys turn.

<!--compose-->
**A screen reader can turn it**, as an adjustable control. The rows are its
range and the centred row is where it is, so a swipe up or down on iOS, or the
volume keys under TalkBack, moves it a row. It still says the row's words, not a
number.
<!--/compose-->

`itemLabel` is what gets announced, so return something speakable. `"08"` reads
as "zero eight" and is what a clock wants visually.

<!--compose-->
Where the two disagree, the component drawing the wheel should give it a spoken form.
<!--/compose-->

A wheel is a scroll gesture with a lot of stops. Where the set is long, a
[`Select`](select.md) is reachable in one gesture and a wheel is not.

**At large type the rows grow with it.** A row is `itemHeight` or its line of
text with a little room, whichever is taller. So past about 1.3 times the type
the default 40dp rows grow and don't clip their words. A
[`WheelSelect`](wheel-select.md) beside it grows the same.

At high contrast the band behind the chosen row gains an edge, and the rows
either side stay legible: the neighbours fade to 0.75 of the ink and those
beyond to 0.6, where the standard tier goes to 0.45 and 0.2.

Under reduced motion the drum still follows the finger, and its rows keep the
curve that is how a wheel reads. The give at the ends, and every turn of an
`infinite` wheel, settle over a short tween without overshoot. A finite wheel's
turn to a tapped row, and its settle after a mouse drag, arrive at once.

<!--compose-->
A flick into an end stops there, without the bounce.
<!--/compose-->
