# `Chip`, `FilterChip`, `InputChip`

*Also on this page: `ChipGroup`.*

Chips are for things that come in sets. A single chip on a screen should usually
be a small button.

| | |
|---|---|
| `Chip` | Presses like a button |
| `FilterChip` | On or off, and shows which. `selected` + `onSelectedChange` |
| `InputChip` | Something the user entered, with a remove button. `onRemove` + `removeLabel` |

<!--sample:FilterChipGroup-->
```kotlin
var active by remember { mutableStateOf(setOf(Mode.Fastest)) }

ChipGroup {
    Mode.entries.forEach { mode ->
        FilterChip(
            selected = mode in active,
            onSelectedChange = { on ->
                active = if (on) active + mode else active - mode
            },
            selectedIcon = Tabler.Outline.Check,
        ) {
            +mode.displayName
        }
    }
}
```

<!--sample:FilterChipGroup-->
```svelte
<script lang="ts">
	import { ChipGroup, FilterChip, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
	let active = $state(['fastest']);
</script>

<ChipGroup role="group" aria-label="Show">
	{#each modes as mode (mode.id)}
		<FilterChip
			selected={active.includes(mode.id)}
			onSelectedChange={(on) => (active = on ? [...active, mode.id] : active.filter((id) => id !== mode.id))}
			selectedIcon={theme.icons.check}
		>
			{mode.name}
		</FilterChip>
	{/each}
</ChipGroup>
```

A selected `FilterChip` fills with the accent container, takes the accent for
its label, and drops the outline it wears unselected.

<!--compose-->
**The tick is opt-in**, through `selectedIcon`. Pass one and it expands in and
pushes the label across, so a filter bar feels responsive when you press several
in a row. There is no default because the library ships no glyphs: the icon set
is yours.
<!--/compose-->

<!--svelte-->
**The tick is opt-in**, through `selectedIcon`, and in Svelte the theme's own is
`useTheme().icons.check`. Pass one and it expands in and pushes the label
across, so a filter bar feels responsive when you press several in a row.
<!--/svelte-->

Pass one when it matters which chips are on. Without it only colour shows the
selection. That is legible, but people scan a filter bar more than they read it,
and a tick is easier to pick out.

**A chip whose label is replaced can cross-fade to the new one.** Give
`contentKey` whatever the label is derived from. When "Perth Station" becomes
"Undo" once the filter is cleared, the two cross-fade while the chip resizes
between them. Without a key the swap happens between frames, because the label
arrives as content and there is nothing to compare.

It has to be the same chip on both sides of the change. An `InputChip` swapped
for a plain `Chip` cannot morph into it, however the key is set: what animates
is one chip's content.

`InputChip`'s `removeLabel` is required and names the remove button: "Remove
Perth Station", not "Remove". A bare "Remove" in a row of five chips tells a
screen-reader user nothing about which one goes. The remove button is a separate
target with its own description, so a screen reader offers "Perth Station" and
"Remove Perth Station" as distinct actions.

Under a finger the remove button's target is the platform's minimum wide, 48dp
on Android and 44 on iOS and in Svelte, with the cross at the chip's end. It is
as tall as the chip, so the chip grows wider and not taller than the chips
beside it. Under a mouse it is the 24dp it is drawn.

### A count at the end

```kotlin
FilterChip(selected = buses, onSelectedChange = { buses = it }) {
    +"Buses"
    tag { +"3" }
}
```

<!--sample:FilterChipCount-->
```svelte
<script lang="ts">
	import { ChipTag, FilterChip } from '@kontour-labs/ui';

	let buses = $state(true);
</script>

<FilterChip bind:selected={buses}>Buses <ChipTag>3</ChipTag></FilterChip>
```

This puts a small tag at the end of the chip, inside its pill: a count of what
the filter would show, or "New". It goes last, and the chip brings its end in
for it, so the tag's round end sits as far from the chip's as from its top and
bottom.

A `Neutral` tag, the default, is a step off the chip's own ground. Any other
tone is that tone's solid colour, which on a selected chip reads against the
accent tint. On a disabled chip it is grey, whatever its tone.

It is part of the chip, not a [`Tag`](tag.md) placed in it. A `Tag` is a label
of its own to a screen reader, so a chip holding one would be two stops, "Buses"
and then "3". The chip's tag is read with it, as "Buses, 3".

`ChipGroup` wraps onto new lines. It doesn't scroll horizontally, because a
scrolling row hides options off the edge of the screen.

<!--svelte-->
In Svelte say what the group is of, with `role="group"` and an `aria-label`. The
space between the chips is its `gap`, in your own CSS.
<!--/svelte-->

---

## Accessibility

<!--compose-->
The three components have three roles. `Chip` is `Role.Button`. `FilterChip` is
`Role.Checkbox`, because a filter is on or off. `InputChip`'s remove button is a
separate button with `removeLabel` as both its `onClickLabel` and its icon
description.
<!--/compose-->

<!--svelte-->
The three components have three roles. In Svelte `Chip` is a `<button>`, or a
link where it has an `href`. `FilterChip` is a checkbox, because a filter is on
or off, and takes a `name` and a `value` in a form. `InputChip`'s remove button
is a button of its own, called what `removeLabel` says. The chip beside it is
only words, unless it has an `onclick`.
<!--/svelte-->

`removeLabel` matters: an input chip without one is a chip a user can
add and never take off.

The selected tick is decorative and cleared: the role announces the state, and
the icon doesn't. A tag is read as part of the chip, after its label.

At high contrast a `FilterChip`'s border is drawn thicker, and a selected one
keeps an edge in the accent round its tint. `Chip` and `InputChip` take an edge,
because their sunken fill is otherwise barely apart from the page at this tier.
An input chip's remove button shows a focus ring of its own when the keyboard is
on it.

Under reduced motion no chip shrinks on a press. A filter chip's tick still
grows in beside the label and pushes it across, but over a short tween without
the overshoot. A keyed chip whose label changes takes its new width at once.
Colour changes are the same short fade at every setting.
