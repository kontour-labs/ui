# `Rating`

<!--sample:RatingBasics-->
```kotlin
var rating by remember { mutableStateOf(0f) }

Rating(value = rating, onValueChange = { rating = it }, contentDescription = "Your rating")

// A null callback means read-only, which means not a control at all: no role,
// no touch target, one node saying "Average rating, 4.3 out of 5".
Rating(value = 4.3f, onValueChange = null, contentDescription = "Average rating")
```

<!--sample:RatingBasics-->
```svelte
<script lang="ts">
	import { Rating } from '@kontour-labs/ui';

	let rating = $state(0);
</script>

<Rating aria-label="Your rating" bind:value={rating} />

<!--
	`readonly` means not a control at all: nothing to press or to tab to, and one
	name, "Average rating, 4.3 out of 5".
-->
<Rating aria-label="Average rating" value={4.3} readonly />
```

<!--compose-->
**`onValueChange = null` makes it read-only, and then it is not a control at
all**: no role, no touch target, no click action, one node saying "Average
rating, 4.3 out of 5".

Use it for averages, which most ratings on any screen are. Five silent radio
buttons would give a screen-reader user five things to activate that do nothing.

Interactive, it is a `selectableGroup` of `Role.RadioButton` marks, because the
user picks one of five. Each announces its own value, so "3 out of 5" is a thing
to navigate to and choose.
<!--/compose-->

<!--svelte-->
**In Svelte `readonly` means it is not a control at all**: no radios,
nothing to press or to tab to, one image called "Average rating, 4.3 out of 5".

Use it for averages, which most ratings on any screen are. Five silent radio
buttons would give a screen-reader user five things to activate that do nothing.

Otherwise it is a group of radios, because the user picks one of five. Each
announces its own value, so "3 out of 5" is a thing to navigate to and choose.
<!--/svelte-->

A fractional `value` draws a partly-filled mark and only makes sense read-only,
because a tap cannot mean 3.4. The fill is a hard clip over the empty glyph. A
gradient across a star would fill the points before the body and read as a
smudge.

`icon` and `filledIcon` default to a star outline and a filled star. Pass your
own for a rating of hearts, say.

**Drag across the marks to set the score.** Each mark crossed ticks, so it can
be set without looking, and taps still work. `allowHalf` lets a drag stop on a
half mark: the left half of a mark is `.5`, the right half is whole. It is off
by default, because callers who expect `4` would start getting `3.5`.

**A drag holds its mark under a trembling finger.** It crosses to the next mark,
or half mark, 4dp past the halfway point between the two, so a finger wobbling
at the boundary doesn't flip the score back and forth, ticking each time. A tap
still gives the mark it lands on. Added for 0.5.12.

**A score can be taken back to zero.** Tap the score already given and it
clears, or carry a drag off the start of the row. The tap is decided when the
finger lifts, so a drag that starts there still drags. A quick double tap on a
new score sets it and then clears it. An `allowZero` of false keeps the lowest
score at one mark, for a rating that has to be given.

---

## Accessibility

<!--compose-->
Interactive, it is a `selectableGroup()` of `Role.RadioButton` marks. Activating
the selected mark again clears the score, which is how the keyboard and a screen
reader reach zero. The score is then announced as "0 out of 5".
<!--/compose-->

<!--svelte-->
In Svelte it is a `radiogroup` of the browser's own radios, and the score is the
group's description. Activating the selected mark again clears it, which is how
the keyboard and a screen reader reach zero.
<!--/svelte-->

**The arrows move the score**, a mark at a time, or a half with `allowHalf`, and
the focus goes with it to the mark the score ends in. Right and Up give more,
Left and Down less. In a right-to-left language Left gives more, as the marks
run from the right. Home takes it to the least it may be and End to all of them.

<!--compose-->
Read-only, it is one node with a `stateDescription`: "4.3 out of 5".
<!--/compose-->

<!--svelte-->
In Svelte `readonly` makes it one image, named with its score: "Average rating,
4.3 out of 5".
<!--/svelte-->

The row is the touch target, not each mark. It is at least a target tall, takes
every press itself and turns it into the nearest mark, so the marks can sit
close together.

<!--compose-->
The space between them is `RatingDefaults.Gap`.
<!--/compose-->

<!--compose-->
`contentDescription` names the control. Always give it one: "Your rating" and
"Average rating" are the same five stars and different facts.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` names the control and is required: "Your rating" and
"Average rating" are the same five stars and different facts.
<!--/svelte-->

At high contrast it takes the enhanced scheme's colours and each interactive
mark's focus ring is thicker. Nothing else about it changes. The default marks
already differ in shape as well as colour: a filled star and an outlined one.

Under reduced motion a mark fills over a short tween and settles at full size
without the overshoot. A drag across the marks sets the score as the finger
moves, at every setting.
