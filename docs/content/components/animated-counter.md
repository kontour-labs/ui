# `AnimatedCounter`

<!--sample:AnimatedCounterBasics-->
```kotlin
AnimatedCounter(value = minutesAway, format = { "$it min" })
```

<!--sample:AnimatedCounterBasics-->
```svelte
<script lang="ts">
	import { AnimatedCounter } from '@kontour-labs/ui';
</script>

<AnimatedCounter value={minutesAway} format={(it) => `${it} min`} />
```

For a figure that changes while the user is looking at it: minutes to the next bus,
an unread count, a fare as options are added. A number that simply swaps is easy to
miss. One that rolls shows that it changed, with no highlight or flash to undo a
moment later.

**Only the digits that changed move.** "14 min" to "13 min" rolls one column. The
`1` does not move and neither does " min", so the reader sees which part changed.
Digits roll **up** when the number grows and **down** when it shrinks, so counting
down to a departure looks like a departure board.

**The row does not change width as it counts.** Every digit cell is the width of the
widest digit in the current font. The theme's face draws `1` at 23px and `0` at
42px, so a counter laid out naturally would drag whatever is beside it along.
Non-digits keep their natural width, since they do not change.

<!--compose-->
The cells are a dozen separate nodes, so the row carries the whole formatted string
as its own description and the cells are cleared. Otherwise a screen reader would
announce "one", "four", "space", "m", "i", "n". The width of a cell is measured once
for each style.
<!--/compose-->

<!--svelte-->
In Svelte the cells are hidden from a screen reader, which is given the whole
formatted string instead. Otherwise it would read "one", "four", "space", "m",
"i", "n".
<!--/svelte-->

---

**`warnBefore` shakes the digits before a number falls.** It is off by default, and
it only acts on a **decrease**. A rise is good news and arrives at once. A fall is a
seat gone, a balance spent or a minute lost, and may need a warning.

A drop holds the old number and shakes the digits that are about to change for
`warnBefore`, and then rolls. So the drawn number lags the hoisted `value` for
exactly that long, which is why the warning is opt-in.

**The shake lasts for the whole of `warnBefore`.** It starts on the frame the fall
is noticed, and its last leg lands on centre as the roll begins, with no pause at
either end. **About 450ms is the length to ask for**, which is two there-and-backs
at the tremor's natural rhythm. The rhythm is held near constant and the number of
cycles follows the duration, so a longer warning is more shaking, not slower
shaking. It stops reading as an announcement somewhere around the third cycle.

**Only the digits that are going to move shake**, so the reader sees which part of
the figure is about to change. The positions are compared **right-aligned**. When
1000 falls to 999, three digits change and a leading 1 goes away. Matched from the
left, all four positions would count as moving.

**Every digit about to move trembles the same way.** It bobs up and down by 1.5dp at
90ms, along the line it is about to roll out on. The other digits sit still, so the
number does not seem to slide: 1200 falling to 1199 shakes two columns while two
hold their ground. Where every digit changes, as from 200 to 199, the shake is too
small and quick to look like a slide.

A second drop landing mid-warning restarts nothing. The shake carries on, and the
roll goes to wherever the value has reached, so a value falling every second does
not queue a second of warning per step.

**`hapticWarning` is the warning felt:** a faint rumble for as long as the digits
shake, and a tap as the number lands. Each comes once per warning, since a drop
landing mid-shake is part of the warning already running. A rise that cuts the
warning short stops the rumble and lands without the tap. It is on by default, since
a reader may be about to act on a number that warns. Turn it off to keep the warning
to the eye. Under reduced motion, where nothing shakes, one tap comes at the drop.

<!--compose-->
The shake is an `Animatable` driven between the drop and the roll, not an infinite
transition. An infinite one runs for as long as it is composed, so every counter in
an app would carry a perpetual animation for a warning most of them never give.
<!--/compose-->

---

## Accessibility

<!--compose-->
The announced value is `contentDescription`, defaulting to the text. It is set on
the whole control with every animating digit cleared. Without that a screen reader
would read a column of digits mid-flight, which is neither the old value nor the new
one.

Pass `contentDescription` where the digits are not the sentence: "4 minutes", not
"4".
<!--/compose-->

<!--svelte-->
In Svelte the announced value is the formatted text, never a digit mid-flight. Give
an `aria-label` where the digits are not the sentence: "4 minutes", not "4".
<!--/svelte-->

<!--compose-->
It is not a live region, so it does not announce itself when it changes. Where the
user needs to hear the change, as with a departure time counting down, use
[`RelativeTimeText`](relative-time-text.md), which is one.
<!--/compose-->

<!--svelte-->
In Svelte it is not a live region either, so it does not announce itself when it
changes. Where the user needs to hear the change, put it in an element with
`aria-live="polite"`.
<!--/svelte-->

What is announced follows **what is drawn**, including while a fall is being held.
If the pending number were announced instead, a sighted user of a screen reader
would hear a number they cannot see.

At high contrast the digits take the enhanced scheme's ink, or the `colour`
passed. The counter draws no line of its own, so nothing else changes.

Under reduced motion a changed digit is replaced in place and does not roll.
`warnBefore` is ignored, so a fall is neither held nor shaken: the drawn number and
what is announced follow the value at once. A counter that warns still gives its
haptic tick on a fall.
