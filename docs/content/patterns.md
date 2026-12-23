# Patterns

**How the pieces go together, and the mistakes that are easy to make.** Each section
is something apps built on the library have got wrong: what it looks like, and what to
write instead. The compiler catches none of them. The wrong version builds, runs, and
looks almost right.

## One theme and one host, at the root

<!--sample:PatternRoot-->
```kotlin
// Once, at the root of the app: the theme every component reads, and the
// host every dialog, sheet, menu and toast draws in. Not per screen.
KontourTheme {
    OverlayHost {
        Screen()
    }
}
```

<!--sample:PatternRoot-->
```svelte
<!-- Once, in the root `+layout.svelte`: the theme every component reads, and the
     host every dialog, sheet, menu and toast draws in. Not per page. -->
<script lang="ts">
	import { KontourTheme, OverlayHost } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<KontourTheme>
	<OverlayHost>
		{@render children()}
	</OverlayHost>
</KontourTheme>
```

<!--compose-->

**Don't put a `KontourTheme` on each screen**, or round a single component to change
its colours. Each one reads the system's settings afresh, so what the app decides at
the root does not reach inside it: a dark mode of its own, a contrast level, a reskin.
Reskin the one at the root. [Theming](theming.md) has how.

**Don't put an `OverlayHost` on each screen.** A dialog draws in the nearest host. If
that is inside a screen, the dialog draws inside that screen's bounds, under its top
bar and its navigation, and two hosts each dim their own half of the window. Write a
`Dialog` or a `BottomSheet` wherever its state is, deep in a screen. It still draws in
the root's host, over everything. [Overlays](overlays.md) has the rest.

<!--/compose-->

<!--svelte-->

In Svelte both go in the root `+layout.svelte`. **Don't put an `OverlayHost` on each
page.** Each has a stack of its own, and two don't know of each other, so each handles
Escape, the scrim and the order of what is on top separately. Write a `Dialog` wherever
its state is, deep in a page. It still draws in the root's host, over everything.
[Overlays](overlays.md) has the rest.

A `KontourTheme` inside another is fine, for example for a page that is always dark. It
takes everything it isn't given from the one round it. See
[theming](theming.md#overriding).

<!--/svelte-->

## A screen that scrolls: padding inside, scrollbar on the edge

This is the commonest mistake in apps on the library, and the easiest to see. The
scrollbar floats a page's margin in from the edge of the screen, and rows stop short of
the top bar where they should scroll under it.

<!--compose-->

```kotlin
// Not this: the margin and the bars' padding are on the list itself, so the
// list is narrower than the screen — its scrollbar sits inside the margin, and
// its rows are clipped at the top bar instead of passing under it.
LazyColumn(
    Modifier.padding(bars).padding(horizontal = 16.dp).scrollbar(list),
    state = list,
) { … }
```

<!--/compose-->

<!--sample:PatternScrollingScreen-->
```kotlin
val list = rememberScrollbarListState()
val direction = LocalLayoutDirection.current
Scaffold(topBar = { TopBar { +"Stops" } }) { bars ->
    // The list fills the screen, edge to edge, so the bar runs down the
    // screen's own edge. The bars' height and the page's margin are the
    // list's *content* padding: the rows start clear of the top bar and the
    // margin, and scroll under the bar and into the margin as they go.
    LazyColumn(
        // Told the bars' padding as well, so the track stops short of the
        // top bar rather than running under it.
        modifier = Modifier.fillMaxSize().scrollbar(list, contentPadding = bars),
        state = list,
        contentPadding = PaddingValues(
            start = bars.calculateStartPadding(direction) + Theme.spacing.md,
            top = bars.calculateTopPadding(),
            end = bars.calculateEndPadding(direction) + Theme.spacing.md,
            bottom = bars.calculateBottomPadding(),
        ),
        // One `listGroup`, so the list's arrangement is the group's hairline.
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing),
    ) {
        listGroup(stops, key = { it.name }) { stop ->
            item(stop.name, supporting = "${stop.routes} routes", icon = Tabler.Outline.Bus) {
                openStop(stop.name)
            }
        }
    }
}
```

<!--sample:PatternScrollingScreen-->
```svelte
<script lang="ts">
	import { groupPosition, Icon, ListItem, Scaffold, TopBar } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';
</script>

<!-- The page scrolls, not a box in it. The scaffold keeps it clear of the bar,
     and the rows scroll under the bar as they go. -->
<Scaffold>
	{#snippet topBar()}<TopBar label="Stops" />{/snippet}
	<main>
		{#each stops as stop, index (stop.id)}
			<ListItem label={stop.name} supporting="{stop.routes} routes" href="/stops/{stop.id}" position={groupPosition(index, stops.length)}>
				{#snippet leading()}<Icon icon={IconBus} />{/snippet}
			</ListItem>
		{/each}
	</main>
</Scaffold>

<style>
	main {
		display: grid;
		gap: var(--k-list-item-spacing);
		/* The page's margin. The bar's height is already kept clear. */
		padding: 0 var(--k-spacing-md) var(--k-spacing-xl);
	}
</style>
```

<!--compose-->

The rules:

- **The scroller is as wide as the screen.** Anything that pads it, such as the
  `Scaffold`'s padding or a page margin, goes in its `contentPadding`. For a
  `Column` with `verticalScroll`, it goes in a `padding` after the scroll in the chain.
- **`Modifier.scrollbar(state)` goes on the scroller itself**, before its
  `verticalScroll`. Don't put it on a `Box` round it, or as an item inside it. Give
  it the bars' padding as its `contentPadding` too, or its track runs under the
  top bar.
- **For a lazy list, use `rememberScrollbarListState()`** in place of
  `rememberLazyListState()`, so the bar knows the list's length and does not have to
  guess it. [Scrollbar](components/scrollbar.md) has why.
- **`Modifier.fadingEdges` comes after `scrollbar`**, or the fade takes the bar
  with it.
- **The `Scaffold`'s padding already holds the window's insets**: on each edge
  the larger of the bar and the inset. Add no `safeDrawingPadding()` or
  `windowInsetsPadding` beside it, or the content is inset twice. A page that a
  [`NavigationSuiteScaffold`](components/navigation-suite-scaffold.md) shows
  through a navigation host reads the same padding from `navigationSuitePadding()`.
- **The padding clears the bars, not the floating action button.** Add the
  button's room under the last row yourself, as
  [Scaffold](components/scaffold.md) does, or the last row ends under it.

<!--/compose-->

<!--svelte-->

In Svelte the browser scrolls the page, so there is less to get wrong:

- **Let the page scroll**, and not a box inside it. The browser's own scrollbar is then
  at the window's edge, and a phone's address bar folds away.
- **The `Scaffold` keeps the content clear of its bars**, and of the screen's notch and
  home indicator. Add only the page's margin, as `padding` on what is inside. A page in a
  [`NavigationSuiteScaffold`](components/navigation-suite-scaffold.md) takes
  `padding-bottom: var(--k-navigation-suite-bottom)`.
- **A box that does scroll goes edge to edge**, with its padding inside it, or its
  scrollbar floats a margin in from the edge.
- **The room under the last row is yours**, or it ends under a floating action button.

<!--/svelte-->

<!--compose-->

The same applies inside a sheet and a pane. They give their content the padding for the
same reason the `Scaffold` does.

<!--/compose-->

## Rows come in groups, and the group counts the corners

In a group of rows, the first row rounds its top, the last its bottom, and the rows
between meet square. By hand that is index arithmetic. Getting it wrong draws two
rounded rows in the middle of a group, which looks like a rendering fault.

<!--sample:PatternRows-->
```kotlin
// A titled group: the section lines its title up with the rows' words and
// counts their corners. Each row is pressable as a row — its own press, its
// own role — rather than a row wrapped in `Modifier.clickable`.
ListSection(title = { +"Notifications" }) {
    ListGroup {
        item("Service alerts", supporting = "Delays and diversions", icon = Tabler.Outline.Bell) {
            open("Service alerts")
        }
        item("Favourites", icon = Tabler.Outline.Star) { open("Favourites") }
        split(ListItemSplit.Halves) {
            start(onClick = { open("Trains") }) { +"Trains" }
            end(onClick = { open("Buses") }) { +"Buses" }
        }
    }
}
```

<!--sample:PatternRows-->
```svelte
<script lang="ts">
	import { groupPosition, Icon, ListItem, Text } from '@kontour-labs/ui';
	import { IconBell, IconStar } from '@tabler/icons-svelte-runes';

	const rows = [
		{ label: 'Service alerts', supporting: 'Delays and diversions', icon: IconBell, href: '/settings/alerts' },
		{ label: 'Favourites', icon: IconStar, href: '/settings/favourites' },
	];
</script>

<section>
	<Text as="h2" textStyle="titleSmall">Notifications</Text>
	<div class="group">
		{#each rows as { label, supporting, icon, href }, index (href)}
			<!-- The row is the link: its own press, its own role. -->
			<ListItem {label} {supporting} {href} position={groupPosition(index, rows.length)}>
				{#snippet leading()}<Icon {icon} />{/snippet}
			</ListItem>
		{/each}
	</div>
</section>

<style>
	section {
		display: grid;
		gap: var(--k-spacing-xs);
	}
	/* The title starts where the rows' words do. */
	section > :global(h2) {
		padding-inline: var(--k-spacing-md);
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
```

<!--compose-->

- **Use `ListGroup`, or `listGroup` in a `LazyColumn`.** Don't pass each `ListItem` a
  `position` worked out from its index. `item { position -> … }` takes any row of your
  own that has a `position`.
- **Use a row's `onClick`, not `Modifier.clickable` on the row.** The row's own press
  gives it its press feedback, its focus ring, its role for a screen reader and its
  disabled state. `clickable` round it adds a second, unstyled press and a role nobody
  chose.
- **No `Card` round a group, and no `Divider` between its rows.** The rows are
  already surfaces, and a group's hairline is the gap between them.
- **A setting that toggles is a `SelectionRow`.** The control inside it only shows the
  state, and doesn't take it:

<!--/compose-->

<!--svelte-->

- **Use `ListGroup`, or `ListSection` for a title over the rows.** Each row in one works
  out its own corners, and the hairline between them is given. The example above counts by
  hand, with `groupPosition(index, count)` and a gap of `var(--k-list-item-spacing)`,
  which is for a layout of your own.
- **A row that goes somewhere has an `href`**, and one that does something an `onclick`.
  Don't put a link or a button round the row. The row's own has the press, the focus ring
  and the role.
- **No `Card` round a group, and no `HorizontalDivider` between its rows.** The rows are
  already surfaces, and a group's hairline is the gap between them.
- **A setting that toggles is a `SelectionRow`.** The control inside it only shows the
  state, and doesn't take it:

<!--/svelte-->

<!--sample:PatternRowControl-->
```kotlin
var alerts by remember { mutableStateOf(true) }
// The whole row is the switch: the row toggles it, and the switch only
// shows its state, so it takes no callback of its own.
SelectionRow(selected = alerts, onSelectedChange = { alerts = it }, role = Role.Switch) {
    +"Service alerts"
    supporting { +"Delays and diversions" }
    trailing { Switch(alerts, onCheckedChange = null) }
}
```

<!--sample:PatternRowControl-->
```svelte
<script lang="ts">
	import { SelectionRow, Switch } from '@kontour-labs/ui';

	let alerts = $state(true);
</script>

<!-- The whole row is the switch: the row toggles it, and the switch only shows
     its state, so it is given nothing of its own. -->
<SelectionRow role="switch" label="Service alerts" supporting="Delays and diversions" bind:selected={alerts}>
	{#snippet trailing()}<Switch />{/snippet}
</SelectionRow>
```

A switch with a state of its own inside a pressable row is two controls in one place.
The row and the switch each take presses, a screen reader stops on both, and a press on
the switch's edge goes to whichever it lands on.

### A swipe row in a group

`SwipeActions` clips its row, so in a group it needs the row's shape. Without it, the
row slides out with rounded corners where it should meet its neighbours square.

<!--svelte-->

In Svelte it takes that shape from the group by itself.

<!--/svelte-->

<!--sample:PatternSwipeInGroup-->
```kotlin
// In a group, the swipe clips the row as the group draws it: square where
// it meets a neighbour, round at the group's ends.
stops.forEachIndexed { index, stop ->
    val position = GroupPosition.of(index, stops.size)
    SwipeActions(
        end = listOf(SwipeAction("Remove", Tabler.Outline.Trash, { remove(stop.name) }, Theme.colours.danger.solid)),
        shape = position.shape(ListItemDefaults.Shape, ListItemDefaults.InnerCorner, Orientation.Vertical),
    ) {
        ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
    }
}
```

<!--sample:PatternSwipeInGroup-->
```svelte
<script lang="ts">
	import { ListGroup, ListItem, SwipeActions } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
</script>

<!-- In a group, the swipe clips the row as the group draws it: square where
	it meets a neighbour, round at the group's ends. -->
<ListGroup>
	{#each stops as stop (stop.id)}
		<SwipeActions end={[{ label: 'Remove', icon: IconTrash, onAction: remove, background: 'danger.solid' }]}>
			<ListItem label={stop.name} href="/stops/{stop.id}" />
		</SwipeActions>
	{/each}
</ListGroup>
```

A swipe is a shortcut for people who know it is there. Put every action it offers
somewhere else too, such as a menu or the detail screen.

### Pull to refresh holds the list's state

<!--sample:PatternPullToRefresh-->
```kotlin
// The list's own state: the pull starts only when the list is at its top.
val rows = rememberLazyListState()
Column {
    // The same refresh where a mouse, a keyboard and a screen reader find it:
    // the pull is the shortcut, not the route.
    TopBar(
        actions = {
            IconButton(
                icon = Tabler.Outline.Refresh,
                contentDescription = Theme.strings.refresh,
                onClick = { refresh() },
                loading = refreshing,
            )
        },
    ) { +"Stops" }
    PullToRefresh(refreshing = refreshing, onRefresh = { refresh() }, scrollState = rows) {
        LazyColumn(state = rows) {
            listSection(stops, key = { it.name }) { stop, position ->
                ListItem(position = position) { +stop.name }
            }
        }
    }
}
```

<!--sample:PatternPullToRefresh-->
```svelte
<script lang="ts">
	import { IconButton, ListGroup, ListItem, PullToRefresh, TopBar } from '@kontour-labs/ui';
	import { IconRefresh } from '@tabler/icons-svelte-runes';

	let refreshing = $state(false);
</script>

<!-- The same refresh where a mouse finds it: the pull is the shortcut, not
	the route. -->
<TopBar label="Stops">
	{#snippet actions()}
		<IconButton icon={IconRefresh} aria-label="Refresh" loading={refreshing} onclick={refresh} />
	{/snippet}
</TopBar>
<PullToRefresh {refreshing} onRefresh={refresh}>
	<ListGroup>
		{#each stops as stop (stop.id)}
			<ListItem label={stop.name} />
		{/each}
	</ListGroup>
</PullToRefresh>
```

<!--compose-->

Use the same state instance on both. If the refresh gets one `rememberLazyListState()`
and the list gets another, the pull cannot tell whether the list is at its top.

<!--/compose-->

<!--svelte-->

In Svelte there is no state to share: `PullToRefresh` finds what scrolls the list, the
page or a box.

<!--/svelte-->

A pull must not be the only way to refresh. A mouse doesn't pull unless the app asks it
to, and a keyboard can't. So the refresh is also a button in the top bar, labelled with
the theme's `strings.refresh`.

<!--compose-->

A screen reader has the refresh as an action on the list itself.

<!--/compose-->

<!--svelte-->

In Svelte a keyboard and a screen reader also find a "Refresh" button just before the
list, which is drawn only while the keyboard is on it.

<!--/svelte-->

## Space: what a component gives, and what you add

**A component spaces what is inside it, and you space components from each
other.** The exceptions are the containers that also hold your content. A
`Card` pads round it but puts nothing between its children, a `Dialog` pads and
spaces it, and a sheet insets its header and its footer but not its body.
Where the table says *given*, add nothing. Where it says *yours*, add exactly that.

<!--compose-->

| Between | Space | Who |
|---|---|---|
| Rows in a group | `ListItemDefaults.Spacing`, 2dp: a hairline, not a step on the scale | Given by `ListGroup`, `ListSection` and `listSection`. Yours, as the `LazyColumn`'s arrangement, for `listGroup` |
| A section's title and what is above it | `md`, the title's own top padding | Given by `SectionHeader`, `ListSection`, `listSection` |
| A section's title and its rows' words | `ListItemDefaults.ContentInset`, 16dp in | Given. Put no padding on a title or a row |
| Sections on a page | `lg` | Yours: the page `Column`'s `spacedBy`. A lazy list's `listSection`s space themselves |
| The screen's edge and the content | `md` | Yours, in the scroller's content padding, beside the bars' |
| Under the last thing on a page | `xl` | Yours, at the foot of the content padding |
| Fields in a form | `md` | Yours: `spacedBy`, or `ListSection(spacing = Theme.spacing.md)` |
| Buttons or chips side by side | `xs` | Yours for buttons; given by `ChipGroup` and a `Dialog`'s `actions` |
| Blocks on a detail page: a heading, chips, a table | `md` | Yours |
| Cards in a list | `md`, or `sm` for small tiles in a grid | Yours |
| A card's edge and its content | `md` | Given by `Card` (`CardDefaults.ContentPadding`) |
| Things inside a card | `sm` | Yours: a `Column` inside it. The card's own column has no gap |
| A dialog's edge, and things in its body | `lg` round, `sm` between | Given. The body scrolls itself too |
| A sheet's edge and its header, or its footer | `md` | Given by `SheetHeader`, and a part pinned to the bottom |
| A sheet's edge and its body | `md` at the sides, the `safeArea` below | Yours: `BottomSheetDefaults.ContentPadding` |
| An empty, loading or failed state's edge | `lg` | Given. Place it; do not pad it |

<!--/compose-->

<!--svelte-->

| Between | Space | Who |
|---|---|---|
| Rows in a group | `--k-list-item-spacing`, 2px: a hairline, not a step on the scale | Given by `ListGroup` and `ListSection` |
| A section's title and its rows' words | `md` in | Given by `ListSection`. Put no padding on a title or a row |
| Sections on a page | `lg` | Yours: the `gap` of the page's grid |
| The screen's edge and the content | `md` | Yours, as padding on the content |
| Under the last thing on a page | `xl` | Yours, the same way |
| Fields in a form | `md` | Yours: a `gap`, or the `spacing` of a `ListSection` |
| Buttons or chips side by side | `xs` | Yours for buttons; given by `ChipGroup` and a `Dialog`'s `actions` |
| Blocks on a detail page: a heading, chips, a table | `md` | Yours |
| Cards in a list | `md`, or `sm` for small tiles in a grid | Yours |
| A card's edge and its content | `md` | Given by `Card` |
| Things inside a card | `sm` | Yours: an element inside it with a `gap` |
| A dialog's edge, and things in its body | `lg` round, `sm` between | Given. The body scrolls itself too |
| A sheet's edge and its header | `md` | Given by `SheetHeader` |
| A sheet's edge and its body | `md` at the sides, and `--k-sheet-bottom` as well below | Yours |
| An empty, loading or failed state's edge | `lg` | Given. Place it; do not pad it |

Each step is a variable, `gap: var(--k-spacing-lg)`.

<!--/svelte-->

[Tokens](tokens.md#spacing) has the scale itself. The step that is not here,
`xxs`, is mostly used inside components, between an icon and its label.

### A list: the group's hairline, and no gap of your own

<!--sample:PatternSectionedList-->
```kotlin
val list = rememberScrollbarListState()
val direction = LocalLayoutDirection.current
Scaffold(topBar = { TopBar { +"Stops" } }) { bars ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().scrollbar(list, contentPadding = bars),
        state = list,
        contentPadding = PaddingValues(
            start = bars.calculateStartPadding(direction) + Theme.spacing.md,
            top = bars.calculateTopPadding(),
            end = bars.calculateEndPadding(direction) + Theme.spacing.md,
            bottom = bars.calculateBottomPadding() + Theme.spacing.xl,
        ),
        // No `verticalArrangement`: each section spaces itself, a hairline
        // between its rows and a header's height above them, and an
        // arrangement would be added to both.
    ) {
        if (favourites.isEmpty() && nearby.isEmpty()) {
            // An item of the list, not a screen in place of it. The state
            // pads itself, so it takes no padding here.
            item(key = "empty") {
                EmptyState {
                    title { +"No stops yet" }
                    message { +"Star a stop and it will appear here." }
                }
            }
        }
        // A key is the whole list's, so two sections that can hold the
        // same stop key their rows apart.
        listSection(favourites, key = { "favourite/${it.name}" }, title = { +"Favourites" }) { stop, position ->
            ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
        }
        listSection(nearby, key = { "nearby/${it.name}" }, title = { +"Nearby" }) { stop, position ->
            ListItem(onClick = { openStop(stop.name) }, position = position) {
                +stop.name
                supporting { +"${stop.routes} routes" }
            }
        }
    }
}
```

<!--compose-->

```kotlin
// Not this: each row is a group of one, rounded all round, and the gap is a
// guess. At `sm` the rows read as separate cards; at none, as one slab with
// notches cut in it.
LazyColumn(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
    items(stops) { stop -> ListItem(onClick = { openStop(stop.name) }) { +stop.name } }
}
```

- **Rows in a `LazyColumn` come through `listSection`.** It gives each row its
  position, the hairline above it and the header's space above the section, so
  the list takes no arrangement. An item of your own mixed in, such as a row of
  filter chips above the first section, sits flush on the section's own space.
- **Use `listGroup` only for a list that is one group.** It cannot space itself, so
  the list's `verticalArrangement` is the hairline: `spacedBy(ListItemDefaults.Spacing)`.
  Two `listGroup`s in one list have only that hairline between them, and read as
  one group with the wrong corners. A `listSection` each, titled or not, keeps
  them apart.
- **A header over rows is `SectionHeader`, or a section's `title`**, never a
  `Text` with padding. It lines its words up with the rows' and is announced as
  a heading.
- **No `Divider` between rows or between sections.** The hairline and the
  header's space already separate them.
- **`PullToRefresh` wraps the scroller and pads nothing.** The padding stays the
  list's `contentPadding`. Give the refresh `indicatorPadding` only where a bar
  is drawn over the list.
- **A top bar that collapses** sits above the list in a `Column` carrying
  `Modifier.topBarCollapse(collapse)`, and the list takes no top padding for
  it. A hero bar drawn over the list follows `rememberTopBarCollapseState(list)`
  instead, and the list starts under it with `collapse.openHeight` in its top
  padding. [TopBar](components/top-bar.md#large-and-how-it-collapses) has both.

<!--/compose-->

<!--svelte-->

```svelte
<!-- Not this: each row is a group of one, rounded all round, and the gap is a
     guess. The rows read as separate cards. -->
<div style="display: grid; gap: var(--k-spacing-sm)">
	{#each stops as stop (stop.id)}
		<ListItem label={stop.name} href="/stops/{stop.id}" />
	{/each}
</div>
```

- **Each group is a `ListGroup` or a `ListSection` of its own**, with an `{#each}` in it
  that has a key. Two groups in one read as one, with the wrong corners. A long list is
  the same thing, with
  [the browser drawing only what is near the screen](components/list-section.md#in-a-lazy-list-listsection).
- **A title over rows is the section's `title`**, or a `SectionHeader`, never a `Text`
  with padding. It lines its words up with the rows' and is a real heading, so that a
  screen reader can go from one section to the next.
- **No divider between rows or between sections.** The hairline and the space already
  separate them.
- **An empty list is an `EmptyState` where the rows would be**, and not another page.
- **A top bar that collapses** is told of the scroll by `{@attach topBarCollapse(collapse)}`.
  [TopBar](components/top-bar.md#large-and-how-it-collapses) has how.

<!--/svelte-->

### A page of sections

A screen like settings is a scrolling page with its sections spaced by `lg`, and
each section spaces its own rows.

<!--sample:PatternSettingsPage-->
```kotlin
var alerts by remember { mutableStateOf(true) }
val scroll = rememberScrollState()
Scaffold(topBar = { TopBar { +"Settings" } }) { bars ->
    Column(
        // The scroller fills the screen, with the bar on its edge. The
        // bars' padding and the page's margin come after the scroll, so
        // they are inside what scrolls.
        Modifier
            .fillMaxSize()
            .scrollbar(scroll, contentPadding = bars)
            .verticalScroll(scroll)
            .padding(bars)
            .padding(horizontal = Theme.spacing.md),
        // Between the sections. Inside one, the section spaces its rows.
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
    ) {
        ListSection(title = { +"Saved" }) {
            ListGroup {
                item("Favourites", icon = Tabler.Outline.Star) { open("Favourites") }
                item("Notifications", icon = Tabler.Outline.Bell) { open("Notifications") }
            }
        }
        ListSection(
            title = { +"Alerts" },
            footer = { +"Delays and diversions on the lines you use." },
        ) {
            SelectionRow(selected = alerts, onSelectedChange = { alerts = it }, role = Role.Switch) {
                +"Service alerts"
                trailing { Switch(alerts, onCheckedChange = null) }
            }
        }
    }
}
```

<!--sample:PatternSettingsPage-->
```svelte
<script lang="ts">
	import { ListItem, Scaffold, SelectionRow, Switch, Text, TopBar } from '@kontour-labs/ui';

	let alerts = $state(true);
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Settings" />{/snippet}
	<main>
		<section>
			<Text as="h2" textStyle="titleSmall">Saved</Text>
			<div class="group">
				<ListItem label="Favourites" href="/favourites" position="first" />
				<ListItem label="Notifications" href="/notifications" position="last" />
			</div>
		</section>
		<section>
			<Text as="h2" textStyle="titleSmall">Alerts</Text>
			<SelectionRow role="switch" label="Service alerts" bind:selected={alerts} position="only">
				{#snippet trailing()}<Switch />{/snippet}
			</SelectionRow>
		</section>
	</main>
</Scaffold>

<style>
	/* Between the sections. Inside one, the group spaces its rows. */
	main {
		display: grid;
		gap: var(--k-spacing-lg);
		padding: 0 var(--k-spacing-md) var(--k-spacing-xl);
	}
	section {
		display: grid;
		gap: var(--k-spacing-xs);
	}
	section > :global(h2) {
		padding-inline: var(--k-spacing-md);
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
```

<!--compose-->

A `ListSection` that holds rows of its own, without a `ListGroup`, gives them the
hairline but not their corners. Pass each a `position` from
`GroupPosition.of(index, count)`. If it holds anything that is not a row, it puts its
title flush with that and not 16dp in. Fields in it want `spacing = Theme.spacing.md`.

<!--/compose-->

<!--svelte-->

In Svelte each of those sections can be a `ListSection` with a `title` and the rows
inside it, which then needs none of the styles the example gives its headings and
groups. If it holds anything that is not a row, it puts its title flush with that and
not 16px in. Fields in it want `spacing="var(--k-spacing-md)"`.

<!--/svelte-->

### A form, and the buttons under it

<!--sample:PatternSheetForm-->
```kotlin
val name = rememberTextFieldState()
val stop = rememberTextFieldState()
ModalBottomSheet(visible = open, onDismissRequest = onClose) { safeArea ->
    // The header insets itself. What comes under it is not inset at all:
    // it takes the sheet's margin at the sides, and the gesture bar below.
    SheetHeader { +"New favourite" }
    Column(
        Modifier
            .padding(horizontal = BottomSheetDefaults.ContentPadding)
            .padding(bottom = BottomSheetDefaults.ContentPadding + safeArea.calculateBottomPadding()),
        // Between fields. A field's label and its helper or error are its
        // own, and the column grows by a line while an error shows.
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        TextField(name, label = "Name", modifier = Modifier.fillMaxWidth())
        TextField(stop, label = "Stop", supporting = "As it is on the sign", modifier = Modifier.fillMaxWidth())
        // Two answers share the row equally, as a dialog's do: the way
        // out first, the action at the end.
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
            Button(onClick = onClose, variant = ButtonVariant.Secondary, modifier = Modifier.weight(1f)) {
                +"Cancel"
            }
            Button(onClick = { save(); onClose() }, modifier = Modifier.weight(1f)) { +"Save" }
        }
    }
}
```

<!--sample:PatternSheetForm-->
```svelte
<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader, TextField } from '@kontour-labs/ui';

	let { open = $bindable(false) }: { open?: boolean } = $props();
	let name = $state('');
	let stop = $state('');

	function submit(event: SubmitEvent) {
		event.preventDefault();
		save(name, stop);
		open = false;
	}
</script>

<ModalBottomSheet bind:visible={open} paneTitle="New favourite">
	<!-- The header insets itself. What comes under it is not inset at all. -->
	<SheetHeader label="New favourite" />
	<form onsubmit={submit}>
		<TextField label="Name" bind:value={name} />
		<TextField label="Stop" supporting="As it is on the sign" bind:value={stop} />
		<!-- Two answers share the row equally, as a dialog's do: the way out
		     first, the action at the end. -->
		<div class="buttons">
			<Button variant="secondary" onclick={() => (open = false)}>Cancel</Button>
			<Button type="submit">Save</Button>
		</div>
	</form>
</ModalBottomSheet>

<style>
	form {
		display: grid;
		gap: var(--k-spacing-md);
		/* The sheet's margin at the sides, and the home indicator below. */
		padding: 0 var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-md));
	}
	.buttons {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: var(--k-spacing-xs);
	}
</style>
```

- **Fields are `md` apart, and own their words.** The label is `label`, the
  hint `supporting`, the error `errorMessage`. Put no `Text` above or below a field, and
  no fixed height on the column, since the message slot opens under a field
  in error.
<!--compose-->

- **One action is a `Button` at `fillMaxWidth()`. Two share the row** with
  `weight(1f)` each, the `Secondary` one first. The button does not pad
  itself, so the gap is yours.
- **In a `Dialog`, the buttons go in `actions`** (`cancel()`, `confirm("Save") { … }`),
  never in the body. The dialog lays them out this way, keeps them on screen
  while the body scrolls, and stacks them when a label will not fit.

<!--/compose-->

<!--svelte-->

- **One action is a `Button` as wide as the form. Two share the row** equally, the
  `secondary` one first. The button does not pad itself, so the gap is yours.
- **A form is a `<form>`**, and its action a `type="submit"`, so that Enter sends it and a
  password manager knows it. [Forms](navigation3.md) have the rest.
- **In a `Dialog`, the buttons go in `actions`**, never in the body. The dialog lays them
  out this way, keeps them on screen while the body scrolls, and stacks them when a label
  will not fit.

<!--/svelte-->

### Containers: cards, dialogs, sheets

<!--sample:PatternCard-->
```kotlin
// The card pads itself and stacks what it holds with no gap, so the
// column inside it does the spacing.
Card(Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
        Text("Perth Underground", style = Theme.typography.titleSmall)
        Text("Platform 2 · Joondalup line", colour = Theme.colours.contentMuted)
    }
}
```

<!--sample:PatternCard-->
```svelte
<script lang="ts">
	import { Card, Text } from '@kontour-labs/ui';
</script>

<!-- The card pads itself and puts no gap between what it holds, so what is
     inside it does the spacing. -->
<Card>
	<div class="content">
		<Text textStyle="titleSmall">Perth Underground</Text>
		<Text colour="contentMuted">Platform 2 · Joondalup line</Text>
	</div>
</Card>

<style>
	.content {
		display: grid;
		gap: var(--k-spacing-sm);
	}
</style>
```

<!--compose-->

- **A `Card` is for a block of mixed content**, not for rows. A group of rows
  is already a surface, and a card round one is two edges. Put no `padding` on
  its content. To run an image or a list to its edge, pass
  `contentPadding = PaddingValues(0.dp)`.
- **A `Dialog`'s body is padded, spaced and scrolled for you.** Write its
  children straight in, with no `padding` and no `verticalScroll`, and no `Column`
  unless the gap should differ from `sm`. Put the title in `title`, not in a `Text`.
- **A sheet's body is yours to inset**, as above: `BottomSheetDefaults.ContentPadding`
  at the sides, and its `safeArea` at the foot, as `padding` on a `Column` or
  `contentPadding` on a `LazyColumn`. A `SheetHeader` insets itself, and so
  does a part pinned with `part(pin = SheetPartPin.Bottom)`. Anything else, including
  a part pinned to the top, takes the inset at its sides from you.

<!--/compose-->

<!--svelte-->

- **A `Card` is for a block of mixed content**, not for rows. A group of rows is already a
  surface, and a card round one is two edges. Put no padding on its content. To run an
  image to its edge, pass `contentPadding={0}`.
- **A `Dialog`'s body is padded, spaced and scrolled for you.** Write its children straight
  in, and the title in `title`.
- **A sheet's body is yours to inset**, as above: `md` at the sides, and
  `var(--k-sheet-bottom)` at the foot, which is the phone's home indicator. A
  `SheetHeader` insets itself.

<!--/svelte-->

### Empty, loading and failed

`EmptyState`, `LoadingState` and `ErrorState` pad themselves by `lg` and centre
across the width. Swap between them and the content with `StateSwitcher`, which
fades one into the next.

<!--compose-->

In a list, the state is an `item` of it, as above, so the list keeps its scroll, its
header and its pull to refresh. On a screen of its own, centre it in a
`Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center)`.

<!--/compose-->

Put no padding round any of them. [Empty state](components/empty-state.md)
has what each should say.

## Numbers come from the theme

```kotlin
// Not this
Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Departures", fontSize = 20.sp, colour = Color(0xFF1B1B1F))
}

// This
Column(Modifier.padding(Theme.spacing.md), verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
    Text("Departures", style = Theme.typography.titleMedium)
}
```

```svelte
<!-- Not this -->
<section style="padding: 16px">
	<h2 style="font-size: 20px; color: #1b1b1f">Departures</h2>
</section>

<!-- This -->
<section style="padding: var(--k-spacing-md)">
	<Text as="h2" textStyle="titleMedium">Departures</Text>
</section>
```

A literal is right in one theme and wrong in every other. A colour that reads on
white disappears in dark mode, fails at high contrast, and ignores a reskin.
The theme's colours, spacing, type, shapes and motion follow all of them.

A component's own colour defaults to the right one for where it sits. Pass a colour
only to change what it means, as for a destructive button or a tone on a tag, and pass
the token for that meaning. [Tokens](tokens.md) lists them.

<!--compose-->

The same goes for `Text` and `Icon`. Use the library's, from
`io.kontour.ui.foundation`, which take the colour of the surface they are on. Compose's
`BasicText` does not, and draws black on a dark surface.

<!--/compose-->

<!--svelte-->

In Svelte your own elements take the theme too, since a token is a CSS variable:
`color: var(--k-colour-content-muted)`.

<!--/svelte-->

## An icon on its own says what it does

<!--sample:PatternIconOnly-->
```kotlin
// An icon with no words beside it says what it does to a screen reader.
IconButton(onClick = { delete() }, icon = Tabler.Outline.Trash, contentDescription = "Remove favourite")
```

<!--sample:PatternIconOnly-->
```svelte
<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
</script>

<!-- An icon with no words beside it says what it does to a screen reader. -->
<IconButton icon={IconTrash} aria-label="Remove favourite" onclick={remove} />
```

The name is required on `IconButton` for that reason. In a slot beside words, such as a
bus leading a row that says "Perth Underground", an icon is decoration, and the row is
announced by its words. Name what the icon does, "Remove favourite", not what it shows,
"Trash".

## An overlay is state, not composition

<!--sample:PatternDialog-->
```kotlin
var open by remember { mutableStateOf(false) }
Button(onClick = { open = true }) { +"Rename" }

// Always composed, shown by `visible`: it animates in and out, and takes
// the back gesture while it is open. It draws in the root's `OverlayHost`,
// wherever in the tree it is written.
val name = rememberTextFieldState("Perth Underground")
Dialog(
    visible = open,
    onDismissRequest = { open = false },
    title = { +"Rename favourite" },
    actions = {
        cancel()
        confirm("Save") {
            rename(name.text.toString())
            open = false
        }
    },
) {
    // The label is the field's own: it is what a screen reader reads for it,
    // and what stays when the field has text in it.
    TextField(name, label = "Name")
}
```

<!--sample:PatternDialog-->
```svelte
<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, TextField } from '@kontour-labs/ui';

	let open = $state(false);
	let name = $state('Perth Underground');

	function save() {
		rename(name);
		open = false;
	}
</script>

<Button onclick={() => (open = true)}>Rename</Button>

<!-- Always written, shown by `visible`: it animates in and out. It draws in the
     root's `OverlayHost`, wherever it is written. -->
<Dialog bind:visible={open} title="Rename favourite">
	<!-- The label is the field's own: it is what a screen reader reads for it,
	     and what stays when the field has text in it. -->
	<TextField label="Name" bind:value={name} />
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm onclick={save}>Save</DialogConfirm>
	{/snippet}
</Dialog>
```

<!--compose-->

- **Write `visible = open`, not `if (open) Dialog(…)`.** A dialog composed only while
  open has no time to leave. It vanishes on the frame it is closed, and its state goes
  with it.
- **`onDismissRequest` closes it.** The back gesture, Escape and a tap on the
  scrim all ask through it. Ignore it only for a dialog that must be answered.

<!--/compose-->

<!--svelte-->

- **`bind:visible={open}`.** Escape, a tap on the scrim and the cancel button all close it
  by putting `open` back, so there is nothing else to wire. `dismissible={false}` is only
  for a dialog that must be answered.

<!--/svelte-->

- **A field's label is its `label`,** not a `Text` above it. With a `Text`, a screen
  reader reads the field as unnamed, and the words do not move when the field
  has focus.
- **Choose the overlay for the job.** A toast says something happened. A banner
  says something is true until it is fixed. A dialog asks a question. A sheet
  holds a task. [Overlays](overlays.md) has the table, and the reasons.

## Smooth: what makes an app feel slow

<!--compose-->

An app on Compose rarely feels sluggish because of a component. Usually the build being
judged is a slow one, or a value that changes every frame is read in the wrong place.

### Judge the build you ship

A debug build is slow in ways a release build is not, and two of them are easy
to mistake for the library:

- **Android: R8 on, and compiled.** Compose leaves source information and trace calls in
  every composable for R8 to strip. A release build with `isMinifyEnabled = false` keeps
  them, and loses the inlining Compose relies on. Also, much of the app runs interpreted
  until the phone has compiled it, after its first idle night or from a baseline
  profile. To judge it as it will settle:

  ```kotlin
  // build.gradle.kts, the app's
  buildTypes {
      release {
          isMinifyEnabled = true
          isShrinkResources = true
          proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      }
  }
  ```

  then `adb shell cmd package compile -m speed -f <your.package>` after
  installing it.
- **iOS: Release, and not under the debugger.** The Kotlin framework is built
  from Xcode's configuration, so a Debug run is unoptimised Kotlin/Native. An
  app started from Xcode also runs with its debugger and Metal's validation attached.
  Run Release, then open the app from the home screen. On a ProMotion phone, the app
  needs `CADisableMinimumFrameDurationOnPhone` in `Info.plist` to go past 60Hz.

<!--/compose-->

<!--svelte-->

In Svelte, an app usually feels slow because more than needs it reads a value that
changes on every frame, or because a style has the page laid out again. Judge
`vite build`, not the dev server.

<!--/svelte-->

### Read what moves where it is used

<!--compose-->

A value that changes every frame, such as a scroll position, a drag or an animation,
recomposes whatever reads it in composition, every frame. There are two ways to avoid
that.

<!--/compose-->

<!--svelte-->

A scroll position changes on every frame, and Svelte runs again whatever reads it. There
are two ways to have it run less.

<!--/svelte-->

**Ask the scroll a question, and derive the answer:**

<!--compose-->

```kotlin
// Not this, in a screen's composable: the read is the screen's, so the whole
// screen recomposes each time the list scrolls past a row.
val atTop = list.firstVisibleItemIndex == 0
```

<!--/compose-->

<!--sample:PatternScrollAnswer-->
```kotlin
val list = rememberScrollbarListState()
// A question about the scroll, answered in a derived state: the screen
// recomposes when the answer changes, not on every pixel the list moves.
val atTop by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().scrollbar(list), state = list) {
        listSection(stops, key = { it.name }) { stop, position ->
            ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
        }
    }
    ExtendedFloatingActionButton(
        onClick = { plan() },
        icon = Tabler.Outline.Route,
        contentDescription = "Plan a trip",
        expanded = atTop,
        modifier = Modifier.align(Alignment.BottomEnd).padding(Theme.spacing.md),
    ) {
        +"Plan a trip"
    }
}
```

<!--sample:PatternScrollAnswer-->
```svelte
<script lang="ts">
	import { ExtendedFloatingActionButton } from '@kontour-labs/ui';
	import { IconRoute } from '@tabler/icons-svelte-runes';
	import { scrollY } from 'svelte/reactivity/window';

	// A question about the scroll, answered in a `$derived`: the button hears
	// when the answer changes, not of every pixel the page moves.
	const atTop = $derived((scrollY.current ?? 0) < 8);
</script>

<ExtendedFloatingActionButton icon={IconRoute} aria-label="Plan a trip" expanded={atTop} onclick={plan}>Plan a trip</ExtendedFloatingActionButton>
```

<!--compose-->

**Or read it in the layout or the draw**, which Compose re-runs on its own
without composing anything. Use the lambda forms, `graphicsLayer { }`, `offset { }` and
`drawBehind { }`, and not the value forms:

```kotlin
// Not this: a new alpha is a new modifier, so the header recomposes every frame.
HeroHeader(Modifier.alpha(1f - scroll.value / 300f))
```

<!--/compose-->

<!--svelte-->

**Or give it to one style that costs nothing to change**: `opacity`, `translate`, `scale`
or `rotate`. A `height` or a `top` that follows the scroll has the browser lay the page
out on every frame.

<!--/svelte-->

<!--sample:PatternFadeOnScroll-->
```kotlin
val scroll = rememberScrollState()
Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
    // The value is read inside the layer's block, which Compose re-runs on
    // its own, without composing or measuring anything: the header fades
    // as the page scrolls, and nothing else is asked to change.
    HeroHeader(
        Modifier.graphicsLayer {
            alpha = 1f - (scroll.value / FadeDistancePx).coerceIn(0f, 1f)
        },
    )
    Departures()
}
```

<!--sample:PatternFadeOnScroll-->
```svelte
<script lang="ts">
	import { scrollY } from 'svelte/reactivity/window';

	const fadeDistance = 300;
	const opacity = $derived(1 - Math.min(1, Math.max(0, scrollY.current ?? 0) / fadeDistance));
</script>

<!-- One style of one element moves with the scroll. Opacity is drawn without
     laying the page out again. -->
<header style:opacity>
	<h1>Perth Underground</h1>
</header>
```

<!--compose-->

The library's own components already take their moving values this way: a top bar's
collapse, a sheet's offset, a pull's distance. This is about your code around them.

<!--/compose-->

### A colour that follows state: animate the state, mix the theme's colours

<!--compose-->

A colour animated towards one of the theme's lags a theme switch. The theme's new colour
is a new target, so the colour fades to it over its own 150ms, behind a page that has
already changed, and recomposes on each frame of the way:

```kotlin
// Not this: a theme switch changes the target, and the dot fades on its own
// after the page around it has changed.
val fill by animateColorAsState(if (live) Theme.colours.accent.container else Theme.colours.surfaceRaised)
```

Animate the state instead, from 0 to 1, and mix the theme's two colours by it
where it is drawn:

<!--/compose-->

<!--svelte-->

A `transition` on a colour fades whenever the colour changes. A change of theme changes
it too, so the dot fades behind a page that has already changed. Animate the state
instead, from 0 to 1, and mix the theme's two colours by it:

<!--/svelte-->

<!--sample:PatternStateColour-->
```kotlin
// The state is what animates, not the colour. The two ends are the theme's
// on this frame, so a theme switch moves them at once and only a change of
// `live` fades; mixed in the draw, so the fade composes nothing.
val lit by animateFloatAsState(if (live) 1f else 0f, Theme.motion.tweenFast())
val off = Theme.colours.surfaceRaised
val on = Theme.colours.accent.container
Box(Modifier.size(12.dp).drawBehind { drawCircle(lerp(off, on, lit)) })
```

<!--sample:PatternStateColour-->
```svelte
<script lang="ts">
	let { live }: { live: boolean } = $props();
</script>

<!-- The state is what moves, not the colour. The two ends are the theme's, so a
     theme switch changes them at once and only a change of `live` fades. -->
<span class={['dot', { live }]}></span>

<style>
	@property --lit {
		syntax: '<number>';
		inherits: false;
		initial-value: 0;
	}
	.dot {
		--lit: 0;
		display: block;
		width: 12px;
		height: 12px;
		border-radius: 50%;
		background-color: color-mix(in srgb, var(--k-colour-accent-container) calc(var(--lit) * 100%), var(--k-colour-surface-raised));
		transition: --lit var(--k-motion-tween-fast);
	}
	.live {
		--lit: 1;
	}
</style>
```

A theme switch then moves both ends at once, with the theme, and a change of `live`
fades as before.

<!--compose-->

The library's own controls do this from 0.5.1. A button, a switch, a tab or a chip
changes with the theme, and fades only for a change of its own.

<!--/compose-->

<!--compose-->

### An offscreen layer costs its whole area, every frame

Three things draw the content into a buffer of its own first, then onto the screen: a
`graphicsLayer` with an alpha below 1, a `compositingStrategy` of `Offscreen`, and a
blend mode that erases. Round a full-height list, that is a second full-screen pass on
every frame it scrolls, which a slow phone feels:

```kotlin
// Not this: the whole list drawn offscreen on every frame, to fade 24dp at
// each end.
LazyColumn(
    Modifier
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.05f to Color.Black), blendMode = BlendMode.DstIn)
        },
    state = list,
) { … }
```

<!--sample:PatternFadedList-->
```kotlin
val list = rememberLazyListState()
// The list's own fade: a layer on each 24dp edge, and the rows between
// them drawn straight on, as on a list with no fade at all.
LazyColumn(Modifier.fillMaxSize().fadingEdges(list), state = list) {
    listSection(stops, key = { it.name }) { stop, position ->
        ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
    }
}
```

`Modifier.fadingEdges` puts a layer on each fade strip, only while there is something
past that edge, and draws the rows between them straight on. In the software renderer,
a scrolling frame of a full-height list took 78ms with the whole list in a layer, and
takes 15ms this way. Do the same with any layer of your own: keep it to what needs it,
and on only while it does.

### A gesture's pointer block holds no coroutine of its own

Don't keep a launched coroutine's `Job` in a local of a gesture's
`awaitPointerEventScope` block. Kotlin/Native compiles that block differently from the
JVM. A `Job` held there across the block's suspensions kills the app on the next move of
the finger, with `Unexpected receiver type: StandaloneCoroutine`. This happens on iOS
only. Android, the desktop and every JVM test run it, because the JVM does not check
what Kotlin/Native did.

```kotlin
// Not this: the job is a local of the restricted block, alive across
// `awaitPointerEvent`. Fine on the JVM; on iOS, a crash on a later move.
Modifier.pointerInput(Unit) {
    awaitPointerEventScope {
        var following: Job? = null
        while (true) {
            awaitPointerEvent()
            if (following?.isActive != true) following = scope.launch { withFrameNanos { } }
        }
    }
}
```

Keep anything launched from a gesture on an object made outside the block, such as the
gesture's state or a `remember`ed holder, and have the block call it:

```kotlin
class FrameFollower(private val scope: CoroutineScope) {
    private var job: Job? = null

    fun follow() {
        if (job?.isActive == true) return
        job = scope.launch { withFrameNanos { } }
    }
}

val frames = remember { FrameFollower(scope) }
Modifier.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent()
            frames.follow()
        }
    }
}
```

Test a gesture on an iPhone as well as on the JVM, because no JVM test can see this
fault.

### A lazy list knows its rows

Give `items` a `key`, so a row that moves keeps its state and its animations and is not
rebuilt in its new place. `listGroup` takes one too. Where rows are of different kinds,
such as a header, a stop and an advert, give each kind a `contentType`. The list then
reuses a stop for a stop, and never a header for one.

<!--/compose-->

<!--compose-->

## Material stays out

The library is built on Compose Foundation, without Material. Don't add Material
components beside it. `MaterialTheme` is not provided, so a Material button draws in
Material's default palette, its own type scale and its own ripple, beside components
that follow the app's theme. Look for the component in [the map](components.md) first,
which lists them by what they are for. Where there is none, build on the library's
`Surface`, `Text` and `Modifier.pressable`, which carry the theme, the press feedback and
the accessibility the rest of the app has.

<!--/compose-->
