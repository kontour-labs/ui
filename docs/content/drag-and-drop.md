# Drag and drop

Anything can be carried, and anything can take it: a card from one column of a
board to another, a stop into a trip, a file onto a bin. There are three parts,
and a type that joins them:

<!--compose-->
- **`DragType<T>`** names what is carried. A source and a target meet only on
  the same type, so a card can never be dropped into a list of stops.
- **`Modifier.dragSource`** makes an element carry a payload, and
  **`Modifier.dropTarget`** with **`rememberDropTargetState`** takes one.
- **`rememberDropListState`**, **`Modifier.dropList`** and **`dragItems`** make
  a lazy list both. Its items can be carried, within it or to another list. It
  also takes drops at a position, and opens room where a card would land.
<!--/compose-->

<!--svelte-->
In Svelte those are:

- **A `DragType`**, made once and shared: `const taskType = new DragType<Task>('task')`.
  A source and a target meet only on the same one, so a card can never be dropped into a
  list of stops. It is the object that has to be the same, and not its name.
- **`{@attach dragSource(…)}`** makes an element carry a payload, and
  **`{@attach dropTarget(state)}`** with a **`DropTargetState`** takes one.
- **`DropListState`**, **`{@attach dropList(state)}`** and **`<DragItems>`** make a list
  both. Its items can be carried, within it or to another list. It also takes drops at a
  position, and opens room where a card would land.
<!--/svelte-->

The thing being carried is drawn above everything, the overlays included. So a card
can be carried out of a sheet and onto the page.

<!--compose-->
The nearest [`OverlayHost`](overlays.md) draws it.
<!--/compose-->

<!--svelte-->
In Svelte it is drawn in the browser's top layer, which nothing on the page can clip or
cover. A list's item is itself what is carried, so it keeps its state and your styles. A
`dragSource` stays where it is, faint, and a picture of it is carried. The
[`OverlayHost`](overlays.md) round the app is what runs the drag.
<!--/svelte-->

Without a host a source cannot be dragged, and says so once in the log.

## Between lists

<!--sample:KanbanColumns-->
```kotlin
val todo = remember { mutableStateListOf(Task(1, "Timetable"), Task(2, "Fares")) }
val done = remember { mutableStateListOf(Task(3, "Maps")) }
val lists = remember { mutableMapOf<DropListState<*>, MutableList<Task>>() }

@Composable
fun TaskLane(title: String, tasks: MutableList<Task>, modifier: Modifier) {
    val scroll = rememberLazyListState()
    // One call per drop: what, where, and where it came from. The lists
    // are yours, and nothing in them moves until this moves it.
    val lane = rememberDropListState(
        listState = scroll,
        type = TaskType,
        items = tasks,
        key = { it.id },
        label = title,
        itemLabel = { it.title },
        onDrop = { drop ->
            lists.getValue(drop.fromList!!).removeAt(drop.fromIndex!!)
            tasks.add(drop.index, drop.payload)
        },
    )
    lists[lane] = tasks
    LazyColumn(state = scroll, modifier = modifier.fillMaxHeight().dropList(lane)) {
        dragItems(lane) { _, task ->
            ListItem {
                +task.title
                trailing { Icon(Tabler.Outline.GripVertical, null, Modifier.dragHandle()) }
            }
        }
    }
}

Row {
    TaskLane("To do", todo, Modifier.weight(1f))
    TaskLane("Done", done, Modifier.weight(1f))
}
```

<!--sample:KanbanColumns-->
```svelte
<script lang="ts">
	import { DragItems, dropList, DropListState, Icon, ListItem } from '@kontour-labs/ui';
	import { IconGripVertical } from '@tabler/icons-svelte-runes';

	class Lane {
		tasks = $state<Task[]>([]);
		// One call per drop: what, where, and where it came from. The arrays
		// are yours, and nothing in them moves until this moves it.
		list: DropListState<Task>;

		constructor(title: string, tasks: Task[]) {
			this.tasks = tasks;
			this.list = new DropListState({
				type: taskType,
				items: () => this.tasks,
				key: (task) => task.id,
				label: title,
				itemLabel: (task) => task.title,
				onDrop: ({ payload, index, fromIndex, fromList }) => {
					lanes.find((lane) => lane.list === fromList)!.tasks.splice(fromIndex!, 1);
					this.tasks.splice(index, 0, payload);
				},
			});
		}
	}

	const lanes = [
		new Lane('To do', [{ id: 1, title: 'Timetable' }, { id: 2, title: 'Fares' }]),
		new Lane('Done', [{ id: 3, title: 'Maps' }]),
	];
</script>

<div style="display: flex; height: 320px">
	{#each lanes as { list } (list.label)}
		<div style="flex: 1; overflow-y: auto" {@attach dropList(list)}>
			<DragItems state={list}>
				{#snippet children(task, _index, drag)}
					<ListItem label={task.title}>
						{#snippet trailing()}<Icon icon={IconGripVertical} {@attach drag.dragHandle} />{/snippet}
					</ListItem>
				{/snippet}
			</DragItems>
		</div>
	{/each}
</div>
```

<!--svelte-->
In Svelte `items` is a function, so that the list always reads what your array holds
now. `<DragItems>` goes inside the element with `dropList` on it, and gives its snippet
the item, its index and a `drag`, which has the `dragHandle` to attach and `isDragging`.
A list runs down or across as its CSS lays it out. Give it a height of its own, or an
empty one leaves nowhere to drop.
<!--/svelte-->

**One call per drop, when it lands.** `onDrop` gets a `DropEvent`: the payload,
the `index` it ends at, and `fromList` and `fromIndex` for where it came from.
The `index` is counted as if the card had already left its own list. So a move
within one list is the remove at `fromIndex` and then the add at `index`, and a move
between two is the remove from one and the add to the other. A thing carried from a
source that isn't a list has neither `fromList` nor `fromIndex`.

Nothing moves in your lists before then, so a drag that is called off has
changed nothing. That keeps cancelling, and undo, simple. A card let go in its
own place is not a drop, and calls nothing.

Move the card in `onDrop`, or soon after: going through a view model is fine.
The carried card waits in its place until your lists show the move, for up to
half a second. Then the card in the list takes over where it is, without fading
in.

**The list makes room as it goes.** A gap opens where the card would land,
measured from the card's centre, and the neighbours slide aside as it moves.

- Over its own list, the gap is the card's own place, moved. It is exactly the
  room the card will take, spacing included, so the cards it passes end up where
  it left them.
- In another list, the gap is the card's width across, so the list puts it where
  it would put the card: at its side padding, or centred. The card lands there,
  across as well as along.
- Carried off its list, the card's place closes up behind it.

Once a card has taken a place, it keeps it until it passes the middle of the
item beyond, where that item now is. So a hand held still does not make the list
twitch.

**A press held on a card picks it up, or a mouse's drag.** A finger's drag is a
scroll until it has held still for a moment, as it is on a reorderable row. The
hold forgives about a fingertip's wander. A press on the item's `dragHandle`
picks it up at once, as does a mouse anywhere on it.

**Items that are also clicked can make a mouse hold too.** A sidebar's pages
open on a click, and a click with a little movement in it should still open the
page. A `start` of `DragStart.LongPress` on the list's items makes a mouse hold before
it picks an item up, as a finger does. A handle still picks up at once.
`DragStart.Immediate` does the opposite, for items with no scroll to steal.

**A card held near the end of a list scrolls it.** The scroll is faster the
deeper the card is into the last 64dp. It builds up over the first moments
there, so a card passing through on its way somewhere does not throw the list. A
card picked up beside an edge does not scroll its list until it has been
somewhere else first.

For another scrolling thing, such as the row of columns a board sits in, use
`Modifier.dragAutoScroll`. The innermost scrolls first.

<!--svelte-->
In Svelte that is `{@attach dragAutoScroll({ orientation: 'horizontal' })}`, on the
element that scrolls.
<!--/svelte-->

**A strip of [document tabs](components/document-tabs.md) is a drop list too**,
laid out as a row. A carried tab moves along the strip and not off it. It stays
between the first tab's start and the last tab's end, flat on the page and on
its line. Its moves are said as "Move left" and "Move right", as any row's are.

<!--compose-->
With `movesBetweenStrips` on, a tab pulled well clear lifts and follows the pointer
anywhere. Carried to within a strip's height of another strip, it is drawn onto that
one and moves along it.
<!--/compose-->

## Any target

<!--sample:DropTargetTrash-->
```kotlin
val tasks = remember { mutableStateListOf(Task(1, "Timetable"), Task(2, "Fares")) }

// Anything can be carried, and anything can take it: a card here, a bin
// there, and the type between them.
val bin = rememberDropTargetState(TaskType, label = "Bin", onDrop = { tasks.remove(it) })
Row {
    for (task in tasks) {
        Card(Modifier.dragSource(TaskType, task, label = task.title)) { Text(task.title) }
    }
    Box(Modifier.dropTarget(bin)) {
        // Its status says when something it would take is over it.
        val over = bin.status == DropStatus.Over
        Icon(Tabler.Outline.Trash, bin.label, tint = if (over) Theme.colours.danger.solid else LocalContentColour.current)
    }
}
```

<!--sample:DropTargetTrash-->
```svelte
<script lang="ts">
	import { Card, dragSource, dropTarget, DropTargetState, Icon, Text } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';

	let tasks = $state<Task[]>([{ id: 1, title: 'Timetable' }, { id: 2, title: 'Fares' }]);

	// Anything can be carried, and anything can take it: a card here, a bin
	// there, and the type between them.
	const bin = new DropTargetState('Bin', {
		type: taskType,
		onDrop: (task) => (tasks = tasks.filter((each) => each.id !== task.id)),
	});
</script>

<div style="display: flex; gap: var(--k-spacing-sm)">
	{#each tasks as task (task.id)}
		<Card {@attach dragSource({ type: taskType, payload: task, label: task.title })}>
			<Text>{task.title}</Text>
		</Card>
	{/each}
	<div {@attach dropTarget(bin)}>
		<!-- Its status says when something it would take is over it. -->
		<Icon icon={IconTrash} aria-label={bin.label} tint={bin.status === 'over' ? 'danger.solid' : undefined} />
	</div>
</div>
```

A target's `status` is one of four:

- `Available` while something it would take is carried elsewhere
- `Over` while something it would take is over it
- `Refused` when `accepts` turns away what is over it
- `Idle` otherwise

Draw from it, with a bin that opens or a column that tints, so a reader can see
where a card can go before they let go of it. A card let go over a refusal, or
over nothing, goes home.

When one target is inside another, the innermost takes the drop. A target in an
overlay outranks the page under it. The page behind a dimmed modal takes
nothing, as it takes no taps.

## From outside the app

A target or a list can also take what is dragged in from outside the app: files
from the desktop or the Files app, and text from another window. Give its state
an `ExternalDrops`, or an `ExternalDrops.files` for files of some types:

<!--sample:ExternalFileDrop-->
```kotlin
val attachments = remember { mutableStateListOf<PickedFile>() }
val scroll = rememberLazyListState()

// Its own rows move within it; files from outside the app land in it too.
val list = rememberDropListState(
    listState = scroll,
    type = AttachmentType,
    items = attachments,
    key = { it.name },
    label = "Attachments",
    itemLabel = { it.name },
    onDrop = { drop ->
        attachments.removeAt(drop.fromIndex!!)
        attachments.add(drop.index, drop.payload)
    },
    external = ExternalDrops.files(FileTypes.of("image/*", ".pdf")) { files, index ->
        // Where it was let go, where the platform says; otherwise the end.
        attachments.addAll(index ?: attachments.size, files)
    },
)
LazyColumn(state = scroll, modifier = Modifier.dropList(list)) {
    dragItems(list) { _, file -> ListItem { +file.name } }
}
```

<!--sample:ExternalFileDrop-->
```svelte
<script lang="ts">
	import { DragItems, dropList, DropListState, ExternalDrops, FileTypes, ListItem, type PickedFile } from '@kontour-labs/ui';

	let attachments = $state.raw<PickedFile[]>([]);

	// Its own rows move within it; files from outside the page land in it too.
	const list = new DropListState({
		type: attachmentType,
		items: () => attachments,
		key: (file) => file.name,
		label: 'Attachments',
		itemLabel: (file) => file.name,
		onDrop: ({ payload, index, fromIndex }) => (attachments = attachments.toSpliced(fromIndex!, 1).toSpliced(index, 0, payload)),
		external: ExternalDrops.files(
			// Where it was let go, or the end.
			(files, index) => (attachments = attachments.toSpliced(index ?? attachments.length, 0, ...files)),
			{ types: FileTypes.of('image/*', '.pdf') },
		),
	});
</script>

<div style="min-height: 160px" {@attach dropList(list)}>
	<DragItems state={list}>
		{#snippet children(file)}<ListItem label={file.name} />{/snippet}
	</DragItems>
</div>
```

**Each drop is heard once**, when it is let go. Files arrive as `PickedFile`s,
as a [picker's](components/file-field.md) do, and are read when you ask. A list
also gets the position the drop was let go at, where the platform says where.
While a drag from outside is over a list, a line shows where it would land,
because such a drag has no size to make room for.

For a target that takes only these, such as an upload area, give its state no in-app
type. A [`DropZone`](components/drop-zone.md) draws one.

<!--svelte-->
In Svelte a plain `ExternalDrops` is given a function that takes the `DroppedData`: its
`files`, and its text from `await data.readText()`.
<!--/svelte-->

**`accepts` decides before the drop**, from what the platform says while the
drag is under way. A drag it turns away is not offered to the target at all.
Files given to `ExternalDrops.files` are checked against its types again when
they land. Only matching files reach it, and it is never called with an empty
list.

<!--svelte-->
In Svelte the browser says whether there are files or text, and usually the files' media
types. It does not say their names, so a pattern such as `.pdf` can't be checked until
they land. The drop goes in the list where the line is.
<!--/svelte-->

<!--compose-->
| Platform | Where it comes from | Said while dragging | The position in a list |
|---|---|---|---|
| Desktop | The file manager, another app | Whether there are files or text, but not their types | Yes |
| Web | The desktop, another tab | The media types of what is dragged | No: the drop lands at the end |
| Android | Another app beside this one, or the taskbar | The media types | Yes. Reading what was dropped needs a permission, which is asked for through the activity |
| iOS | Files, Photos, another app on an iPad | The media types, from their type identifiers | No: the drop lands at the end |
<!--/compose-->

In-app drags never go through the platform's drag and drop. The library draws and moves
a card carried within the app, as above.

## Accessibility

**Every move has a way without a pointer.** A screen reader is offered each move
as a named action on the item: *Move to Done*, and *Move up* and *Move down*
within its own list. The move happens at once, with nothing carried.

<!--compose-->
The actions are on the item's `dragHandle()` when it has one, which merges into the row
a reader lands on, and on the item itself when it has none.
<!--/compose-->

<!--svelte-->
In Svelte each is a button on the item, named for the move and the item, "Move up,
Fares". They are not drawn, and the Tab key passes them by. The handle is a stop for
the Tab key and is called "Pick up, Fares": an icon with `dragHandle` on it is made a
button. So give each item a handle, or a control of its own for Alt and an arrow to be
pressed on. Without either the keyboard has no way to the item.
<!--/svelte-->

On a keyboard:

- Space or Enter on a card's handle picks it up, or Alt and an arrow on the card
  itself.
- The arrows along the list move it a place, and the arrows across move it to
  the next target.
- Home and End move it to either end.
- Enter puts it down, and Escape puts it back.

<!--svelte-->
In Svelte Space puts it down as well.
<!--/svelte-->

The host has the keys while a card is carried, wherever the focus was. A card
put down by keys takes the focus back in its new place.

<!--compose-->
**A move is offered to a target that is composed.** A target joins the moves
when it is laid out, wherever that is, and leaves them when it goes. So a target
inside a lazy list's item that has scrolled away, and been disposed, can't be
moved to until it is back. For a board of a few columns, use a `Row` with
`horizontalScroll` and `Modifier.dragAutoScroll` instead of a `LazyRow`: every
column is then always there to move a card to.
<!--/compose-->

**Each step is said**, through a polite live region the host keeps: "Picked up
Fares", "Done, 3 of 4", "Fares dropped in Done", "Fares put back". The words are
in the theme's strings, so they translate with the rest: `dragPickedUp`,
`dragPosition`, `dragDropped`, `dragCancelled`, `dragRefused`, `moveTo` and
`pickUp`.

**It is felt.** A hold that picks something up is a `LongPress`, each new place
a `Snap`, a landing `GestureEnd` and a refusal `Reject`. See the haptics policy
in [theming](theming.md#physical-feedback). A row put straight back has not
moved, and plays nothing.

**The cursor says it.** A grip shows an open hand, a carried card a closed one,
and a card over a target that will not take it the sign for not allowed. At high contrast
the carried card has an edge, so it stands out from whatever it is over. Under
reduced motion the card does not fly to its place or home, and the gap opens at
once.

**It lifts off and sets down.** A picked-up card rises off the page, and its
shadow deepens over a moment. It settles back flat as it flies to its place. The
card that takes over there casts no shadow, so nothing jumps. Give the list's state
the `previewShape` your items are drawn in, so the shadow has their corners: a `Card`'s
is the theme's `container` shape. Under reduced
motion the card does not grow as it lifts.

## Reorderable lists

`ReorderableItem` is still simpler for a list whose rows only move within it. It
reorders live under the finger, where a drop list waits for the drop. For
anything that crosses from one list to another, use a `dropList`.
