# `ListSection` / `SectionHeader`

A titled group. A `SectionHeader`'s title is a heading, so a screen reader can jump
between sections without walking every row.

<!--sample:ListSectionBasics-->
```kotlin
// The section owns the rounding: `position` tells each row whether it is the
// first, the last, both or neither, so a group reads as one card rather than
// as a stack of separate ones.
ListSection(
    title = { +"Appearance" },
    supporting = { +"How the app looks on this device" },
    // Above the rows is what the group *is*; below them is what it *does*.
    footer = { +"Always dark keeps the screen dark even when the system is light." },
) {
    SelectionRow(onClick = { save() }, position = GroupPosition.First) {
        +"Theme"
        supporting { +"Match system" }
    }
    SelectionRow(onClick = { save() }, position = GroupPosition.Last) {
        +"Text size"
        supporting { +"Default" }
    }
}
```

<!--sample:ListSectionBasics-->
```svelte
<script lang="ts">
	import { ListSection, SelectionRow } from '@kontour-labs/ui';
</script>

<!-- The section rounds the first row and the last, so a group reads as one card
	rather than as a stack of separate ones. Above the rows is what the group is;
	below them is what it does. -->
<ListSection
	title="Appearance"
	supporting="How the app looks on this device"
	footer="Always dark keeps the screen dark even when the system is light."
>
	<SelectionRow label="Theme" supporting="Match system" onclick={save} />
	<SelectionRow label="Text size" supporting="Default" onclick={save} />
</ListSection>
```

<!--svelte-->
In Svelte a section's rows work out their own corners, so none is given a
`position`, and an `{#each}` can add and take away what it likes.
<!--/svelte-->

## Not only rows

A section holds whatever goes in it: a paragraph, a field, a chart, a card, a row
of buttons. Its words line up with what they sit beside. Over rows, the title, its
supporting line and the footer start 16dp in, where a row's own content starts, so the words make one column down the section.
Over anything else they start at the edge, where that content does. A title 16dp
in from a paragraph at the edge looks like a mistake.

<!--sample:ListSectionOtherContent-->
```kotlin
var units by remember { mutableStateOf(0) }

// Not rows: a paragraph and a control. The title and footer start where
// they do, at the edge, rather than in where a row's words would be.
ListSection(
    title = { +"Planning" },
    footer = { +"Used to work out how long the walks between stops take." },
    // Separate things rather than one card, so the room a form has.
    spacing = Theme.spacing.md,
) {
    Text("Trips are planned at the speed you walk, in the units you read distances in.")
    SegmentedControl(
        options = listOf("Kilometres", "Miles"),
        selectedIndex = units,
        onSelectedIndexChange = { units = it },
        modifier = Modifier.fillMaxWidth(),
    )
}
```

<!--sample:ListSectionOtherContent-->
```svelte
<script lang="ts">
	import { ListSection, SegmentedControl, Text } from '@kontour-labs/ui';

	let units = $state('Kilometres');
</script>

<!-- Not rows: a paragraph and a control. The title and footer start where they
	do, at the edge, rather than in where a row's words would be. They are
	separate things rather than one card, so they have the room a form has. -->
<ListSection
	title="Planning"
	footer="Used to work out how long the walks between stops take."
	spacing="var(--k-spacing-md)"
>
	<Text>Trips are planned at the speed you walk, in the units you read distances in.</Text>
	<SegmentedControl
		options={['Kilometres', 'Miles']}
		bind:value={units}
		aria-label="Units"
		style="width: 100%"
	/>
</ListSection>
```

The title follows whatever is **first** in the section and the footer whatever is
**last**, so a control above a run of rows has its title at the edge and its
footer in. A `ListItem` is a row, and so is anything built on one:
`SelectionRow`, `DisclosureListItem`, `ExpandingListItem`, a row in
`SwipeActions`. A row inside a padded card does not count, because the card is
what is first. The section measures this and does not guess from the types.

<!--compose-->
Each row reports its top and bottom to the layout, and the section asks whether its
content starts and ends with one.

To choose the inset yourself, set `textInset`. `textInset = 0.dp` is flush
whatever is inside. `textInset = ListItemDefaults.ContentInset` lines the words up
as if over rows, for example over a card whose content starts 16dp in.
<!--/compose-->

<!--svelte-->
In Svelte, to choose the inset yourself, set `textInset`. `textInset={0}` is flush
whatever is inside. `textInset="var(--k-spacing-md)"` lines the words up as if over
rows, for example over a card whose content starts 16px in.
<!--/svelte-->

**The gap is yours to set.** The default `spacing` between a section's children is
the hairline that makes a group of rows read as one object, and anything else gets
the same gap. A paragraph, a field or a control is a separate thing, so give it
the space a form has, the theme's `md`, as above. The same `spacing`
is the gap under the heading and above the footer, so a form's wider gap opens
there too. The heading and footer also keep their own padding.

## In a lazy list: `listSection`

<!--compose-->
A `LazyColumn` puts the same gap between all its items, and a sectioned list needs
two: the hairline between a group's rows and the space before the next heading.
`listSection` draws both, with the heading, each row's `position` and the footer,
so leave the column's `verticalArrangement` alone.
<!--/compose-->

<!--svelte-->
In Svelte there is no lazy list and no `listSection`. A long list is `ListSection`s
one after another, each with its `{#each}`, and all of its rows are in the page, so
the browser's search finds every one. `content-visibility` keeps that quick, by
having the browser draw only the sections near the screen:
<!--/svelte-->

<!--sample:ListSectionLazy-->
```kotlin
// Sections in a lazy list. Each draws its heading, its rows a hairline
// apart with their corners worked out, and the space before the next —
// so the `LazyColumn` sets no `verticalArrangement` of its own.
LazyColumn {
    listSection(favourites, key = { it.name }, sectionKey = "favourites", title = { +"Favourites" }) { stop, position ->
        ListItem(onClick = { save() }, position = position) { +stop.name }
    }
    listSection(
        nearby,
        key = { it.name },
        sectionKey = "nearby",
        title = { +"Nearby" },
        footer = { +"Within a ten-minute walk." },
    ) { stop, position ->
        ListItem(onClick = { save() }, position = position) {
            +stop.name
            supporting { +"${stop.routes} routes" }
        }
    }
}
```

<!--sample:ListSectionLazy-->
```svelte
<script lang="ts">
	import { ListItem, ListSection } from '@kontour-labs/ui';

	let { favourites, nearby }: { favourites: Stop[]; nearby: Stop[] } = $props();
</script>

<!-- Sections in a long list. Each has its heading, its rows a hairline apart
	with their corners worked out, and the space before the next. The key is
	what lets the rows slide as the list changes, and `content-visibility` has
	the browser draw only what is near the screen. -->
<div class="list">
	{#if favourites.length}
		<ListSection title="Favourites">
			{#each favourites as stop (stop.name)}
				<ListItem label={stop.name} onclick={() => openStop(stop.name)} />
			{/each}
		</ListSection>
	{/if}
	<ListSection title="Nearby" footer="Within a ten-minute walk.">
		{#each nearby as stop (stop.name)}
			<ListItem label={stop.name} supporting="{stop.routes} routes" onclick={() => openStop(stop.name)} />
		{/each}
	</ListSection>
</div>

<style>
	.list > :global(*) {
		content-visibility: auto;
		contain-intrinsic-block-size: auto 600px;
	}
</style>
```

<!--compose-->
Each section adds one item for its header, one for each row and one for its
footer. That is what [`indexedBy`](index-scroller.md) counts for an
`IndexScroller`, where each letter is a section without a footer. An empty
section draws nothing.
<!--/compose-->

<!--svelte-->
In Svelte a section with no rows still draws its title, so put an `{#if}` round one
that can be empty, as above.
<!--/svelte-->

When a filter adds or takes away rows, the others slide to their new places.

<!--compose-->
Give `key` so the moves follow each row, and `sectionKey` for a section that comes
and goes as a whole. A `key` is saved with the list, as any lazy item's is, so on
Android it has to be something a `Bundle` holds, such as a string or a number. A
`sectionKey` can be anything whose `toString()` tells the sections apart, because
the section makes its own string keys from it.
<!--/compose-->

<!--svelte-->
In Svelte any `ListSection` does this, and a key on the `{#each}` is what lets it:
without one it is the words that change places and not the rows. A row that goes fades
out where it was, and a new one fades in.
<!--/svelte-->

**Laying sections out**: on a page, sections are the theme's `lg` apart.

<!--compose-->
In a `LazyColumn`, `listSection` spaces itself and the list takes no arrangement.
<!--/compose-->

[Patterns](../patterns.md#a-list-the-groups-hairline-and-no-gap-of-your-own) has
both.

---

## Accessibility

`title` is a heading, so a screen reader can jump between the sections of a settings
screen without walking every row.

<!--svelte-->
In Svelte it is an `<h2>`, which is right under a page's own `<h1>`. For a section
inside another, set `headingLevel`.
<!--/svelte-->

The gap and the corners group rows only visually. The heading is what groups them
for a screen reader, so a run of rounded rows with no heading looks like a group
and is not one.

`footer` is announced after the rows, in reading order. Put a caveat about the
whole group there. In the last row's `supporting` it reads as being about that
row.

At high contrast the title, supporting line and footer take the enhanced scheme's
muted colours. The section draws no line of its own. Each
[`ListItem`](list-item.md) in it takes the edge a row takes at this tier.

<!--compose-->
Nothing in a `ListSection` moves. A `listSection`'s rows slide to their new places
when the list changes.
<!--/compose-->

Under reduced motion the rows of a list that changes appear and go in place, with the
fade and without the slide.
