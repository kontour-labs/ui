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
The builder is `ListItemScope`, and the bare `+` is the row's headline.
`overline`, `supporting`, `leading` and `trailing` are the other slots.
[`dsls.md`](../dsls.md) has the whole vocabulary.
<!--/compose-->

<!--svelte-->
In Svelte `label` is the row's headline, and `overline`, `supporting`, `leading` and
`trailing` are the rest. Each is a string or a snippet. With an `href` the row is a
link.
<!--/svelte-->

**A group of rows reads as one object.** Only the outside corners of a group are
round, and the rows inside it are a hairline apart. `GroupPosition` says which
place a row has. Work it out from the index and the count, so that a group of
one row is right too.

<!--compose-->
`ListGroup` counts the rows for you, so there is no position to pass. Its
builder is composable, so a row's text can be read from the theme where the row
is written: `item("Departs", supporting = Theme.formats.time(departure))`.
Besides `item`, it takes:

- `setting`, for a [`SelectionRow`](selection-row.md) that opens a choice;
- `split`, for a [`SplitListItem`](split-list-item.md);
- `item { position -> … }`, for any row of your own that takes a `position`.

`GroupPosition.of(index, count)` gives a row of your own its position.
<!--/compose-->

<!--svelte-->
In Svelte put the rows in a `ListGroup`. It leaves the hairline between them, and
each row works out its own corners from where it is, so there is no position to pass:

```svelte
<ListGroup>
	{#each stops as stop (stop.name)}
		<ListItem label={stop.name} onclick={() => openStop(stop.name)} />
	{/each}
</ListGroup>
```

Any of the library's rows can go in it: a [`SelectionRow`](selection-row.md), a
[`SplitListItem`](split-list-item.md), a [`TextFieldListItem`](text-field-list-item.md),
an [`ExpandingListItem`](expanding-list-item.md). So can a row inside something else,
such as [`SwipeActions`](swipe-actions.md) or a
[`ReorderableItem`](reorderable-item.md). A [`ListSection`](list-section.md) does the
same under a title.

In a layout of your own, `groupPosition(index, count)` gives a row its `position`, and
the gap is `--k-list-item-spacing`, as in the example at the top.
<!--/svelte-->

**Rows default to a sunken ground.** In this scheme `surface` and `background`
are the same white, so a row drawn on `surface` would be invisible on a page, and
a group of them would read as loose text.

<!--compose-->
`role` defaults to `Role.Button`. It is a parameter because a row can be a
button, a radio option or a plain block of text, depending on what it is for.

> A disabled `ListItem` keeps its `clickable` and passes `enabled = false`, so it
> keeps its role and is announced as unavailable. Without them it would be
> announced as plain text.
<!--/compose-->

<!--svelte-->
In Svelte a row with an `onclick` is a real `<button>` and one with an `href` is a
real `<a>`, so a disabled row is still announced as unavailable. `role` is for a
row that is one of a set: `radio`, `checkbox`, `option`.
<!--/svelte-->

**Laying rows out**: the gap between rows belongs to the group, and the space
round a list is yours to set.
[Patterns](../patterns.md#a-list-the-groups-hairline-and-no-gap-of-your-own)
explains both.

---

## Accessibility

<!--compose-->
`role` decides what the row announces, so choose it: `Role.Button` for a row that
navigates, `Role.RadioButton` for one of a set, `Role.Checkbox` for one that
toggles.

The row carries the click and the role, and any control inside it takes
`onClick = null`. Otherwise there are two targets for one thing, and the control
is the smaller one. [`SelectionRow`](selection-row.md) and
[`RadioGroup`](radio-group.md) follow the same rule.
<!--/compose-->

<!--svelte-->
In Svelte the row's words are the control, and its press covers the whole row. So
`trailing` can hold a switch or a button, which is a second target with a name of
its own. Where the control only shows the row's state, give the row the `role` and
`selected` instead, and it is one target. `selected` is announced as checked,
selected or the current page, whichever the role calls for.
<!--/svelte-->

`label`, `supporting` and `overline` merge into one announcement in reading
order. `leading` and `trailing` icons say nothing, so put what an icon means in
the row's text.

<!--compose-->
**A description inside a clickable row can replace the row's name.** The row is
one merged node. Where such a node holds both a child's `contentDescription` and
the row's text, some platforms name it by the description. In the browser, a
status row whose uptime bars were described as "90 days: 99.35% up" announced that
and not its service. So give a graphic inside a row no description, and put what
it says in the row's text, `supporting { +"99.35% up over 90 days" }`, where it is
read after the label.

An [`Avatar`](avatar.md) in `leading` and a [`Badge`](badge.md) on it already do
this. The avatar says no name, since the name is nearly always the row's title.
The badge and the avatar's status dot are said as text, in the row's reading
order.
<!--/compose-->

<!--svelte-->
In Svelte an [`Avatar`](avatar.md) in `leading` says no name, since it is nearly
always the row's title already. A [`Badge`](badge.md) on it and the avatar's
status dot are read with the row's words. `trailing` is not part of the row's
name. Where it is a string, it is read after the name.
<!--/svelte-->

At high contrast every row takes an edge in the scheme's `outline`, because its
sunken ground is too close to the page to show where a row ends. A selected row
also takes an accent outline round its tint. The focus ring is thicker and a
press's wash is stronger.

Reduced motion changes nothing here, because nothing moves. A row never shrinks
when pressed, at any setting: the tonal wash is its only feedback.
