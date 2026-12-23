# `MultiSelect`

Picks any number; the menu stays open while toggling, because closing after each
choice makes selecting four things take four taps plus four reopenings.

<!--svelte-->
In Svelte, `value` is a `Set` that is never changed in place: each tick gives a new one, so
hold it in `$state.raw`. In a form, each option ticked is sent under the field's `name`.
<!--/svelte-->

<!--sample:MultiSelectBasics-->
```kotlin
val modes = remember { listOf("Train", "Bus", "Ferry", "Tram") }
var chosen by remember { mutableStateOf(setOf("Train", "Bus")) }

// The closed field summarises rather than listing everything: three fit,
// and beyond that it says how many. `summary` overrides that.
MultiSelect(
    value = chosen,
    options = modes,
    onValueChange = { chosen = it },
    label = "Modes",
)
```

<!--sample:MultiSelectBasics-->
```svelte
<script lang="ts">
	import { MultiSelect } from '@kontour-labs/ui';

	const modes = ['Train', 'Bus', 'Ferry', 'Tram'];
	let chosen: ReadonlySet<string> = $state.raw(new Set(['Train', 'Bus']));
</script>

<!--
	The closed field summarises rather than listing everything: three fit,
	and beyond that it says how many. `summary` overrides that.
-->
<MultiSelect bind:value={chosen} options={modes} label="Modes" />
```

**"Other", ticked alongside the options.** As on a [`Select`](select.md),
`onOtherTextChange` ends the menu with "Other", or the words `otherLabel`
gives it. Ticking it closes the menu and
opens a box inside the field's outline to type the rest in, with the options
already ticked left as they are; the closed field adds "Other" to its summary.
Ticked again, it is cleared and `onOtherTextChange(null)` is called.

**Options drawn rather than named.** `optionContent` draws each option's row in
the menu, as on a [`Select`](select.md), and `valueContent`
draws what is ticked in the closed field — given the set, for a stack of faces
or a row of swatches where a summary of names would do less. `summary` is still
what a screen reader hears for it.

The list opens at the first option ticked, and a drag on the open list is the
list's, as on a [`Select`](select.md).

<!--compose-->
A long one is composed as it is shown.
<!--/compose-->

**Reach for a [`ChipGroup`](chip.md) of
`FilterChip`s instead** when the options fit on screen. Chips show the current
selection without being opened, which is most of what a filter bar is for.

---

## Accessibility

<!--compose-->
Everything on [`Select`](select.md), except the one thing that makes it a
different component: its options report **`Role.Checkbox`**, ticked or not,
because any number of them can be on.

The distinction is `MenuItem(multiple = true)`, and it changes what is
announced and nothing that is drawn. Get it wrong and a screen reader tells the
reader that choosing a second option will clear the first — the opposite of what
a multi-select does.
<!--/compose-->

<!--svelte-->
Everything on [`Select`](select.md), except the one thing that makes it a different
component: in Svelte its `listbox` says that it takes more than one
(`aria-multiselectable`), and each option says whether it is ticked. Without that, a
screen reader tells the reader that choosing a second option will clear the first, which
is the opposite of what a multi-select does.
<!--/svelte-->

The keys are a select's. Enter and Space tick or untick the option the keyboard is
on and leave the list open, as a click does; opened from the keyboard, the focus
goes to the first option ticked. Escape closes the list and gives the focus back
to the field.

The closed field announces `summary`, which by default lists up to three and then
says how many. That is a deliberate ceiling: a field that read out nine selected
modes every time it took focus would be unusable.

Where the exact set matters, show it as chips beside the field rather than
lengthening the summary — chips can be reviewed one at a time and removed
individually.

At high contrast the field's border is drawn thicker in the enhanced scheme's
colours, and a `Filled` or `Plain` field gains one it has at no other tier. The menu's
border becomes the near-ink `outline`, and both it and the ticks beside the
chosen options are drawn thicker.

Under reduced motion the menu fades in beside the field rather than scaling out
of it, the chevron turns without its overshoot, and a tick draws in over 150ms
rather than 220. No option shrinks on a press, at any setting.
