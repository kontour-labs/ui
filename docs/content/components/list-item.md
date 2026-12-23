# `ListItem`

*Also on this page: `ListGroup`.*

<!--sample:ListItemBasics-->
```kotlin
LazyColumn {
    // A section puts a list item's gap between the rows and hands each its
    // position, which rounds the outside corners of the group and leaves
    // the seams square, so a run of rows reads as one block.
    listSection(stops, key = { it.name }) { stop, position ->
        ListItem(
            onClick = { openStop(stop.name) },
            position = position,
        ) {
            leading { +Tabler.Outline.Bus }
            +stop.name
            supporting { +"${stop.routes} routes" }
            trailing { +Tabler.Outline.ChevronRight }
        }
    }
}
```

<!--sample:ListItemBasics-->
```svelte
<script lang="ts">
	import { groupPosition, Icon, ListItem } from '@kontour-labs/ui';
	import { IconBus, IconChevronRight } from '@tabler/icons-svelte-runes';
</script>

<!-- `position` rounds the outside corners of the group and leaves the seams
	square, so a run of rows reads as one block. -->
<div style="display: grid; gap: var(--k-list-item-spacing)">
	{#each stops as stop, index (stop.name)}
		<ListItem
			label={stop.name}
			supporting="{stop.routes} routes"
			position={groupPosition(index, stops.length)}
			onclick={() => openStop(stop.name)}
		>
			{#snippet leading()}<Icon icon={IconBus} />{/snippet}
			{#snippet trailing()}<Icon icon={IconChevronRight} />{/snippet}
		</ListItem>
	{/each}
</div>
```

<!--compose-->
The builder is `ListItemScope`, and the bare `+` is the row's headline — see
[`dsls.md`](../dsls.md) for the whole vocabulary. `overline`, `supporting`,
`leading` and `trailing` are the other slots.
<!--/compose-->

<!--svelte-->
In Svelte `label` is the row's headline, and `overline`, `supporting`, `leading` and
`trailing` are the rest. Each is a string or a snippet. With an `href` the row is a
link.
<!--/svelte-->

**A group of rows is one object, not a stack of cards.** Only the outside corners
of a group round; the ones facing a neighbour get a hairline. `GroupPosition`
carries that, and working it out from the index and the count gets the one-item case right — which is the
case a three-item example in a catalog never exercises and every settings screen
with a single row hits immediately.

<!--compose-->
`ListGroup` counts the rows for you, so there is no position to pass. Its
builder is composable: a row's text can be read from the theme where the row is
written, `item("Departs", supporting = Theme.formats.time(departure))`. Besides
`item`, it takes `setting` for a [`SelectionRow`](selection-row.md) that opens a
choice, `split` for a [`SplitListItem`](split-list-item.md), and
`item { position -> … }` for any row of your own that takes a `position`.

`GroupPosition.of(index, count)` is what gives a row of your own its position.
<!--/compose-->

<!--svelte-->
In Svelte `groupPosition(index, count)` gives a row its `position`. Put
`--k-list-item-spacing` between the rows, as above, for the hairline.
<!--/svelte-->

**Rows default to a *sunken* ground.** In this scheme `surface` and `background`
are the same white, so a row drawn on `surface` is invisible on a page and a
group of them reads as loose text.

<!--compose-->
`role` defaults to `Role.Button` and is a parameter, because a row can be a
button, a radio option or a plain block of text depending on what it is for.

> A disabled `ListItem` used to drop its `clickable` entirely. The callback could
> not fire, so it looked right — but the node then had no role and no disabled
> flag, and a disabled row announced as plain text with no way to tell it was
> unavailable rather than broken. It keeps the modifier and passes
> `enabled = false` now.
<!--/compose-->

<!--svelte-->
In Svelte a row with an `onclick` is a real `<button>` and one with an `href` a real
`<a>`, so a disabled row is still announced as one that is unavailable. `role` is for
a row that is one of a set: `radio`, `checkbox`, `option`.
<!--/svelte-->

**Laying rows out**: the gap between them is the group's, and the space round a
list is yours.
[Patterns](../patterns.md#a-list-the-groups-hairline-and-no-gap-of-your-own) has
which is which.

---

## Accessibility

<!--compose-->
`role` is the parameter that decides what this announces, and it is worth
choosing rather than accepting: `Role.Button` for a row that navigates,
`Role.RadioButton` for one of a set, `Role.Checkbox` for one that toggles.

The row carries the click and the role, and any control inside it takes
`onClick = null` — otherwise there are two targets for one thing, and the smaller
one is the control. That is the rule that runs through
[`SelectionRow`](selection-row.md) and [`RadioGroup`](radio-group.md).
<!--/compose-->

<!--svelte-->
In Svelte the row's words are the control, and its press covers the whole row. So
`trailing` can hold a switch or a button of its own, which is a second target with a
name of its own. Where the control only shows the row's state, give the row the
`role` and `selected`, and it is one target: `selected` is announced as checked,
selected or the current page, whichever the role calls for.
<!--/svelte-->

`label`, `supporting` and `overline` merge into one announcement in reading
order. `leading` and `trailing` icons say nothing: what one means
belongs in the row's text.

<!--compose-->
**A description inside a clickable row can take the row's name.** The row is one
merged node, and a merged node that holds both a child's `contentDescription`
and the row's text is named by the description where the platform prefers one —
in the browser a status row announced its uptime bars, "90 days: 99.35% up",
instead of its service. So a graphic inside a row carries no description of its
own; what it says goes into the row's text, `supporting { +"99.35% up over 90
days" }`, where it is read after the label rather than in place of it. An
[`Avatar`](avatar.md) in `leading` and a [`Badge`](badge.md) on it already
behave: the avatar says no name — it is nearly always the row's title — and the
badge and the avatar's status dot are said as text, in the row's reading order.
<!--/compose-->

<!--svelte-->
In Svelte an [`Avatar`](avatar.md) in `leading` says no name, since it is nearly
always the row's title already, and a [`Badge`](badge.md) on it and the avatar's
status dot are read with the row's words. `trailing` is not part of the row's name.
Where it is a string, it is read after it.
<!--/svelte-->

At high contrast every row takes an edge in the scheme's `outline`, because its
sunken ground is too close to the page to say where a row ends, and a selected
row also takes an accent outline round its tint. The focus ring is thicker and a
press's wash stronger.

Reduced motion changes nothing here, because nothing moves: a row never shrinks
when pressed, at any setting, and the tonal wash is the whole of its feedback.
