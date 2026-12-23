# `ContextMenuArea`

Wraps content so a secondary click or a long press opens a menu at the pointer.

<!--sample:ContextMenuAreaBasics-->
```kotlin
ContextMenuArea(
    menu = {
        MenuItem(onClick = { report() }) { +"Report a problem" }
        MenuItem(onClick = { suggest() }) { +"Suggest a correction" }
    },
) {
    Text("Perth Underground")
}
```

<!--sample:ContextMenuAreaBasics-->
```svelte
<script lang="ts">
	import { ContextMenuArea, MenuItem, Text } from '@kontour-labs/ui';
</script>

<ContextMenuArea>
	{#snippet menu()}
		<MenuItem label="Report a problem" onclick={report} />
		<MenuItem label="Suggest a correction" onclick={suggest} />
	{/snippet}
	<Text>Perth Underground</Text>
</ContextMenuArea>
```

**A context menu must never be the only route to an action.** It is a shortcut for
people who already know the action exists. Give everything in it a visible path too: a
toolbar button, an item in a [`DropdownMenu`](dropdown-menu.md) or a swipe action.

<!--compose-->
It draws nothing of its own until something asks for it. For that reason it is one of
the two components deliberately absent from `componentRegistry`: a card of it would be a
card of whatever is inside it.
<!--/compose-->

---

## Accessibility

The gesture is a right-click on a pointer and a long press on touch, and nothing on
screen shows that it is there. Someone who can do neither cannot reach the menu, so
everything in it must also exist elsewhere.

From the keyboard, Shift+F10 or the menu key opens it while the focus is anywhere in the
content, and it hangs below the area as a dropdown does. The area takes no focus of its
own, so content with nothing focusable in it has no keyboard route to its menu.

<!--compose-->
A screen reader finds it as a *More options* action (`Theme.strings.moreOptions`), in
TalkBack's actions menu and VoiceOver's actions rotor. In an area round a `ListItem`, or
a `Card` with an `onClick`, that item or card carries the action itself, since it is the
node a screen reader lands on. Nothing inside the row offers it again. Round other
content, the area carries it.
<!--/compose-->

<!--svelte-->
In Svelte nothing tells a screen reader that the menu is there: the web has no list of
actions for a page to add it to. For some readers the visible path is the only one.
<!--/svelte-->

The menu itself is a [`DropdownMenu`](dropdown-menu.md) and behaves as one once
open: focus, arrow keys, typeahead, Escape.

At high contrast the menu changes as a `DropdownMenu` does: its border and dividers go
to the near-ink `outline` and thicken with the tier. The area itself draws nothing, so
the content it wraps is unchanged.

Under reduced motion the menu fades in where it opens instead of growing out of the
point that was pressed. The gesture is the same.
