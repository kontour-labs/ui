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

**A context menu must never be the only route to an action.** Anything in one
needs a visible path too — a toolbar button, an item in a
[`DropdownMenu`](dropdown-menu.md), a swipe action. A context menu is a shortcut
for people who already know the action exists.

<!--compose-->
It draws nothing of its own until something asks for it, which is why it is one
of the two components deliberately absent from `componentRegistry`: a card of it
would be a card of whatever is inside it.
<!--/compose-->

---

## Accessibility

The gesture is right-click on a pointer and long-press on touch — and a gesture
is not an affordance. Anything reachable *only* through this menu is unreachable
for someone who can do neither, so a context menu must duplicate actions that
exist elsewhere rather than be the only place they live.

From the keyboard, Shift+F10 or the menu key opens it while the focus is
anywhere in the content, and it hangs below the area as a dropdown does. The
area takes no focus of its own, so content with nothing focusable in it has no
keyboard route to its menu.

<!--compose-->
A screen reader finds it as a *More options* action (`Theme.strings.moreOptions`):
in TalkBack's actions menu, and VoiceOver's actions rotor. A `ListItem`, or a
`Card` with an `onClick`, in the area carries the action itself, since that is
the node a screen reader lands on, and nothing inside the row offers it again;
round other content, the area carries it.
<!--/compose-->

<!--svelte-->
In Svelte nothing tells a screen reader that the menu is there: the web has no
list of actions for a page to add it to. That makes the visible path the only one
for some readers, and not only a courtesy.
<!--/svelte-->

The menu itself is a [`DropdownMenu`](dropdown-menu.md) and behaves as one once
open: focus, arrow keys, typeahead, Escape.

At high contrast the menu answers as a `DropdownMenu` does: its border and
dividers go to the near-ink `outline` and thicken with the tier. The area itself draws nothing, so the content it wraps is
unchanged.

Under reduced motion the menu fades in where it opens instead of growing out of
the point that was pressed. Nothing about the gesture changes.
