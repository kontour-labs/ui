# `Scaffold`

The frame a screen sits in: a top bar, a bottom bar, a floating action button, and
content that scrolls under the bars.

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
`Scaffold` gives you `PaddingValues` and does not inset the content itself. A list
inside it should scroll under the top bar, and it can only do that if it applies the
padding to its own content, as its `contentPadding`.

`windowInsets` defaults to `safeDrawing`, so the status bar, the gesture bar and a
display cutout are already accounted for.
<!--/compose-->

<!--svelte-->
In Svelte it is the page itself that scrolls, under the bars. So a phone hides its
address bar, and the browser puts the reader back where they were. The content is
already laid out clear of the bars, of the status bar and the gesture bar, and of a
display cutout.

To put something under a bar, such as a map or a picture, take the room back with
`margin-top: calc(var(--k-scaffold-top) * -1)`. Give `top: var(--k-scaffold-top)` to
what stays at the top as the rest scrolls.
<!--/svelte-->

**The room kept clear is for the bars, not the floating action button.** The list adds
the button's room under its last row, as above.
[Patterns](../patterns.md#space-what-a-component-gives-and-what-you-add) has the page
margin and every other space round a screen.

---

## Accessibility

<!--compose-->
`windowInsets` defaults to `safeDrawing`, and the padding is **handed to the content**
for it to apply. So a list can scroll under a translucent bar and still end above the
home indicator. Give it to the list as its `contentPadding`. As a padding round the
list it would end the list at the bars, with nothing passing under them.
<!--/compose-->

<!--svelte-->
In Svelte what takes the focus is scrolled clear of the bars, so the keyboard never
lands on something behind one, and the last row ends above the home indicator.
<!--/svelte-->

The bars say what they are themselves, and `TopBar` marks its title as a heading.
Nothing here traps or reorders focus, so traversal follows the layout: bar, content,
bottom bar.

At high contrast the frame paints the enhanced scheme's `background` and hands its
`content` colour down. It draws no line of its own. The pages for the bars and the
floating action button say how they take the tier.

Nothing in the frame animates, so reduced motion changes nothing about it.
