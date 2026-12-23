# `ButtonGroup`

*Also on this page: `VerticalButtonGroup`.*

<!--sample:ButtonGroupBasics-->
```kotlin
ButtonGroup {
    item(onClick = { zoomOut() }, contentDescription = "Zoom out", icon = Tabler.Outline.Minus)
    item(
        onClick = { recentre() },
        contentDescription = "Recentre",
        icon = Tabler.Outline.CurrentLocation,
    )
    item(onClick = { zoomIn() }, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
}
```

<!--sample:ButtonGroupBasics-->
```svelte
<script lang="ts">
	import { ButtonGroup, ButtonGroupItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
</script>

<ButtonGroup aria-label="Map">
	<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
	<ButtonGroupItem icon={IconCurrentLocation} aria-label="Recentre" onclick={recentre} />
	<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
</ButtonGroup>
```

The buttons sit flush and only the outside corners round — the same treatment
[`GroupPosition`](list-item.md) gives a group of rows. That is the
whole visual idea: three separate buttons say "three things", one joined group
says "one thing, three ways".

<!--compose-->
It is a **builder**, not a row of `Button`s, because each button's shape depends
on how many there are — which is not known until they have all been declared.
Note that the builder collects rather than composes, so a `@Composable` helper
cannot be called inside it; hoist the value first.
<!--/compose-->

<!--svelte-->
In Svelte each action is a `ButtonGroupItem`, with an `icon` and an `aria-label`,
or with words between its tags. The group gives it its size, its variant and its
corners. The corners are worked out in CSS from where a button is among its
neighbours, so items can come and go in an `{#if}`.
<!--/svelte-->

### Not a `SegmentedControl`

They look almost identical and mean opposite things:

| | `ButtonGroup` | [`SegmentedControl`](segmented-control.md) |
|---|---|---|
| Each item is | an action | an option |
| Something is selected | no | always exactly one |
| Announced as | a button | a radio button |
| Pressing one | does something | changes a value |

A segmented control with no selection is broken; a button group with a selection
is a segmented control wearing the wrong clothes. **If the row answers a
question, it is a segmented control.**

### Not a `TopBar`'s `actions`

That slot holds the *screen's* actions, separated from each other. This is a
cluster that belongs together — zoom in and zoom out — and the joining is what
says so. A [`TopBar`](top-bar.md) can hold one of these in its slot.

Any single action can be disabled without the others, which is what lets a
cluster grey a button rather than hide it. A cluster that changes width as you
use it is worse than one with a greyed button in it.

### Stacked: `VerticalButtonGroup`

The same group turned on its side, for a cluster that lives down the edge of
something — a map's zoom controls, a canvas's tools:

<!--sample:VerticalButtonGroupBasics-->
```kotlin
VerticalButtonGroup {
    item(onClick = { zoomIn() }, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
    item(onClick = { zoomOut() }, contentDescription = "Zoom out", icon = Tabler.Outline.Minus)
}
```

<!--sample:VerticalButtonGroupBasics-->
```svelte
<script lang="ts">
	import { ButtonGroupItem, VerticalButtonGroup } from '@kontour-labs/ui';
	import { IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
</script>

<VerticalButtonGroup aria-label="Zoom">
	<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
</VerticalButtonGroup>
```

Only the top of the first button and the bottom of the last round, and the seams
run across. Every button takes the width of the widest, so a column of labelled
buttons is one straight-sided shape rather than a ragged stack. The first action
is on top in either layout direction: reading order down a column does not
mirror.

<!--compose-->
`GroupPosition.shape` takes the `orientation` for anyone building the same shape
by hand.
<!--/compose-->

---

## Accessibility

<!--compose-->
The group is an `isTraversalGroup`, so its buttons are read together rather than
being interleaved with whatever is beside them on screen — in a row or a column.
<!--/compose-->

<!--svelte-->
In Svelte the group is a `role="group"`. Give it an `aria-label` that says what its
buttons are about, "Zoom", which a screen reader says on the way in.
<!--/svelte-->

Every item needs an accessible name, because a group of icon buttons is a
row of controls with no text in it. "Zoom out", "Recentre", "Zoom in" — not
"minus", "target", "plus", which describe the glyph rather than the action.

The group reserves the theme's `minTouchTarget` once — in height for a row, in width for a
column — rather than each button reserving it and centring inside — which is what keeps the buttons flush against
each other without any of them shrinking below the minimum.

At high contrast each button takes the edge its variant takes at that tier —
with the default `Tertiary`, every button is outlined — and the focus ring
thickens.

Under [reduced motion](../tokens.md#motion) a pressed button keeps its tonal
wash and does not shrink. Nothing else in the group moves.
