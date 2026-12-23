# `RadioButton`

The control on its own. You almost never want this directly — see below.

<!--sample:RadioButtonBasics-->
```kotlin
var mode by remember { mutableStateOf("Train") }

// The row carries the click and the role; the button is passed `null` so it
// is not a second target announcing the same thing. A bare `RadioButton` is
// for a table cell or a custom row — everywhere else, use `RadioGroup`.
SelectionRow(
    selected = mode == "Train",
    onSelectedChange = { mode = "Train" },
    role = Role.RadioButton,
) {
    +"Train"
    leading { RadioButton(selected = mode == "Train", onClick = null) }
}
```

<!--sample:RadioButtonBasics-->
```svelte
<script lang="ts">
	import { RadioButton, SelectionRow } from '@kontour-labs/ui';

	let mode = $state('Train');
</script>

<!--
	The row is the control, and the button in it draws the row's state. A bare
	`RadioButton` is for a table cell or a custom row: everywhere else, use `RadioGroup`.
-->
<SelectionRow
	role="radio"
	name="mode"
	label="Train"
	selected={mode === 'Train'}
	onSelectedChange={() => (mode = 'Train')}
>
	{#snippet leading()}<RadioButton />{/snippet}
</SelectionRow>
```

---

## Accessibility

<!--compose-->
A bare `RadioButton` is not a group, and a group is what a screen reader needs:
[`RadioGroup`](radio-group.md) applies `selectableGroup()`, which is what makes
"option 2 of 5" possible. A column of radio buttons without it is five unrelated
controls that happen to be near each other.

Pass `onClick = null` when the row around it carries the click — otherwise there
are two targets announcing the same thing, and the smaller one is the button.
[`SelectionRow`](selection-row.md) with `role = Role.RadioButton` is the shape
that gets this right. A button with no label beside it takes
`contentDescription`, its name; leave it `null` in a row.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<input type="radio">`, and the same `name` is what makes
several of them one group: the arrow keys go between them, and a screen reader says
"2 of 5". Radio buttons without one are unrelated controls that happen to be near
each other. [`RadioGroup`](radio-group.md) gives them a name and its rows.

Inside a [`SelectionRow`](selection-row.md) with `role="radio"` it needs no props:
the row has the input, and the button draws it. Alone, put it in a `<label>` with
its words, or give it an `aria-label`.
<!--/svelte-->

Selection is one-way: a radio is turned on by pressing
it and off by pressing another, so pressing the selected one does nothing rather
than clearing it.

The ring is drawn at the theme's border widths, so at high contrast it thickens
with the tier. Nothing else about the button changes.

Under reduced motion the dot still grows in and shrinks away, but over a short
tween with no overshoot.
