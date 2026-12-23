# `Scrim`

Dims what is behind a modal and blocks input to it.

<!--sample:ScrimBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

Box(Modifier.fillMaxSize()) {
    Screen()
    // `fraction` is a lambda rather than a `Float`: a sheet reads its own
    // drag offset through it every frame, so the dimming tracks the gesture
    // without the scrim recomposing.
    Scrim(fraction = { if (open) 1f else 0f }, onDismissRequest = { open = false })
}
```

<!--sample:ScrimBasics-->
```svelte
<script lang="ts">
	import { Scrim } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<div style="position: relative; min-height: 100dvh">
	<Screen />
	<!-- It is in the way as soon as it is there, however little it dims. -->
	{#if open}
		<Scrim fraction={1} onDismissRequest={() => (open = false)} dismissLabel="Close" />
	{/if}
</div>
```

Rarely used directly — [`Dialog`](dialog.md),
[`ModalBottomSheet`](modal-bottom-sheet.md) and the rest draw their own through
the overlay host, and `ScrimStyle` is how a caller asks for a different one.
`ScrimStyle.Transparent` still blocks input while dimming nothing, which is what
a [`DropdownMenu`](dropdown-menu.md) wants: a tap outside should close it without
the screen going grey first.

<!--svelte-->
In Svelte it fills the nearest positioned element it is in, so that needs a
`position`. `fraction` is a number, and the dimming has no movement of its own: move
it with whatever is in front.
<!--/svelte-->

---

## Accessibility

Give a `dismissLabel` whenever there is an `onDismissRequest`: a scrim that can be
pressed is a button to a screen reader, and "button" by itself is not a useful
thing to hear when a dialog opens.

<!--svelte-->
In Svelte it is a real `<button>`, left out of the Tab order. The keyboard's way out
is Escape, which the overlay host listens for. With a `Scrim` of your own, listen
for it yourself.
<!--/svelte-->

With `null` for `onDismissRequest` the scrim still takes presses, so taps
cannot reach content the user can no longer see, and it exposes no action —
correct for a confirmation that must be answered.

<!--compose-->
`fraction` is a lambda read in the draw phase. That is a performance decision
rather than an accessibility one, but it has an accessibility consequence worth
knowing: the scrim does not recompose as it dims, so nothing is re-announced
while a sheet is dragged.
<!--/compose-->

At high contrast the enhanced scheme's `scrim` is darker than the standard
tier's, in light and in dark, because what it separates is higher contrast too.
Nothing else about it changes.

Nothing about a scrim moves. It is as dark as the thing in front of it has
arrived, so under reduced motion it fades in step with that thing's own fade. When
another overlay opens above it, it hands the dimming over in step with that one.
