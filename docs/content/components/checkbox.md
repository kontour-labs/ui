# `Checkbox`

<!--sample:CheckboxBasics-->
```kotlin
var notify by remember { mutableStateOf(false) }

Checkbox(checked = notify, onCheckedChange = { notify = it })
```

<!--sample:CheckboxBasics-->
```svelte
<script lang="ts">
	import { Checkbox } from '@kontour-labs/ui';

	let notify = $state(false);
</script>

<Checkbox aria-label="Notify me about delays" bind:checked={notify} />
```

The tick is a line that draws itself along its path instead of fading in, and
the box springs up to meet it.

<!--compose-->
`onCheckedChange` is nullable. Passing `null` makes the checkbox inert but still
stateful: the enclosing row owns the click, and the checkbox shows the state. It
is not the same as `enabled = false`, which says the choice is unavailable.

An inert checkbox still announces `Role.Checkbox` and its tick. That matters
inside a [`SelectionRow`](selection-row.md) that opens a choice. Such a row is
`clickable`, not `toggleable`, so it publishes no checked state of its own. If
the control didn't say it, the row would be announced as a button with a name
and no on or off. The same is true of all three controls.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<input type="checkbox">`, so `name`, `value` and `required`
do what they do in any form, and it can be ticked before the page's JavaScript has
loaded. Inside a [`SelectionRow`](selection-row.md) it needs no props at all: the
row has the input and the state, and the checkbox only draws them.
<!--/svelte-->

**The box answers the press, before the release.** A press starts drawing the
tick, or starts rubbing it out on a ticked box. It goes a third of the way, so
sliding off before letting go still puts it back. `RadioButton` does the same
with its dot, and a switch's thumb stretches under a press. Inside a
`SelectionRow` they read the row's press.

<!--compose-->
The row passes its press down through `LocalRowInteractionSource`.
<!--/compose-->

---

**Its corner is the theme's `mark` shape**, 6dp by default. A theme whose shapes
are squarer than the default makes it smaller too. No theme takes it above 6dp:
a checkbox with a corner of half its side is a circle, and reads as a radio
button.

## Accessibility

<!--compose-->
It has `Role.Checkbox` with a `toggleableState`, so a screen reader announces
checked, unchecked or, for [`TriStateCheckbox`](tri-state-checkbox.md),
indeterminate.

In a browser under Compose 1.12 this is announced as a button, with no state.
See [In the browser](../accessibility.md#in-the-browser).
<!--/compose-->

<!--svelte-->
In Svelte the browser announces it, as a checkbox that is checked, not checked or,
for [`TriStateCheckbox`](tri-state-checkbox.md), mixed.
<!--/svelte-->

<!--compose-->
A bare checkbox has no name. Put it in a [`SelectionRow`](selection-row.md) with
`onCheckedChange = null`, so the row carries the click, the role and the label,
and there is one target instead of two. A checkbox that stands alone, over a
table or in a toolbar, takes `contentDescription`, its name for a screen reader.
Leave it `null` in a row, or the name is read twice.
<!--/compose-->

<!--svelte-->
In Svelte a bare checkbox has no name either. Put it in a
[`SelectionRow`](selection-row.md), or in a `<label>` with its words, so there
is one target instead of two. A checkbox that stands alone, over a table or in a
toolbar, takes `aria-label`.
<!--/svelte-->

The touch target is the minimum size whatever size the box is drawn, so a
checkbox in a dense list still meets it.

The box's outline and its tick are drawn at the theme's border widths, so at
high contrast both thicken with the tier. Nothing else about it changes.

Under reduced motion the tick still draws itself on and the box still grows
slightly to meet it, but over a short tween with no overshoot.
