# `DocumentTabs`

<!--sample:DocumentTabsBasics-->
```kotlin
// Open documents as tabs: closed by their ×, opened by the "+", dragged
// into another order, and the open one joined to its page below.
val papers = remember { mutableStateListOf(Paper(1, "Timetable"), Paper(2, "Fares"), Paper(3, "Route map")) }
var open by remember { mutableStateOf<Paper?>(papers.first()) }
var next by remember { mutableIntStateOf(4) }
val tabs = rememberDropListState(
    listState = rememberLazyListState(),
    type = PaperTab,
    items = papers,
    key = { it.id },
    label = "Open documents",
    itemLabel = { it.title },
    onDrop = { drop ->
        papers.remove(drop.payload)
        papers.add(drop.index.coerceAtMost(papers.size), drop.payload)
    },
)

Column {
    DocumentTabs(
        state = tabs,
        value = open,
        onValueChange = { open = it },
        onClose = { closing ->
            papers.remove(closing)
            if (open == closing) open = papers.lastOrNull()
        },
        onAdd = {
            val untitled = Paper(next++, "Untitled")
            papers.add(untitled)
            open = untitled
        },
    )
    Surface(Modifier.fillMaxWidth().height(160.dp)) {
        Text(open?.title ?: "Nothing open")
    }
}
```

<!--sample:DocumentTabsBasics-->
```svelte
<script lang="ts">
	import { DocumentTabs, Surface, Text } from '@kontour-labs/ui';

	// Open documents as tabs: closed by their ×, opened by the "+", dragged
	// into another order, and the open one joined to its page below.
	const first = [
		{ id: 1, title: 'Timetable' },
		{ id: 2, title: 'Fares' },
		{ id: 3, title: 'Route map' },
	];
	let papers = $state.raw(first);
	let open = $state.raw<(typeof first)[number] | undefined>(first[0]);
	let next = 4;
</script>

<DocumentTabs
	aria-label="Open documents"
	items={papers}
	key={(paper) => String(paper.id)}
	itemLabel={(paper) => paper.title}
	bind:value={open}
	onDrop={({ payload, index }) => (papers = papers.filter((paper) => paper !== payload).toSpliced(index, 0, payload))}
	onClose={(closing) => {
		papers = papers.filter((paper) => paper !== closing);
		if (open === closing) open = papers.at(-1);
	}}
	onAdd={() => {
		open = { id: next++, title: 'Untitled' };
		papers = [...papers, open];
	}}
	panelId={() => 'paper'}
/>
<Surface id="paper" role="tabpanel" aria-label={open?.title ?? 'Nothing open'} tabindex={0} style="height: 160px">
	<Text>{open?.title ?? 'Nothing open'}</Text>
</Surface>
```

Open documents, as a browser or an editor shows them. One tab is selected and joined
to the page below it. The others are flat on the strip between hairlines, each with
a ×, and a "+" after the last opens another. The reader opens these tabs and will
close them. In a [`TabBar`](tab-bar.md) the tabs are fixed views of one screen.

The caller's list is the one source of truth: nothing moves in it until `onDrop`
moves it.

<!--compose-->
The strip is a [drop list](../drag-and-drop.md). `state` is a
`rememberDropListState` over the caller's list, and you need none of the drop list's
other parts.
<!--/compose-->

<!--svelte-->
In Svelte the list is `items`. `onDrop` is given the `payload` to take out of it and
the `index` to put it back at. The strip only asks, so an app can refuse a close, to
ask about unsaved work, by leaving the document where it is.
<!--/svelte-->

### Joined to the page

The selected tab is drawn in the `selectedContainer` colour, the theme's `surface`
by default, with feet that curve out into whatever is under the strip. Put the
document directly under the strip on the same colour, and the tab and the page read
as one sheet. The other tabs sit on the darker `container`.

At the high contrast tier the strip stands on a line. The selected tab's edge runs
up from the line, round the tab and back down to it. There is no line under the tab,
so it is open to its page.

### Many tabs

Tabs share the strip's width, no wider than `maxTabWidth` and no narrower than
`minTabWidth`. When there are too many to fit, the strip scrolls. It fades at
whichever end has more and has a scrollbar along its top, and the selected tab is
scrolled into sight whenever it changes. A cut title fades out, because in a narrow
tab an ellipsis would take a letter's room.

The × shows on every tab wide enough for it, and on the selected and the hovered tab
however narrow. Closing a tab with the mouse keeps every other tab at its width
until the pointer leaves the strip. The next tab's × then comes under the pointer,
so a row of tabs can be closed with one click after another.

### Opening and closing

A tab grows in from nothing as it opens and shrinks away as it closes, and the tabs
after it slide along with it. `onClose` is called at once. The tab is drawn
shrinking after it has gone from the caller's list, so the page under it can change
straight away. A closing tab keeps the look and the width it had, its × included,
fading as it narrows and cut where it ends. Under reduced motion tabs appear and go
at once.

### Dragging

A tab dragged along the strip slides the others aside, with a detent felt as it
passes each place, and lands where it is let go. It takes a neighbour's place once
it covers a little under half of it, so the second tab can be put before the first.
A mouse picks a tab up as it moves. A finger has to hold it first, because the strip
scrolls.

A tab stays on its strip as it is dragged, as a browser's does, flat and looking as
it does there. It follows the pointer along the strip, no further than the first
tab's start or the last tab's end, so never over the "+". It stays in line with the
other tabs if the hand wobbles across the strip, even a few dp past its edge.

Picking a tab up by pointer selects it, as a browser does.

### Between strips

With `movesBetweenStrips`, a tab can also leave its strip, for a deliberate pull.
Pulled down, it stays on the strip's line, stretching a little towards the finger as
if on elastic, until the pointer is 64dp past the strip's edge. Then it comes away,
lifting off the page with its bottom corners rounding, and follows the pointer
anywhere, drawn under it on every frame.

It can be dropped on its own strip or on another of the same `DragType` that has
`movesBetweenStrips` on too. As it nears one, it is drawn onto that strip's line.
The strip takes it in from the strip's height away, above or below it or past its
ends, and a detent is felt. The tab settles there, square again, and moves along the
strip as one of its own. Dropped there, that strip's `onDrop` is told where it came
from, as when a card moves between a board's lists. Two panes of a split view, each
with its own strip, take each other's tabs this way.

It is off by default. Turn it on only where there is more than one strip. While it
is off, a tab never leaves its strip however far it is pulled, a screen reader is
offered no "Move to" another strip, and the strip takes no other strip's tabs.

<!--compose-->
Nothing can be carried without an [`OverlayHost`](../overlays.md) round the app,
which draws the carried tab. Without one the tabs still select, close, open and
scroll, and move by keyboard and by screen reader.
<!--/compose-->

<!--svelte-->
In Svelte each strip is given the `type` they share. Make it once, outside the
components:

```svelte
<script lang="ts" module>
	import { DragType } from '@kontour-labs/ui';

	const paper = new DragType<string>('paper');
</script>

<script lang="ts">
	import { DocumentTabs, type DropEvent } from '@kontour-labs/ui';

	let panes = $state<Record<string, string[]>>({ Left: ['Timetable', 'Fares'], Right: ['Route map'] });
	let open = $state<Record<string, string>>({ Left: 'Timetable', Right: 'Route map' });

	function move(into: string, { payload, index }: DropEvent<string>) {
		// It is in one of them, and this is quicker than asking which.
		for (const pane in panes) panes[pane] = panes[pane]!.filter((title) => title !== payload);
		panes[into]!.splice(index, 0, payload);
	}
</script>

{#each Object.keys(panes) as pane (pane)}
	<DocumentTabs
		aria-label={pane}
		items={panes[pane]!}
		key={(title) => title}
		itemLabel={(title) => title}
		bind:value={open[pane]}
		type={paper}
		movesBetweenStrips
		onDrop={(drop) => move(pane, drop)}
	/>
{/each}
```

`onDrop` also has `fromIndex` and `fromList`, whose `label` is the other strip's
`aria-label`. Without a `type`, or without an [`OverlayHost`](../overlays.md) round
the app, a tab stays on its strip, and the console says which is missing.
<!--/svelte-->

### Menus

<!--sample:DocumentTabsMenus-->
```kotlin
val papers = remember { mutableStateListOf(Paper(1, "Timetable"), Paper(2, "Fares"), Paper(3, "Route map")) }
val closed = remember { mutableStateListOf<Paper>() }
var open by remember { mutableStateOf<Paper?>(papers.first()) }
var next by remember { mutableIntStateOf(4) }
val tabs = rememberDropListState(
    listState = rememberLazyListState(),
    type = PaperTab,
    items = papers,
    key = { it.id },
    label = "Open documents",
    itemLabel = { it.title },
    onDrop = { drop ->
        papers.remove(drop.payload)
        papers.add(drop.index.coerceAtMost(papers.size), drop.payload)
    },
)

// A right click on a tab, or a finger held still on it, opens its menu
// with that tab; the "+" has one of its own. `item` closes the menu as it
// runs. A middle click still closes a tab: `closeOnMiddleClick = false`
// leaves the button to the app.
DocumentTabs(
    state = tabs,
    value = open,
    onValueChange = { open = it },
    onClose = { closing ->
        papers.remove(closing)
        closed.add(closing)
        if (open == closing) open = papers.lastOrNull()
    },
    onAdd = { open = Paper(next++, "Untitled").also(papers::add) },
    tabMenu = { paper ->
        item("Close others", enabled = papers.size > 1) {
            closed.addAll(papers.filter { it != paper })
            papers.retainAll { it == paper }
            open = paper
        }
    },
    addMenu = {
        item("Reopen closed tab", enabled = closed.isNotEmpty()) {
            open = closed.removeAt(closed.lastIndex).also(papers::add)
        }
    },
)
```

<!--sample:DocumentTabsMenus-->
```svelte
<script lang="ts">
	import { DocumentTabs, MenuItem } from '@kontour-labs/ui';

	const first = [
		{ id: 1, title: 'Timetable' },
		{ id: 2, title: 'Fares' },
		{ id: 3, title: 'Route map' },
	];
	type Paper = (typeof first)[number];
	let papers = $state.raw(first);
	let closed = $state.raw<Paper[]>([]);
	let open = $state.raw<Paper | undefined>(first[0]);
	let next = 4;

	function close(...closing: Paper[]) {
		papers = papers.filter((paper) => !closing.includes(paper));
		closed = [...closed, ...closing];
		if (open && closing.includes(open)) open = papers.at(-1);
	}
	function add(paper: Paper) {
		papers = [...papers, paper];
		open = paper;
	}
</script>

<!-- A right click on a tab, or a finger held still on it, opens its menu with
     that tab; the "+" has one of its own. A row closes the menu as it runs. A
     middle click still closes a tab: `closeOnMiddleClick={false}` leaves the
     button to the app. -->
<DocumentTabs
	aria-label="Open documents"
	items={papers}
	key={(paper) => String(paper.id)}
	itemLabel={(paper) => paper.title}
	bind:value={open}
	onDrop={({ payload, index }) => (papers = papers.filter((paper) => paper !== payload).toSpliced(index, 0, payload))}
	onClose={(paper) => close(paper)}
	onAdd={() => add({ id: next++, title: 'Untitled' })}
>
	{#snippet tabMenu(paper)}
		<MenuItem
			label="Close others"
			disabled={papers.length < 2}
			onclick={() => {
				close(...papers.filter((other) => other !== paper));
				open = paper;
			}}
		/>
	{/snippet}
	{#snippet addMenu()}
		<MenuItem
			label="Reopen closed tab"
			disabled={closed.length === 0}
			onclick={() => {
				const last = closed.at(-1);
				closed = closed.slice(0, -1);
				if (last) add(last);
			}}
		/>
	{/snippet}
</DocumentTabs>
```

The tabs and the "+" can each have a menu, as a browser's do. `tabMenu` is given the
tab it was opened on, and `addMenu` is the "+"'s. Both are written as a
[`DropdownMenu`](../overlays.md)'s content is, so a row closes the menu as it runs.
The strip has no menu of its own, so without either there is none.

A right click opens the menu at the pointer and does not choose the tab, as in a
browser. The tab being read stays open while others are closed from behind it.

On a touchscreen a finger held still opens the menu. Holding a tab also picks it up,
and its menu opens as it lifts. Let go there, and the menu stays and nothing is
chosen. Move on instead, and the finger carries the tab, chosen, and the menu
closes, as a context menu on iOS gives way to a drag. The "+" can't be picked up, so
a hold on it only opens its menu and does not count as a press.

Like any menu, these need an `OverlayHost` round the app. A disabled strip opens
neither.

### Middle click

A middle click closes a tab, as it does in a browser, wherever there is an
`onClose`. Turn `closeOnMiddleClick` off for an app that gives the button a meaning
of its own. The click then goes on to whatever is under the strip.

## Accessibility

The tabs are in one group with their places in it, so a screen reader says "Fares,
tab, 2 of 3" and which is selected.

<!--compose-->
Each tab offers these as actions:

- "Move left" and "Move right", the other way round right to left.
- With `movesBetweenStrips`, "Move to" each other strip that would take it.
- "Close" and its name.
- With a `tabMenu`, "More options", which opens it.

The "+" offers its menu as "More options" too.
<!--/compose-->

<!--svelte-->
In Svelte a screen reader finds the same for the selected tab as buttons straight
after the tabs: "Close" and its name, "Move left", "Move right", with
`movesBetweenStrips` "Move to" each other strip that would take it, and with a
`tabMenu` "More options". Give the strip an `aria-label`. With `panelId`, say which
panel a tab shows: the `id` of an element with `role="tabpanel"`.
<!--/svelte-->

The strip is one stop for the Tab key, on the selected tab. The arrow keys move
between tabs, Home and End go to either end, and Enter and Space select. Delete
closes the focused tab and hands the focus to the tab after it, or at the end to the
one before.

Alt with an arrow picks the tab up to carry it. The arrows then move it, and Enter
puts it down or Escape puts it back. Shift+F10, or the menu key, opens the focused
tab's menu, or the "+"'s, below it.

A tab's × is named for its tab, "Close Fares", and pressed by pointer. It is not a
stop of its own, since Delete and the "Close" action do the same.

A middle click closes a tab unless `closeOnMiddleClick` is off. Ctrl+W, or Cmd+W, is
the app's to handle: the strip does not take a key the app may already use.

At the high contrast tier the strip's line and the selected tab's edge are drawn in
the tier's edge colour, and a cut title ends sharply instead of fading. Under
reduced motion tabs do not grow or shrink, the strip does not slide to the selected
tab, and a carried tab does not ease back onto a strip.
