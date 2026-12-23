# Drag and drop

Anything can be carried, and anything can take it: a card from one column of a
board to another, a stop into a trip, a file onto a bin. There are three parts,
and a type that joins them:

- **`DragType<T>`** names what is carried. A source and a target meet only on
  the same type, so a card can never be dropped into a list of stops.
- **`Modifier.dragSource`** makes an element carry a payload, and
  **`Modifier.dropTarget`** with **`rememberDropTargetState`** takes one.
- **`rememberDropListState`**, **`Modifier.dropList`** and **`dragItems`** make
  a lazy list both. Its items can be carried, within it or to another list. It
  also takes drops at a position, and opens room where a card would land.

The nearest [`OverlayHost`](overlays.md) draws the thing being carried, above
everything in it, the overlays included. So a card can be carried out of a sheet
and onto the page. Without a host a source cannot be dragged, and says so once
in the log.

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

**One call per drop, when it lands.** `onDrop` gets a `DropEvent`: the payload,
the `index` it ends at, and `fromList` and `fromIndex` for where it came from.
The `index` is counted as if the card had already left its own list. So a move
within one list is `removeAt(fromIndex)` then `add(index, …)`, and a move
between two is the remove from one and the add to the other.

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
hold forgives about a fingertip's wander. A press on the item's `dragHandle()`
picks it up at once, as does a mouse anywhere on it.

**Items that are also clicked can make a mouse hold too.** A sidebar's pages
open on a click, and a click with a little movement in it should still open the
page. `dragItems(sidebar, start = DragStart.LongPress)` makes a mouse hold
before it picks an item up, as a finger does. A handle still picks up at once.
`DragStart.Immediate` does the opposite, for items with no scroll to steal.

**A card held near the end of a list scrolls it.** The scroll is faster the
deeper the card is into the last 64dp. It builds up over the first moments
there, so a card passing through on its way somewhere does not throw the list. A
card picked up beside an edge does not scroll its list until it has been
somewhere else first.

For another scrolling thing, such as the row of columns a board sits in, use
`Modifier.dragAutoScroll`. The innermost scrolls first.

**A strip of [document tabs](components/document-tabs.md) is a drop list too**,
laid out as a row. A carried tab moves along the strip and not off it. It stays
between the first tab's start and the last tab's end, flat on the page and on
its line. With `movesBetweenStrips` on, a tab pulled well clear lifts and
follows the pointer anywhere. Carried to within a strip's height of another
strip, it is drawn onto that one and moves along it. Its moves are said as "Move
left" and "Move right", as any row's are.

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
an `ExternalDrops`, or `ExternalDrops.files(types)` for files of some types:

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

**Each drop is heard once**, when it is let go. Files arrive as `PickedFile`s,
as a [picker's](components/file-field.md) do, and are read when you ask. A list
also gets the position the drop was let go at, where the platform says where.
While a drag from outside is over a list, a line shows where it would land,
because such a drag has no size to make room for.

For a target that takes only these, such as an upload area, use
`rememberDropTargetState(label, external)`, which takes no in-app type. A
[`DropZone`](components/drop-zone.md) draws one.

**`accepts` decides before the drop**, from what the platform says while the
drag is under way. A drag it turns away is not offered to the target at all.
Files given to `ExternalDrops.files` are checked against its types again when
they land. Only matching files reach it, and it is never called with an empty
list.

| Platform | Where it comes from | Said while dragging | The position in a list |
|---|---|---|---|
| Desktop | The file manager, another app | Whether there are files or text, but not their types | Yes |
| Web | The desktop, another tab | The media types of what is dragged | No: the drop lands at the end |
| Android | Another app beside this one, or the taskbar | The media types | Yes. Reading what was dropped needs a permission, which is asked for through the activity |
| iOS | Files, Photos, another app on an iPad | The media types, from their type identifiers | No: the drop lands at the end |

In-app drags never go through the platform's drag and drop. On every platform,
the host draws and moves a card carried within the app, as above.

## Accessibility

**Every move has a way without a pointer.** A screen reader is offered each move
as a named action on the item: *Move to Done*, and *Move up* and *Move down*
within its own list. The move happens at once, with nothing carried. The actions
are on the item's `dragHandle()` when it has one, which merges into the row a
reader lands on, and on the item itself when it has none.

On a keyboard:

- Space or Enter on a card's handle picks it up, or Alt and an arrow on the card
  itself.
- The arrows along the list move it a place, and the arrows across move it to
  the next target.
- Home and End move it to either end.
- Enter puts it down, and Escape puts it back.

The host has the keys while a card is carried, wherever the focus was. A card
put down by keys takes the focus back in its new place.

**A move is offered to a target that is composed.** A target joins the moves
when it is laid out, wherever that is, and leaves them when it goes. So a target
inside a lazy list's item that has scrolled away, and been disposed, can't be
moved to until it is back. For a board of a few columns, use a `Row` with
`horizontalScroll` and `Modifier.dragAutoScroll` instead of a `LazyRow`: every
column is then always there to move a card to.

**Each step is said**, through a polite live region the host keeps: "Picked up
Fares", "Done, 3 of 4", "Fares dropped in Done", "Fares put back". The words are
in `Theme.strings`, so they translate with the rest: `dragPickedUp`,
`dragPosition`, `dragDropped`, `dragCancelled`, `dragRefused`, `moveTo` and
`pickUp`.

**It is felt.** A hold that picks something up is a `LongPress`, each new place
a `Snap`, a landing `GestureEnd` and a refusal `Reject`. See the haptics policy
in [theming](theming.md#physical-feedback). A row put straight back has not
moved, and plays nothing.

**The cursor says it.** A grip shows an open hand, a carried card a closed one,
and a card over a target that will not take it `NotAllowed`. At high contrast
the carried card has an edge, so it stands out from whatever it is over. Under
reduced motion the card does not fly to its place or home, and the gap opens at
once.

**It lifts off and sets down.** A picked-up card rises off the page, and its
shadow deepens over a moment. It settles back flat as it flies to its place. The
card that takes over there casts no shadow, so nothing jumps. Give
`rememberDropListState` the `previewShape` your items are drawn in, so the
shadow has their corners: a `Card`'s is `Theme.shapes.container`. Under reduced
motion the card does not grow as it lifts.

## Reorderable lists

`ReorderableItem` is still simpler for a list whose rows only move within it. It
reorders live under the finger, where a drop list waits for the drop. For
anything that crosses from one list to another, use a `dropList`.
