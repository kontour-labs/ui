# `ExpandingListItem`

<!--sample:ExpandingListItemBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

// One group: the expanding row takes its place in it like any other.
ListGroup {
    item(label = "Elizabeth Quay", supporting = "3 routes")
    item { position ->
        ExpandingListItem(
            expanded = open,
            onExpandedChange = { open = it },
            position = position,
            chevron = Tabler.Outline.ChevronDown,
            header = {
                leading { +Tabler.Outline.Bus }
                +"Perth Underground"
                supporting { +"4 platforms" }
            },
        ) {
            item(label = "Platform 1", supporting = "Mandurah line")
            item(label = "Platform 2", supporting = "Joondalup line")
        }
    }
}
```

<!--sample:ExpandingListItemBasics-->
```svelte
<script lang="ts">
	import { ExpandingListItem, Icon, ListGroup, ListItem } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- One group: the expanding row takes its place in it like any other. -->
<ListGroup>
	<ListItem label="Elizabeth Quay" supporting="3 routes" />
	<ExpandingListItem label="Perth Underground" supporting="4 platforms" bind:expanded={open}>
		{#snippet leading()}<Icon icon={IconBus} />{/snippet}
		<ListItem label="Platform 1" supporting="Mandurah line" />
		<ListItem label="Platform 2" supporting="Joondalup line" />
	</ExpandingListItem>
</ListGroup>
```

A row that opens onto more rows.

<!--compose-->
The header takes a `ListItemScope`, so it is written like any other row. The body
takes the same `ListGroupScope` as a [`ListGroup`](list-item.md), so its children
are rows too.
<!--/compose-->

<!--svelte-->
In Svelte the header is the row's own `label`, `supporting`, `overline` and
`leading`, as on a [`ListItem`](list-item.md), and the rows it opens onto are its
children.
<!--/svelte-->

**The header and its children join into one run.** Shut, the header has the shape
`position` gives it. Open, it becomes the first of a longer run: its bottom
corners square off, the children take the middle, and the last child rounds off
the bottom.

<!--compose-->
The children come from a scope so that the component can work out those positions.
With bare `ListItem`s you would have to compute them yourself.
<!--/compose-->

<!--svelte-->
In Svelte each row works out its own place, so the children take no `position`, and
an `{#each}` can add and take away as many as it likes.
<!--/svelte-->

**Use [`Accordion`](accordion.md) instead** when what opens is arbitrary
content. The two are alike except for what they hold:

| | `ExpandingListItem` | `Accordion` |
|---|---|---|
| Header | A `ListItem` | Its own header, in a `ListItem`'s shape |
| Body | More rows | Anything |
| In a `ListGroup` | Continues the run | Sits in it as a foreign object |

An empty body draws no chevron and does not respond to a tap, because there is
nothing to open.

<!--svelte-->
In Svelte, leave the children out altogether where you know there are none, and it
is a plain row. One whose `{#each}` turns out to be empty draws no chevron either,
but a screen reader still calls it something that opens.
<!--/svelte-->

---

## Accessibility

<!--compose-->
Whenever the row can open, it is a `Role.Button` with a `stateDescription` of
`expandedLabel` / `collapsedLabel`, so it announces whether it is expanded.

A row that does not open reports no state, and that is how a reader tells the two
apart. So do not give every row the parameter "for consistency".

Collapsed content is not composed and is not in the tree.
<!--/compose-->

<!--svelte-->
In Svelte it is the browser's own `<details>` and `<summary>`, so the browser says
whether it is open, and it opens before the page's JavaScript has loaded. A plain
[`ListItem`](list-item.md) reports no such state, and that is how a reader tells the
two apart.

Collapsed rows are not read out. Finding a word in the page finds it in them all the
same, and opens the row.
<!--/svelte-->

As with [`Accordion`](accordion.md), put nothing essential inside one.

At high contrast the header, a [`ListItem`](list-item.md), takes the tier's edge,
and so do the rows under it when they are `ListItem`s. A selected one is outlined
in the accent as well. Both are drawn at the tier's thicker line.

Under reduced motion the rows take their room at once and fade in, and they fade
out before the room closes, so they do not push what is below them. The chevron
turns without its overshoot. A row has no press-shrink at either setting.

<!--compose-->
The header's corners change over `fast`.
<!--/compose-->

<!--svelte-->
In Svelte the header's corners change at once.
<!--/svelte-->
