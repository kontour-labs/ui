# `Stepper`

<!--sample:StepperBasics-->
```kotlin
var adults by remember { mutableStateOf(1) }

Stepper(
    value = adults,
    onValueChange = { adults = it },
    contentDescription = "Adults",
    valueRange = 1..9,
)
```

<!--sample:StepperBasics-->
```svelte
<script lang="ts">
	import { Stepper } from '@kontour-labs/ui';

	let adults = $state(1);
</script>

<Stepper aria-label="Adults" bind:value={adults} valueRange={[1, 9]} />
```

<!--compose-->
A bounded count with a button at each end. `format` renders the number, for
units: `format = { if (it == 1) "1 bag" else "$it bags" }`.
<!--/compose-->

<!--svelte-->
A bounded count with a button at each end. In Svelte `format` writes the number, for
units: ``format={(it) => (it === 1 ? '1 bag' : `${it} bags`)}``.
<!--/svelte-->

**Each button disables on its own at its end of `valueRange`.** A `+` that looks
live and does nothing would mislead, so it is drawn greyed and announced as
unavailable too.

A button also disables when its `step` would overshoot. With a range of 0 to 10
and a `step` of 4, the button is dead at 8. It doesn't clamp to 10, which the
step sequence never contains.

<!--compose-->
**The number between the buttons is not its own node.** It is the control's
`stateDescription`, so a screen reader says "Adults, 2" and doesn't offer an
unlabelled "2" between two buttons.
<!--/compose-->

<!--svelte-->
**The number between the buttons is said as it changes.** In Svelte it is a live
region, so a press on `+` is answered with "2" and the focus stays on the button.
<!--/svelte-->

**`animateValue` rolls the digit** instead of replacing it. Use it when the
number is the whole content and the user is the one changing it, so the roll
shows that their press did it. It is off by default because a stepper inside a
long form is one of several things moving. Under reduced motion it does nothing.

**Use a [`Slider`](slider.md) instead** when the number is approximate and the
range is wide. A stepper is for a count someone knows exactly and will change by
one or two: nobody taps `+` thirty times.

---

## What it refuses

`valueRange` must not be empty. If it is, the stepper throws, naming itself and
the range. A range that ends one short of a count is empty whenever the count is
zero: a full flight, an out-of-stock line, an empty basket.

<!--compose-->
`0 until count` is how such a range is usually written.
<!--/compose-->

It throws because a stepper over no values is a control with nothing to do. If
the count can be zero, decide at the call site whether to show the stepper at
all.

## Accessibility

<!--compose-->
`contentDescription` names the whole control and is required, because `+` and
`−` say nothing about what they are adjusting. The current value is the
control's `stateDescription`, so a screen reader says "Adults, 2".

The number's own text is cleared from the tree, because the row already
announces it as its state. The `−` and `+` remain real, separately reachable
buttons carrying `decrementLabel` and `incrementLabel`.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` names the whole control and is required, because `+` and `−`
say nothing about what they are adjusting. The control is a group of that name, with
two real buttons in it called what `decrementLabel` and `incrementLabel` say.
<!--/svelte-->

What `format` returns is announced as well as drawn, so use it to say the unit.

At high contrast the `−` and `+` buttons, which are tertiary, gain an edge round
their sunken fill, disabled or not.

Under reduced motion the buttons do not shrink on a press, and with
`animateValue` the digits change in place instead of rolling.
