# `Scaffold`

The frame a screen sits in: a top bar, a bottom bar, a floating action button,
and content handed the padding rather than squeezed by it.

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
    // under its last row: a default-sized one is 56dp, over its margin.
    val direction = LocalLayoutDirection.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = padding.calculateStartPadding(direction) + Theme.spacing.md,
            top = padding.calculateTopPadding(),
            end = padding.calculateEndPadding(direction) + Theme.spacing.md,
            bottom = padding.calculateBottomPadding() + 56.dp + ScaffoldDefaults.FabMargin,
        ),
    ) {
        listSection(stops, key = { it.name }) { stop, position ->
            ListItem(onClick = { openStop(stop.name) }, position = position) { +stop.name }
        }
    }
}
```

Handing out `PaddingValues` instead of insetting the content is the decision
worth knowing about. A list inside a scaffold should scroll *under* the top bar
rather than starting below it, which it can only do if it receives the padding
and applies it to its own content rather than to itself.

`windowInsets` defaults to `safeDrawing`, so the status bar, the gesture
bar and a display cutout are already accounted for.

**The padding clears the bars, not the floating action button**: the list adds
the button's room under its last row, as above.
[Patterns](../patterns.md#space-what-a-component-gives-and-what-you-add) has the
page margin and every other space round a screen.

---

## Accessibility

`windowInsets` defaults to `safeDrawing`, and the padding is **handed to
the content rather than applied to it**. That is what lets a list scroll under a
translucent bar while still ending above the home indicator — apply it to the
scrolling container and the last row is unreachable behind the gesture area,
which is a real defect and not a cosmetic one.

The bars are ordinary composables and carry their own semantics; `TopBar` marks
its title as a heading. Nothing here traps or reorders focus, so traversal
follows the layout: bar, content, bottom bar.

At high contrast the frame paints the enhanced scheme's `background` and hands
its `content` colour down. It draws no line of its own; the bars and the
floating action button take the tier on their own pages.

Nothing in the frame animates, so reduced motion changes nothing about it.
