# `Scaffold`

The frame a screen sits in: a top bar, a bottom bar, a floating action button,
and content that scrolls under the bars rather than being squeezed between them.

<!--sample:ScaffoldBasics-->
```kotlin
Scaffold(
    topBar = { TopBar { +"Favourites" } },
    floatingActionButton = {
        FloatingActionButton(
            icon = Tabler.Outline.Star,
            contentDescription = "Add a favourite",
            onClick = { add() },
        )
    },
) { padding ->
    // The list's content padding, not the list's own: its rows start below
    // the bar and scroll *under* it. The padding clears the bars and the
    // window's edges, not the button, so the list adds the button's room
    // under its last row: its height, over its margin.
    val direction = LocalLayoutDirection.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = padding.calculateStartPadding(direction) + Theme.spacing.md,
            top = padding.calculateTopPadding(),
            end = padding.calculateEndPadding(direction) + Theme.spacing.md,
            bottom = padding.calculateBottomPadding() + FabSize.Medium.height + ScaffoldDefaults.FabMargin,
        ),
    ) {
        listSection(stops, key = { it.name }) { stop, position ->
            ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
        }
    }
}
```

<!--sample:ScaffoldBasics-->
```svelte
<script lang="ts">
	import { fabHeights, FloatingActionButton, groupPosition, ListItem, Scaffold, TopBar } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Favourites" />{/snippet}
	{#snippet floatingActionButton()}
		<FloatingActionButton icon={IconStar} aria-label="Add a favourite" onclick={add} />
	{/snippet}

	<!-- The page is laid out clear of the bars and the window's edges, not of the
		button, so the list adds the button's room under its last row: its height,
		over its margin. -->
	<div class="stops" style:padding-bottom="{fabHeights.medium + 16}px">
		{#each stops as stop, index (stop.name)}
			<ListItem
				label={stop.name}
				position={groupPosition(index, stops.length)}
				onclick={() => openStop(stop.name)}
			/>
		{/each}
	</div>
</Scaffold>

<style>
	.stops {
		display: grid;
		gap: var(--k-list-item-spacing);
		padding-inline: var(--k-spacing-md);
	}
</style>
```

<!--compose-->
Handing out `PaddingValues` instead of insetting the content is the decision
worth knowing about. A list inside a scaffold should scroll *under* the top bar
rather than starting below it, which it can only do if it receives the padding
and applies it to its own content rather than to itself.

`windowInsets` defaults to `safeDrawing`, so the status bar, the gesture
bar and a display cutout are already accounted for.
<!--/compose-->

<!--svelte-->
In Svelte it is the page itself that scrolls, under the bars, so a phone hides its
address bar and the browser puts the reader back where they were. The content is
already laid out clear of the bars, of the status bar and the gesture bar, and of a
display cutout.

For something that is to go under a bar, a map or a picture, take the room back with
`margin-top: calc(var(--k-scaffold-top) * -1)`. What stays at the top as the rest
scrolls has `top: var(--k-scaffold-top)`.
<!--/svelte-->

**The room kept clear is for the bars, not the floating action button**: the list adds
the button's room under its last row, as above.
[Patterns](../patterns.md#space-what-a-component-gives-and-what-you-add) has the
page margin and every other space round a screen.

---

## Accessibility

<!--compose-->
`windowInsets` defaults to `safeDrawing`, and the padding is **handed to
the content rather than applied to it**. That is what lets a list scroll under a
translucent bar while still ending above the home indicator — apply it to the
scrolling container and the last row is unreachable behind the gesture area,
which is a real defect and not a cosmetic one.
<!--/compose-->

<!--svelte-->
In Svelte what takes the focus is scrolled clear of the bars, so the keyboard never
lands on something behind one, and the last row ends above the home indicator.
<!--/svelte-->

The bars say what they are themselves; `TopBar` marks
its title as a heading. Nothing here traps or reorders focus, so traversal
follows the layout: bar, content, bottom bar.

At high contrast the frame paints the enhanced scheme's `background` and hands
its `content` colour down. It draws no line of its own; the bars and the
floating action button take the tier on their own pages.

Nothing in the frame animates, so reduced motion changes nothing about it.
