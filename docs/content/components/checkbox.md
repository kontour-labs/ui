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

The tick is a line that *strokes itself on* along its path rather
than fading in, with the box springing up to meet it. Two frames of personality
on a control people tap dozens of times a session.

<!--compose-->
`onCheckedChange` is nullable, and passing `null` makes the checkbox **inert but
still stateful** — the enclosing row owns the click and the checkbox is there to
show state. It is not the same as `enabled = false`, which says the choice is
unavailable.

Inert still means it announces `Role.Checkbox` and its tick. That matters inside
a [`SelectionRow`](selection-row.md) that opens a choice, which is `clickable`
rather than `toggleable` and so publishes no checked state of its own; without the control
saying it, the row announces as a button with a name and no on or off. All
three controls are checked for it.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<input type="checkbox">`, so `name`, `value` and `required`
do what they do in any form, and it can be ticked before the page's JavaScript has
loaded. Inside a [`SelectionRow`](selection-row.md) it needs no props at all: the
row has the input and the state, and the checkbox only draws them.
<!--/svelte-->

**The box answers the press, not the release.** The tick starts being drawn under
the finger and starts being rubbed out under a press on a ticked box — a third of
the way, so a press-and-slide-off still comes back. `RadioButton` does the same
with its dot. A switch's thumb has stretched like this since it was written; these
two sat still until the value committed, so the same tap read as responsive on one
control and dead on the others. Inside a `SelectionRow` they read the row's press.

<!--compose-->
That is what `LocalRowInteractionSource` was always for.
<!--/compose-->

---

**Its corner is the theme's `mark` shape**, 6dp by default: a ladder compressed below the default takes it down with it, and none takes it above 6dp, since a checkbox with a corner of half its side is a circle and reads as a radio button.

## Accessibility

<!--compose-->
`Role.Checkbox` with a `toggleableState`, so a screen reader announces checked,
unchecked or — for [`TriStateCheckbox`](tri-state-checkbox.md) — indeterminate.

In a browser under Compose 1.12 this is announced as a button, with no state —
see [In the browser](../accessibility.md#in-the-browser).
<!--/compose-->

<!--svelte-->
In Svelte the browser announces it, as a checkbox that is checked, not checked or,
for [`TriStateCheckbox`](tri-state-checkbox.md), mixed.
<!--/svelte-->

<!--compose-->
A bare checkbox has no name. Put it in a [`SelectionRow`](selection-row.md) with
`onCheckedChange = null`, so the row carries the click, the role and the label
and there is one target rather than two. A checkbox that stands alone — over a
table, in a toolbar — takes `contentDescription`, its name for a screen reader;
leave it `null` in a row, or the name is read twice.
<!--/compose-->

<!--svelte-->
In Svelte a bare checkbox has no name either. Put it in a
[`SelectionRow`](selection-row.md), or in a `<label>` with its words, so there is
one target rather than two. A checkbox that stands alone, over a table or in a
toolbar, takes `aria-label`.
<!--/svelte-->

The touch target is the minimum regardless of the box's drawn size, which is why
a checkbox in a dense list still meets it.

The box's outline and its tick are drawn at the theme's border widths, so at
high contrast both thicken with the tier. Nothing else about it changes.

Under reduced motion the tick still draws itself on and the box still grows
slightly to meet it, but over a short tween with no overshoot.
