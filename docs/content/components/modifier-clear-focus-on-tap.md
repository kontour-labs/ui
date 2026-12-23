# `Modifier.clearFocusOnTap`

<!--sample:ClearFocusOnTapBasics-->
```kotlin
val origin = rememberTextFieldState()

Box(Modifier.fillMaxSize().clearFocusOnTap()) {
    TextField(state = origin, label = "Origin")
}
```

<!--sample:ClearFocusOnTapBasics-->
```svelte
<script lang="ts">
	import { clearFocusOnTap, TextField } from '@kontour-labs/ui';

	let origin = $state('');
</script>

<main style="min-height: 100dvh" {@attach clearFocusOnTap()}>
	<TextField label="Origin" bind:value={origin} />
</main>
```

Puts the keyboard away when a press lands on nothing that wants it. On every platform,
tapping the page beside a field means "I am done typing".

**It is already on if your root is a `Scaffold` or an `OverlayHost`**, as in most
apps. Use it directly when your root is neither, or when the screen that takes presses
is not one those two cover. Put it at the root and not round a form: it works only
within the box of the element it sits on, and a press outside that box never reaches
it.

It watches the pointer and adds no click, so it doesn't interfere with anything else.

<!--compose-->
It observes two pointer passes. It reads the press on the **Initial** pass, before
children see it, so nothing can hide a press from it. It reads the release on the
ordinary **Main** pass, when every child has had its turn to consume it. A release
still unconsumed there is one that nothing on the page wanted. It consumes nothing
itself, so no other gesture changes.

So these work without special cases:

- A button still runs, because its `clickable` consumes the release.
- Another field takes focus normally, because it consumes the release too.
- **Scrolling does not drop the keyboard**, because a drag that claims the pointer
  cancels the wait.
- A press on an overlay's empty space counts, because the rule sits above both the
  content and the overlay stack.

It calls `clearFocus()` and not `clearFocus(force = true)`. A field that has captured
focus on purpose, such as a validation refusing to let go, keeps it.
<!--/compose-->

<!--svelte-->
In Svelte a tap on anything that wants it is left alone: a link, a button, a field, or
whatever has a `tabindex`. **Scrolling does not drop the keyboard** either, because a
finger that has moved is not a tap. Every browser already does this for a mouse, but
not every one does it for a finger.
<!--/svelte-->

---

## Accessibility

**It adds no click action**, as a click handler on the root would. A root that is a
button announces the whole page as one, and a screen reader user then has a tappable
element wrapping everything on the screen. This only observes the gesture, so what a
screen reader is told does not change.

Focus is only ever released, never moved somewhere else, so keyboard traversal order
is unaffected.

<!--compose-->
The next Tab starts from the top, and not from wherever a synthetic focus target
happened to be.
<!--/compose-->

It draws nothing and moves nothing, so neither high contrast nor reduced motion
changes what it does.
