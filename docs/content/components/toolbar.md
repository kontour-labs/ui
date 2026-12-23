# `Toolbar`

*Also on this page: `VerticalToolbar`, `ToolbarDivider`.*

<!--sample:ToolbarBasics-->
```kotlin
Toolbar {
    ButtonGroup {
        item(
            onClick = { zoomOut() },
            contentDescription = "Zoom out",
            icon = Tabler.Outline.Minus,
        )
        item(onClick = { zoomIn() }, contentDescription = "Zoom in", icon = Tabler.Outline.Plus)
    }
    ToolbarDivider()
    IconButton(icon = Tabler.Outline.Stack, contentDescription = "Map layers", onClick = { openLayers() })
}
```

<!--sample:ToolbarBasics-->
```svelte
<script lang="ts">
	import { ButtonGroup, ButtonGroupItem, IconButton, Toolbar, ToolbarDivider } from '@kontour-labs/ui';
	import { IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
</script>

<Toolbar aria-label="Map">
	<ButtonGroup aria-label="Zoom">
		<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
		<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	</ButtonGroup>
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" onclick={openLayers} />
</Toolbar>
```

A floating surface that holds actions, over content it does not belong to, such as the
controls over a map.

It is a `Surface` with a row in it. Like [`Card`](card.md), it fixes the elevation,
shape, padding and traversal semantics in one place, so that every toolbar has the
same ones.

**Its corners are concentric with what it holds.** Concentric means the outer radius
is the inner one plus the gap between them, so the bar's shape is the buttons' own
`control` shape with the ring of space added back.

<!--compose-->
`ToolbarDefaults.Shape` is `Theme.shapes.control.outset(ContentPadding)`: the buttons'
shape resolved against the box they are drawn on, with the gap added by `outset`.
<!--/compose-->

<!--svelte-->
In Svelte that is worked out in CSS from the theme's `control` shape and the bar's
`contentPadding`, so a change to either keeps the two curves parallel.
<!--/svelte-->

The bare `control` token is not enough, because the capsule's radius is capped. A 56dp
bar and a 44dp button both stop at 18, so the ring would stay 6dp along every straight
edge and close to nothing at the corners. Derived, the bar comes out at 24 where its
buttons are at 18, and it stays concentric whatever the padding, the height or the
buttons are.

A fixed size from the scale is not enough either: a `ButtonGroup`'s 8dp corners once
poked through the curve of a pill-shaped bar.

**It is not a [`TopBar`](top-bar.md).** A top bar is part of the screen: it holds the
title and sits at the top. A toolbar floats over content that is not its own, so it
has a shadow and rounded corners and a top bar has neither. If it is the screen's
chrome, use a top bar.

There is no translucent toolbar for a live map, because there is no portable backdrop
blur: see
[adaptive](adaptive.md#there-is-no-portable-backdrop-blur--for-a-floating-bar).

---

## `VerticalToolbar` — the same bar, down the side

<!--sample:VerticalToolbarBasics-->
```kotlin
VerticalToolbar {
    IconButton(icon = Tabler.Outline.Plus, contentDescription = "Zoom in", onClick = { zoomIn() })
    IconButton(icon = Tabler.Outline.Minus, contentDescription = "Zoom out", onClick = { zoomOut() })
    ToolbarDivider()
    IconButton(icon = Tabler.Outline.Stack, contentDescription = "Map layers", onClick = { openLayers() })
}
```

<!--sample:VerticalToolbarBasics-->
```svelte
<script lang="ts">
	import { IconButton, ToolbarDivider, VerticalToolbar } from '@kontour-labs/ui';
	import { IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
</script>

<VerticalToolbar aria-label="Map">
	<IconButton icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	<IconButton icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" onclick={openLayers} />
</VerticalToolbar>
```

Use it for a strip that belongs beside the thing it acts on, such as map zoom controls
or a canvas's tools. Everything is shared with the horizontal bar: the shape, the
elevation, the padding, the traversal group, and the bar owning its children's touch
targets.

<!--compose-->
**It is a separate composable, without an `orientation` parameter**, because the axis
changes the slot's type. A bar laid out in a column hands its content a `ColumnScope`,
and one function cannot offer both scopes without being wrong about one of them.
`HorizontalDivider` and `VerticalDivider` are separate for the same reason.

`arrangement` is the one parameter that differs. It is an `Arrangement.Vertical`, and
defaults to the same `xxs` gap the horizontal bar uses. Pass
`Arrangement.spacedBy(…, Alignment.Bottom)` for a bar that hangs from the top of a
taller space.
<!--/compose-->

<!--svelte-->
In Svelte both bars are flex boxes, with the theme's `xxs` between their controls,
so their layout is CSS: `style="gap: 0; justify-content: space-between"`.
<!--/svelte-->

**`ToolbarDivider` follows the axis by itself**: a vertical rule in a horizontal bar
and a horizontal one in a vertical bar. It reads the bar it is inside, so there is
nothing to pass.

<!--compose-->
Its size token is `ToolbarDefaults.DividerLength`. It is called a length because it is
the divider's height in one bar and its width in the other.
<!--/compose-->

---

## Accessibility

<!--compose-->
The toolbar is an `isTraversalGroup`, and `minTouchTarget` is reserved on the row and
not per button, as in a [`ButtonGroup`](button-group.md) and for the same reason.
<!--/compose-->

<!--svelte-->
In Svelte it is a `role="group"`, to name with an `aria-label`. `minTouchTarget` is
reserved on the bar and not per button, as in a [`ButtonGroup`](button-group.md) and
for the same reason.
<!--/svelte-->

Every item is an icon button and needs its own accessible name.
`ToolbarDivider` is presentational and carries none.

A floating toolbar sits over content. Where that content scrolls, give it padding to
match, or the rows underneath can never be read.

At high contrast the toolbar takes an edge, because its only other boundary is its
shadow and a shadow does not change between tiers. `ToolbarDivider` thickens with the
tier.

The toolbar itself does not move, so reduced motion changes nothing about it.
The buttons in it keep their tonal wash on a press and lose the shrink, as
buttons do everywhere.
