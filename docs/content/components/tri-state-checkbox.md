# `TriStateCheckbox`

<!--sample:TriStateCheckboxBasics-->
```kotlin
var routes by remember { mutableStateOf(listOf(true, false, false)) }

val state = when {
    routes.all { it } -> ToggleableState.On
    routes.none { it } -> ToggleableState.Off
    else -> ToggleableState.Indeterminate
}

TriStateCheckbox(
    state = state,
    onClick = { routes = List(routes.size) { state != ToggleableState.On } },
)
```

<!--sample:TriStateCheckboxBasics-->
```svelte
<script lang="ts">
	import { TriStateCheckbox } from '@kontour-labs/ui';

	let routes = $state([true, false, false]);

	const all = $derived(routes.every(Boolean));
	const some = $derived(routes.some(Boolean));
</script>

<TriStateCheckbox
	aria-label="Every route"
	state={all ? 'on' : some ? 'indeterminate' : 'off'}
	onclick={() => (routes = routes.map(() => !all))}
/>
```

`Indeterminate` draws a dash, for a parent whose children are
partly selected. Clicking an indeterminate checkbox should select everything,
not clear it — that is the caller's decision, and the common wrong answer.

<!--svelte-->
In Svelte `state` is `'on'`, `'off'` or `'indeterminate'`, and is all the box ever
shows. There is nothing to bind: what a press does is for `onclick` to say.
<!--/svelte-->

---

## Accessibility

<!--compose-->
`Role.Checkbox` with a three-valued `toggleableState`, so the indeterminate state
is announced as indeterminate rather than as unchecked. A parent row that looks
half-ticked and reports "not checked" is worse than no parent row.
<!--/compose-->

<!--svelte-->
In Svelte the indeterminate state is the browser's own, and is announced as mixed
rather than as unchecked. A parent row that looks half-ticked and reports "not
checked" is worse than no parent row.
<!--/svelte-->

The cycle order is on → off → indeterminate only if you write it that way.
Prefer two states for the user's press — on and off — and let indeterminate be
something the *children* produce, which is what it means.

<!--compose-->
The label still belongs on the row. Put it in a
[`SelectionRow`](selection-row.md). A select-all box that stands alone over the
rows it selects — "everything in this area" — has no row to name it, and takes
`contentDescription` instead.
<!--/compose-->

<!--svelte-->
In Svelte put it in a `<label>` with its words, or give it an `aria-label` where it
stands alone over the rows it selects. In a [`SelectionRow`](selection-row.md) it
draws the dash, but the row's own input is only ticked or not, so a screen reader
isn't told that it is partly selected.
<!--/svelte-->

At high contrast the box's outline and the tick or dash inside it are drawn at
the theme's strong border width, which is thicker at this tier, in the enhanced scheme's
colours; so is the focus ring.

Under reduced motion the tick still strokes itself on and the box still grows to
meet it, over a short tween with no overshoot rather than a spring. A press
still draws a third of the mark, and a tick still flattens into the dash.
