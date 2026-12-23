# `ReorderableItem`

Drag to reorder, with a state the whole list shares.

For a row that has to leave its list, such as a card moving between a board's
columns or a stop moving to another trip, use a drop list, from
[drag and drop](../drag-and-drop.md).
`ReorderableItem` is simpler. It is for a list whose rows only move within it, and
it reorders live under the finger, not at the drop.

A picked-up row lifts, with a shadow, a scale and an offset. Nothing shows at
rest. The state's `start(index)`, `drag(delta)` and `stop()` are public, so
you can start a drag without the gesture: for a keyboard affordance, or for a test
that needs a row already lifted.

**The shadow belongs to the card, not to the row.** With a `handleIcon` the grip
has its own column and the card has the width that is left, so the shadow is cast
by the card and the grip sits beside it on the list. The scale and the offset are
on the whole row, so the handle travels and grows with what it is holding.

**Reordering happens live, under the finger.** `onMove` fires every time the
dragged row passes another, so your list is always the source of truth and there is
no pending order to reconcile on release.

<!--sample:ReorderableList-->
```kotlin
var stops by remember { mutableStateOf(initial) }
val listState = rememberLazyListState()
val reorder = rememberReorderableState(listState) { from, to ->
    stops = stops.toMutableList().apply { add(to, removeAt(from)) }
}

// One group: a list item's gap between the rows, each in its place.
LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
    itemsIndexed(stops, key = { _, stop -> stop.name }) { index, stop ->
        ReorderableItem(state = reorder, index = index, itemCount = stops.size) {
            ListItem(position = GroupPosition.of(index, stops.size)) { +stop.name }
        }
    }
}
```

<!--sample:ReorderableList-->
```svelte
<script lang="ts">
	import { ListGroup, ListItem, ReorderableItem, ReorderableState } from '@kontour-labs/ui';

	let stops = $state(initial);
	const reorder = new ReorderableState({
		onMove: (from, to) => stops.splice(to, 0, ...stops.splice(from, 1)),
	});
</script>

<!-- One group: a list item's gap between the rows, each in its place. -->
<ListGroup>
	{#each stops as stop, index (stop.name)}
		<ReorderableItem state={reorder} {index} itemCount={stops.length}>
			<ListItem label={stop.name} />
		</ReorderableItem>
	{/each}
</ListGroup>
```

<!--compose-->
**`index` is the row's index in the `LazyColumn`**, and it is what `onMove` is
given. In a list of rows and nothing else that is the row's index in your
collection. With a header item above the rows it is one more, so take the header
off both indices in `onMove` before you move anything.
<!--/compose-->

<!--svelte-->
**In Svelte `index` is the row's index in your array**, whatever else is in the list
with it, and it is what `onMove` is given. Key the `{#each}`, as above, so that a row
keeps its element as it moves.
<!--/svelte-->

An item that is not a `ReorderableItem`, such as a header, a footer or a "load
more", is never where a drag lands. A row carried over one stays where it was, so
`onMove` above is never given an index past the end.

**A `handleIcon` adds a gesture and keeps the other.** The grip picks the row up
the moment it is pressed, because a grip has no scroll to steal. The row stays
draggable on a long press, as it is without a handle. A row that moved as soon as
a finger touched it could never be scrolled past, and the hold also keeps a row
that is a link safe.

**A mouse picks a row up as soon as it moves**, a few dp up or down, because a
mouse has no scroll for the drag to steal. On rows that are also clicked, such as
a sidebar's pages, give `start` as `DragStart.LongPress`. A mouse then holds first, as
a finger does, so a click with a little movement in it opens the page and does not
move it. The grip picks up at once whatever `start` says.

**A row held near either end of the list scrolls it**, as a card in a drop list
does, so a row can be carried past the rows that were on the screen. It scrolls
faster the deeper the row is into the last 64dp. A row picked up beside an edge
does not scroll the list until it has been somewhere else first.

`handleSide` puts the grip at either end. The default is the trailing end, since
the leading end is usually where a row's own icon or avatar is.

**Handles animate in and out from their own side**, and the row's content narrows
with them on the same curve. Moving `handleSide` across animates the old grip out
and the new one in. Under reduced motion the grip fades where it sits, and the
rows a reorder moves take their new places at once.

The grip is decoration and carries no description. Move up and move down are the
accessible route with or without it, so describing it would only add a third,
drag-shaped path for a screen reader.

---

## Accessibility

<!--compose-->
Reordering is exposed as `CustomAccessibilityAction`s, move up and move down, on
each row.
<!--/compose-->

<!--svelte-->
In Svelte each row has a "Move up" and a "Move down" button after it, which are read
out and not drawn. The first row has no way up and the last no way down. The focus
stays on the button after a move, so it can be pressed again.
<!--/svelte-->

They use the same state as the drag. Without them a screen-reader user could not
reorder the list at all. A disabled row offers neither, as it offers no drag.

<!--svelte-->
**In Svelte the Tab key passes those buttons by**, since two for every row would be a
long way through a list, and nothing would show where the focus was. So a sighted
reader with only a keyboard has no way to reorder these rows. Where they need one, put
buttons of your own on the row, or use a [drop list](../drag-and-drop.md), whose grips
the keyboard picks up.
<!--/svelte-->

`moveUpLabel` and `moveDownLabel` are what those moves are called. The defaults
are generic. Where the rows are ordered stops or ranked preferences, use labels
that say so.

**The hold tolerates a finger.** A fingertip is a centimetre wide and rolls as it
presses, so a fingertip's worth of wander is allowed during the hold. A gesture that meant to scroll would have gone further than that by then.

High contrast changes nothing here. A lifted row is marked by its shadow and a 2%
lift at both tiers, and the row it wraps takes the tier as it would anywhere.

Under [reduced motion](../tokens.md#motion) the rows a reorder displaces take
their new places at once, including after a move made without a drag. A grip
turned on or off fades where it sits. The row under the finger follows it at every
setting.
