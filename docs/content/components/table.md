# `Table`

*Also on this page: `TableScope`, `TableState`, `TableSort`.*

<!--sample:TableBasics-->
```kotlin
var sort by remember { mutableStateOf<TableSort?>(null) }
val rows = remember(sort) {
    // The table says what the reader asked for; the caller does the sorting.
    val by = compareBy<Service> { if (sort?.column == "Route") it.route else it.time }
    services.sortedWith(if (sort?.direction == SortDirection.Descending) by.reversed() else by)
}

Table(
    items = rows,
    modifier = Modifier.height(240.dp),
    stickyColumns = 1,
    striped = true,
    sort = sort,
    onSortChange = { sort = it },
    onRowClick = { openService(it) },
) {
    column("Route", width = 72.dp) { +it.route }
    column("Destination", weight = 1f) { +it.destination }
    column("Departs", align = TableAlign.End) { +it.time }
}
```

<!--sample:TableBasics-->
```svelte
<script lang="ts">
	import { Table, type TableSort } from '@kontour-labs/ui';

	let sort = $state<TableSort | null>(null);
	// The table says what the reader asked for; the caller does the sorting.
	const rows = $derived.by(() => {
		const by = sort?.column === 'Route' ? 'route' : 'time';
		const turn = sort?.direction === 'descending' ? -1 : 1;
		return services.toSorted((a, b) => (a[by] < b[by] ? -turn : a[by] > b[by] ? turn : 0));
	});
</script>

<Table
	aria-label="Departures"
	items={rows}
	columns={[
		{ title: 'Route', width: 72, text: (it) => it.route },
		{ title: 'Destination', weight: 1, text: (it) => it.destination },
		{ title: 'Departs', align: 'end', text: (it) => it.time },
	]}
	stickyColumns={1}
	striped
	{sort}
	onSortChange={(next) => (sort = next)}
	onRowClick={(it) => openService(it)}
	style="height: 240px"
/>
```

`Table` is for rows of records you compare across columns: departures by route,
platform and time, or trips by date, distance and fare. Each item is a row, and
each column says what its cell shows for an item. **The header stays put while
the rows scroll under it.** A footer row, if any column has one, stays at the bottom.

<!--compose-->
The rows are lazy, so a table of thousands composes only the ones on screen.
<!--/compose-->

<!--svelte-->
In Svelte the columns are a list, `columns`. Each has a `title`, and `text` for a cell that
is words or `cell` for one that is more, which takes a snippet:

```svelte
{#snippet status(service: Service)}<Tag>{service.status}</Tag>{/snippet}

<Table
	aria-label="Departures"
	items={services}
	columns={[
		{ title: 'Route', text: (it) => it.route },
		{ title: 'Status', cell: status },
	]}
/>
```

**Every row is in the page.** It is a real `<table>`, so the browser's own find and print
reach all of it, and none of it waits for JavaScript. That also means thousands of rows are
thousands of elements, so give a long list a page at a time.

Give the table a height and its rows scroll between the header and the footer. Without one
it is as tall as its rows and scrolls with the page.
<!--/svelte-->

## Sizing columns

Each column is sized one of three ways:

- **`width`** is fixed: a route number, a status icon.
- **`weight`** takes a share of the room left once the others are sized, as in a
  row. The table fills its width exactly when it can. A weighted column never
  goes narrower than its title, or than `minWidth`.
- **Neither** fits the column to what is in it.

<!--compose-->
A column with neither is fitted to its title and to fifty of its rows: the first
twenty, the last ten and twenty spread between. That way a wider value further
down counts too.

- The column is fitted again when `items` is a new list, such as a page loaded
  in, a refresh or a sort, and takes the wider of the two. So it can widen once
  when the data changes, and never narrows or moves while it scrolls.
- A row the sample misses can still be wider than its column, and is cut short.
  Give a column whose values must never be cut, such as dates or amounts, a
  `width` or a `minWidth`.
<!--/compose-->

<!--svelte-->
In Svelte a column with neither is as wide as the widest thing in any of its rows, so
nothing in it is cut unless you give it a `maxWidth`. It can change width when `items`
does. Give it a `width` where that would be a distraction.
<!--/svelte-->

`numeric` sets a column in tabular figures, so its digits line up down
the rows, and against its end edge. `align` places any column's cells, and
`maxLines` lets a cell wrap before it is cut short.

## Scrolling across

When the columns are wider than the table, **they scroll across together**: header,
rows and footer as one. A drag anywhere moves every row, and a fling on one is not
stopped by another.

The first `stickyColumns` stay pinned at the start, so a row keeps its name however
far across it is read. A rule appears at their edge once something has slid under
it. Pinned columns never cover more than half the table. On a screen too narrow for
that, the last of them scroll too.

With `narrowStickyColumns`, the pinned columns **narrow a little as the rest are
scrolled across**, to about two thirds of their width, which gives the scrolling
columns more room. They narrow in step with the first stretch of the scroll and
widen again as the table comes back to its start. What is in them is cut and faded
at the end and does not wrap, so nothing reflows. A checkbox column keeps its width.

<!--compose-->
`TableState` holds both scroll positions: down through its `listState`, and
across through `horizontalOffset` and `scrollHorizontallyTo`. `rememberTableState`
keeps them across recreation.
<!--/compose-->

<!--svelte-->
In Svelte the table is one element that scrolls both ways. `bind:scroller` gives it to you,
with the browser's own `scrollTop`, `scrollLeft` and `scrollTo`.
<!--/svelte-->

## Sorting is yours

A tap on a sortable header calls `onSortChange` with the sort it asks for: the same
column the other way round, or a new column ascending. The header shows an arrow for
`sort`. **The table sorts nothing itself.** Sort the items and pass them back. When
the rows come from a query or arrive a page at a time, that is where the sort
belongs. Turning a column's `sortable` off leaves its header alone, and without
`onSortChange` no header is sortable.

<!--svelte-->
In Svelte `sort` names a column by its title, or by its `key` if you gave it one.
<!--/svelte-->

## Picking rows

`selection` says how rows are picked, and `selected` holds the picked rows'
keys:

- **`None`** does not pick rows, but rows in `selected` are still tinted, to
  mark a current one.
- **`Single`**: a tap picks the row.
- **`Multiple`** adds a checkbox column at the start, pinned when it fits. A tap
  on a row toggles it, and the header's checkbox shows none, some or all of the
  rows. From "some", the header checkbox picks the rest.

`onRowClick` opens a row in any mode. With `Multiple`, the row then opens and
its checkbox picks, and each is its own control.

<!--svelte-->
In Svelte `selected` is a `Set`, and `bind:selected` keeps yours in step. `key` says what
tells one row from another, which is the item itself unless you say. With `rowHref` a row
is a link, so it can be opened in a new tab.
<!--/svelte-->

## Rules, stripes and the outline

`lines` draws `Rows` (a hairline between rows, the default), `Grid` (between
columns too) or `None`. The header and footer are always ruled off. `striped`
puts every other row on a quiet ground for reading across a wide row. Stripes
and the selected tint run under the pinned columns and the scrolling ones
alike. `outlined` draws a border round the whole table, with a card's corners.

## Not a `KeyValueList`

A `KeyValueList` is one record's fields, a label beside each value. A table is
many records' fields, with the labels said once, in the header. If there is only
one row, use a `KeyValueList`. If each row is one thing to open with a line of
detail, use `ListItem`s.

---

## Accessibility

<!--compose-->
The table announces itself as a collection of its rows (header and footer
counted) and columns. **Each header is a heading**, so a screen reader can move
through the columns by their titles. A sorted header says "Sorted ascending" or
"Sorted descending", and a sortable one is a button.

**Each row is one node**: its cells read in column order, with its place in the
table. A row that opens is a button, one that is picked singly says whether it
is selected, and one with a checkbox is a checkbox. Where the cells mean little
without their headers, such as "4", "8:12", "$3.30", pass `rowAnnouncement` to
say the row in words: "Route 950 to Elizabeth Quay, departs 8:12".

The table scrolls across for a screen reader's scroll actions as well as for a
drag.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<table>` and needs an `aria-label` that says what it is of. A
screen reader moves through it a cell at a time, with the column's header and the row's
first cell read as it goes, so **put what a row is known by in the first column**. A sorted
header says which way it is sorted, and a sortable one is a button.

**A row that opens has one button, or one link, over all of it**, named by the words in its
cells. Picked singly, the button says whether it is pressed. With `selection="multiple"`
each row has a checkbox, also named by the row's words where the row does nothing else.
Pass `rowAnnouncement` to name the row in words of your own: "Route 950 to Elizabeth Quay,
departs 8:12". A control in a cell keeps its own press.

A table that scrolls and has nothing in it to focus is a Tab stop itself, so that the arrow
keys can scroll it.
<!--/svelte-->

Rows that can be pressed take keyboard focus in turn, with a focus ring inside the row so
the next row does not cover it. A disabled table keeps its rows' roles and says
they are disabled, and it still scrolls.

At [high contrast](../accessibility.md#what-high-actually-changes) a selected row
is outlined in the accent as well as tinted. The rules go from the faint
`outlineSubtle` to the near-ink `outline` and thicken with the tier, and so does
an `outlined` table's frame.

<!--compose-->
An idle scrollbar, where there is one, stays at full ink. Under reduced motion a screen
reader's scroll action moves the columns at once rather than gliding there.
<!--/compose-->

Under reduced motion little changes. A row's press is the tonal wash alone at every
setting, and a checkbox column animates as [`Checkbox`](checkbox.md) does.
