# `RadioGroup`

<!--sample:RadioGroupBasics-->
```kotlin
var mode by remember { mutableStateOf(Mode.Fastest) }

RadioGroup(
    options = Mode.entries,
    value = mode,
    onValueChange = { mode = it },
) { option ->
    +option.displayName
    leading { +option.icon }
    supporting { +option.explanation }
}
```

<!--sample:RadioGroupBasics-->
```svelte
<script lang="ts">
	import { Icon, RadioGroup } from '@kontour-labs/ui';
	import { IconArrowsRightLeft, IconBolt, IconWalk } from '@tabler/icons-svelte-runes';

	const modes = ['Fastest', 'Fewest changes', 'Least walking'] as const;
	let mode: (typeof modes)[number] = $state('Fastest');
</script>

{#snippet bolt()}<Icon icon={IconBolt} />{/snippet}
{#snippet arrows()}<Icon icon={IconArrowsRightLeft} />{/snippet}
{#snippet walk()}<Icon icon={IconWalk} />{/snippet}

<RadioGroup
	aria-label="Which trip to show first"
	options={modes}
	bind:value={mode}
	option={(it) =>
		({
			Fastest: { label: it, supporting: 'Shortest total travel time', leading: bolt },
			'Fewest changes': { label: it, supporting: 'Fewer transfers, possibly slower', leading: arrows },
			'Least walking': { label: it, supporting: 'Shortest distance on foot', leading: walk },
		})[it]}
/>
```

**Use `RadioGroup`, not loose buttons.** The group owns the selection, so a
screen reader can announce "option 2 of 5", and two options can never be
selected at once.

<!--compose-->
It is generic in the option type, so you keep your own enum or data class and
don't map to strings and back. You fill each row through the same
`ListItemScope` every other row in the library uses: `+` for the label,
`leading {}` for an icon, `supporting {}` for the line underneath.

The `trailing` slot is not yours. The group fills it with the radio button after
your block runs.
<!--/compose-->

<!--svelte-->
In Svelte `options` are whatever you have, strings or objects. `option` says
what each one's row says: its `label`, and `supporting`, `overline` and
`leading` where it has them, each a string or a snippet. An option that is a
string needs no `option` at all. The end of the row is not yours: the radio
button goes there.

`value` can be `undefined`, for none chosen yet. In a form give it a `name`, and an
`optionValue` where the options aren't text.
<!--/svelte-->

**Use a `RadioGroup` instead of a [`Select`](select.md)** when there are three
or four options and room to show them. A select hides its options behind a tap,
which is worth it only when showing them would crowd the screen. Above roughly a
dozen, use `Combobox`, so the user can type instead of scrolling.

---

## Accessibility

<!--compose-->
The group owns the selection, so it can apply `selectableGroup()`, and a screen
reader announces the position within the set: "2 of 5". It also makes two
selected at once impossible. A `value` of `null` is none, for a choice not made yet.

In a browser under Compose 1.12 this is announced as a button, with no state.
See [In the browser](../accessibility.md#in-the-browser).

Each row is a [`SelectionRow`](selection-row.md) with `role = Role.RadioButton`,
and the button inside takes `onClick = null`. So the whole row is the target,
and there is exactly one of them.
<!--/compose-->

<!--svelte-->
In Svelte the group is a `radiogroup` of the browser's own radios with one name
between them. A screen reader says the position within the set, "2 of 5", the
arrow keys move the choice, and Tab goes past the whole group. Give the group an
`aria-label`, or an `aria-labelledby` with the id of its heading.

Each row is a [`SelectionRow`](selection-row.md) with one input in it, so the whole
row is the target and there is exactly one of them.
<!--/svelte-->

`supporting` is part of the option's announcement. Put the consequence of the
choice there, not in a footnote below the group.

At high contrast each button's ring is drawn at the theme's strong border width,
which thickens with the tier, in the enhanced scheme's colours. The rows draw no
line of their own, so nothing else changes.

Under reduced motion the dot still grows and shrinks, including the third of the
way it moves while a press is held, but over a short tween without the spring's
overshoot. The row never shrinks on a press, at any setting.
