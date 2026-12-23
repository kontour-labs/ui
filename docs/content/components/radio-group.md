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

**Use `RadioGroup` rather than loose buttons.** Owning the selection there is
what makes them one group, and so what makes a screen
reader announce "option 2 of 5". It also makes the invalid state of two
selected unrepresentable.

<!--compose-->
It is generic in the option type, so the caller keeps their own enum or data
class rather than mapping to strings and back, and fills each row through the
same `ListItemScope` vocabulary every other row in the library uses — `+` for
the label, `leading {}` for an icon, `supporting {}` for the line underneath.

That slot replaced a `label: (T) -> String` with a `supporting: ((T) -> String?)?`
beside it, which was two thirds of the scope reimplemented as parameters and
could not hold the third: **an option could not carry an icon at all.** The
`trailing` slot is not yours — the group fills it with the radio button after
your block runs, because that button is what makes the row an option rather
than a list row.
<!--/compose-->

<!--svelte-->
In Svelte `options` are whatever you have, strings or objects, and `option` says
what each one's row says: its `label`, and `supporting`, `overline` and `leading`
where it has them, each a string or a snippet. An option that is a string needs no
`option` at all. The end of the row is not yours: the radio button goes there.

`value` can be `undefined`, for none chosen yet. In a form give it a `name`, and an
`optionValue` where the options aren't text.
<!--/svelte-->

**Reach for a `RadioGroup` above a [`Select`](select.md)** when
there are three or four options and room to show them. A select hides its
options behind a tap, a cost worth paying only when showing them would crowd the
screen. Above roughly a dozen, use `Combobox` so the user can type rather than
scroll.

---

## Accessibility

<!--compose-->
Owning the selection at the group rather than at each button is what lets it
apply `selectableGroup()`, which is what makes a screen reader announce the
position within the set — "2 of 5". It also makes the invalid states, two
selected or none, unrepresentable.

In a browser under Compose 1.12 this is announced as a button, with no state —
see [In the browser](../accessibility.md#in-the-browser).

Each row is a [`SelectionRow`](selection-row.md) with `role = Role.RadioButton`
and the button inside taking `onClick = null`, so the whole row is the target and
there is exactly one of them.
<!--/compose-->

<!--svelte-->
In Svelte the group is a `radiogroup` of the browser's own radios with one name
between them, so a screen reader says the position within the set, "2 of 5", the
arrow keys move the choice, and Tab goes past the whole group. Give the group an
`aria-label`, or an `aria-labelledby` with the id of its heading.

Each row is a [`SelectionRow`](selection-row.md) with one input in it, so the whole
row is the target and there is exactly one of them.
<!--/svelte-->

`supporting` is part of the option's announcement. Put the consequence of the
choice there rather than in a footnote below the group.

At high contrast each button's ring is drawn at the theme's strong border width, which
thickens with the tier, in the enhanced scheme's colours. The rows draw no line
of their own, so nothing else changes.

Under reduced motion the dot still grows and shrinks, including the third of the
way it moves while a press is held, but over a short tween without the spring's
overshoot. The row never shrinks on a press, at any setting.
