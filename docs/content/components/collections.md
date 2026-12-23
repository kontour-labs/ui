# Collections

Rows, and the things that happen to them.

| | For | Instead of |
|---|---|---|
| [`ListItem`](list-item.md) | One row of anything | — |
| [`ExpandingListItem`](expanding-list-item.md) | A row that unfolds more rows | `Accordion`, when what opens is *content* |
| [`DisclosureListItem`](disclosure-list-item.md) | A row that opens onto more of itself | `ExpandingListItem`, when what opens is more rows |
| [`SplitListItem`](split-list-item.md) | Two rows side by side, as one row of a list | `ListItem` with a `trailing` control, when the second half is not a place to go of its own |
| [`TextFieldListItem`](text-field-list-item.md) | A row you type into, in a group of rows | `TextField`, for a field on its own on a page |
| [`ListSection`](list-section.md) | A titled group of rows | — |
| [`SwipeActions`](swipe-actions.md) | Actions behind a sideways drag | A menu, which you owe anyway |
| [`SwipeToDismiss`](swipe-actions.md) | Removing a row by dragging it away | — |
| [`ReorderableItem`](reorderable-item.md) | Drag to reorder, live | — |
| [`PullToRefresh`](pull-to-refresh.md) | Pull at the top to reload | A toolbar action, which you owe anyway |
| [`LoadMore`](load-more.md) | The paging row at the end | — |
| [`Modifier.fadingEdges`](modifier-fading-edges.md) | Fading content at a scrollable edge | — |
| [`Scrollbar`](scrollbar.md) | Where you are in a long list | `Modifier.scrollbar`, on the scroller itself |
| [`Modifier.scrollbar`](scrollbar.md) | The same bar, on any scroller, with nothing to wrap it in | `Scrollbar`, as a component of its own |
| [`IndexScroller`](index-scroller.md) | Jumping to a letter in a long sorted list | Search, which you may owe as well |
| [`Table`](table.md) | Rows of records compared across columns | `ListItem`, when each row is one thing to open |

---

## Gestures are shortcuts, never routes
Swiping, pulling and dragging are invisible, and anyone who cannot make a
sustained drag cannot perform them. So each action needs another way in, and part
of that is yours to add:

<!--compose-->
- `SwipeActions` puts every action on the row as a custom accessibility action,
  so a screen reader can reach it. That does not help a sighted mouse user, so
  put the same actions in a menu.
- `ReorderableItem` exposes **move up** and **move down** the same way, since a
  screen reader cannot perform a drag. Without them nobody using one could
  reorder the list.
<!--/compose-->
<!--svelte-->
- In Svelte each of a `SwipeActions` row's actions is a real button, which the Tab
  key and a screen reader find with the row still over it. Nothing shows a mouse
  user that it is there, so put the same actions in a menu.
- In Svelte `ReorderableItem` has a **move up** and a **move down** button on each
  row, for a screen reader alone. They are not drawn and the Tab key passes them
  by, so a sighted reader with only a keyboard needs a control of yours, or the
  grips of a [drop list](../drag-and-drop.md), which the keyboard works.
- In Svelte `PullToRefresh` has a "Refresh" button, which shows only while the
  keyboard is on it.
<!--/svelte-->
- `PullToRefresh` needs a refresh action in the toolbar as well.

<!--svelte-->
In Svelte `Modifier.fadingEdges` and `Modifier.scrollbar` are attachments, on the
element that scrolls: `{@attach fadingEdges()}` and `{@attach scrollbar()}`.
<!--/svelte-->
