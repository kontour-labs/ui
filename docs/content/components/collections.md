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
Swiping, pulling and dragging are invisible and have no keyboard or pointer
equivalent. Anyone who cannot make a sustained drag cannot reach them. So each
action needs another way in, and part of that is yours to add:

- `SwipeActions` puts every action on the row as a custom accessibility action,
  so a screen reader can reach it. That does not help a sighted mouse user, so
  put the same actions in a menu.
- `ReorderableItem` exposes **move up** and **move down** the same way, since a
  screen reader cannot perform a drag. Without them nobody using one could
  reorder the list.
- `PullToRefresh` needs a refresh action in the toolbar as well.
