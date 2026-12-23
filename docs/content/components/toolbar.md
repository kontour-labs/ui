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

A floating surface holding actions, over content it does not belong to — the
controls over the map.

**Deliberately thin**: a `Surface` with a row in it. It earns its place the way
[`Card`](card.md) does, by fixing the elevation, shape, padding and
traversal semantics in one place so a second toolbar does not grow a second set
of numbers.

**Its corners are concentric with what it holds**, and now by derivation rather
than by coincidence. Concentric means the outer radius is the inner one plus the
gap between them, so the bar's shape is the buttons' own `control` shape with the
ring of space added back.

<!--compose-->
`ToolbarDefaults.Shape` is `Theme.shapes.control.outset(ContentPadding)`: the
buttons' shape resolved against the box they are drawn on, and `outset` is what
adds the gap.
<!--/compose-->

<!--svelte-->
In Svelte that is worked out in CSS from the theme's `control` shape and the bar's
`contentPadding`, so a change to either keeps the two curves parallel.
<!--/svelte-->

Sharing the bare `control` token used to be enough, because two uncapped capsules
gave the outer radius as half the bar's height and the inner as half a button's,
and a button inset by the content padding top and bottom is shorter by exactly
twice it. Capping the capsule ends that, and the failure is invisible in the
token: a 56dp bar and a 44dp button both stop at 18, so the ring stays 6dp along
every straight edge and **closes to nothing at the corners**. Derived, the bar
comes out at 24 where its buttons are at 18, whatever the padding, the height or
the buttons turn out to be.

It got here the long way — a pill, then one rung up the size scale when a
`ButtonGroup`'s 8dp corners were found poking *through* the pill's curve, then
the bare token again once the children became capsules. This is the first version
that says what it means.

**It is not a [`TopBar`](top-bar.md).** A top bar is *part of* the
screen — it holds the title and sits at the top. A toolbar floats **over**
content that is not its own, which is why it has a shadow and rounded corners
and a top bar has neither. If it is the screen's chrome, it is a top bar.

There is no translucent one for a live map: see
[adaptive](adaptive.md#there-is-no-portable-backdrop-blur--for-a-floating-bar) — there is no
portable backdrop blur.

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

For a strip that belongs *beside* the thing it acts on rather than under it — map
zoom controls, a canvas's tools. Everything is shared with the horizontal bar:
the shape, the elevation, the padding, the traversal group, and the bar owning
its children's touch targets.

<!--compose-->
**A separate composable rather than an `orientation` parameter**, because the
axis changes the slot's type: a bar laid out in a column hands its content a
`ColumnScope`, and one function cannot offer both without handing out a scope
that lies about one of them. `HorizontalDivider` and `VerticalDivider` are the
same call made for the same reason.

`arrangement` is the one parameter that differs — an `Arrangement.Vertical`,
defaulting to the same `xxs` gap the horizontal bar uses. Pass
`Arrangement.spacedBy(…, Alignment.Bottom)` for a bar that hangs from the top of
a taller space.
<!--/compose-->

<!--svelte-->
In Svelte both bars are flex boxes, with the theme's `xxs` between their controls,
so their layout is CSS: `style="gap: 0; justify-content: space-between"`.
<!--/svelte-->

**`ToolbarDivider` follows the axis by itself**, drawing a vertical rule in a
horizontal bar and a horizontal one in a vertical bar. It reads the bar it is
inside, so there is nothing to pass and nothing to get wrong.

<!--compose-->
Its size token is `ToolbarDefaults.DividerLength` — a length rather than a height,
because it is the divider's height in one bar and its width in the other.
<!--/compose-->

---

## Accessibility

<!--compose-->
An `isTraversalGroup`, and `minTouchTarget` reserved on the row rather than per
button — the same arrangement as [`ButtonGroup`](button-group.md), for the same
reason.
<!--/compose-->

<!--svelte-->
In Svelte it is a `role="group"`, to name with an `aria-label`, and `minTouchTarget`
is reserved on the bar rather than per button: the same arrangement as
[`ButtonGroup`](button-group.md), for the same reason.
<!--/svelte-->

Every item is an icon button and needs its own accessible name.
`ToolbarDivider` is presentational and carries none.

A floating toolbar sits over content. Where it is over something scrollable, that
content needs padding to match, or the rows underneath it can never be read.

At high contrast the toolbar takes an edge: its only boundary is otherwise its
shadow, and a shadow does not change between tiers. `ToolbarDivider` thickens
with the tier.

The toolbar itself does not move, so reduced motion changes nothing about it.
The buttons in it keep their tonal wash on a press and lose the shrink, as
buttons do everywhere.
