# `ModalBottomSheet`

A task that owns the screen until it is finished. It has a scrim behind it, and is
dismissed by a tap outside, by back, or by dragging it down.

<!--sample:ModalBottomSheetBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

Button(onClick = { open = true }) { +"Rename favourite" }

ModalBottomSheet(visible = open, onDismissRequest = { open = false }) { safeArea ->
    SheetHeader {
        +"Rename favourite"
        supporting { +"Perth Underground" }
    }
    Column(
        modifier = Modifier
            .padding(
                start = Theme.spacing.md,
                end = Theme.spacing.md,
                bottom = Theme.spacing.lg,
            )
            // The gesture bar, handed over rather than applied: a `Column`
            // takes it as padding, and a `LazyColumn` would take it as
            // `contentPadding` so its last row can scroll through the band.
            .padding(bottom = safeArea.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
    ) {
        Button(onClick = { save(); open = false }, modifier = Modifier.fillMaxWidth()) {
            +"Save"
        }
    }
}
```

<!--sample:ModalBottomSheetBasics-->
```svelte
<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<Button onclick={() => (open = true)}>Rename favourite</Button>

<ModalBottomSheet bind:visible={open} paneTitle="Rename favourite">
	<SheetHeader label="Rename favourite" supporting="Perth Underground" />
	<div class="form">
		<Button
			onclick={() => {
				save();
				open = false;
			}}>Save</Button
		>
	</div>
</ModalBottomSheet>

<style>
	/* The gesture bar, handed over rather than applied, so that a list can
	   scroll its last row through the band. */
	.form {
		display: grid;
		gap: var(--k-spacing-sm);
		padding: 0 var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-lg));
	}
</style>
```

On a phone, use this where a desktop would use a [`Dialog`](dialog.md). The controls
arrive under the thumb and not in the middle of the screen, and people already know the
gesture that dismisses it.

It takes `visible` and `onDismissRequest` and needs no sheet state, because a modal
sheet has one meaningful position and the state object exists to describe several. Use a
[`BottomSheet`](bottom-sheet.md) when the user still needs what is behind the sheet.

### An edge sheet by default

Where a [`BottomSheet`](bottom-sheet.md) floats, a modal sheet is **flush to the bottom
and both sides** by default, with its top corners rounded. A modal sheet recedes the
page behind it into a frame of its own, and a floating panel in front of that would be
two frames around one thing.

The `Floating` presentation lifts the sheet off the bottom and both sides, with every
corner rounded. On the default detents, hidden and expanded, the sheet has one size, as
tall as its content, and **where it rests decides** whether it floats. A rename field or
a confirmation floats the whole way up and back. A sheet whose content fills the window
is an edge sheet from its first frame to its last. See
[`BottomSheet`](bottom-sheet.md#expanded-a-floating-sheet-becomes-an-edge-sheet).

### Wider than a sheet beside the page

On a window wider than it, a modal sheet stops at 560dp, the theme's
`modalSheetMaxWidth`, and sits where `alignment` puts it. A
[`BottomSheet`](bottom-sheet.md) beside the page keeps `sheetMaxWidth`, 480dp. A modal
sheet is wider because it is all the reader is doing, and at 480dp it would be a narrow
strip in the middle of a tablet.

### `recedes = false` over a map or a video

The page behind a modal sheet shrinks back as the sheet comes up, and follows it as it
is dragged and as it leaves. With a map or a video behind, that costs frames. Turned
off, `recedes` keeps the page where it is, still dimmed:

<!--compose-->
A map, a video or another platform view draws through a surface of its own, which
Android and iOS move and resize on every frame of the shrink.
<!--/compose-->

```kotlin
ModalBottomSheet(
    visible = showStop,
    onDismissRequest = { showStop = false },
    recedes = false,
) {
    SheetHeader { +"Perth Underground" }
}
```

```svelte
<ModalBottomSheet bind:visible={showStop} recedes={false}>
	<SheetHeader label="Perth Underground" />
</ModalBottomSheet>
```

### `onDismissRequest` is the user's, and comes once

It fires when the user closes the sheet (a drag to the bottom, a tap outside, back or
Escape), and once per closing. Setting `visible` to false yourself is not a dismissal
and is not reported back to you. So a dismissal can safely do something, such as pop a
back stack or record an event, as well as flip the flag that closes the sheet.

### `dismissible = false` closes the drag too

Use it for a sheet that has to be answered: a required choice, or a form with unsaved
changes. It shuts every way out the user has: the tap outside, back or Escape, and the
drag downward, which **stretches and springs back** instead of following the finger off
the bottom of the window.

The sheet is held at its lowest detent, so the scrim stays where it is. If it could be
dragged all the way down, the screen behind it would brighten as the user dragged, and
then the sheet would come back.

The app can still close it by setting `visible` to false, and should offer some way to.

It is read as the user tries, not when the sheet opened. A `dismissible` that follows
whether the form has changes holds the sheet up from the first keystroke, the tap
outside and back included, and lets it go again once the form is saved.

This is not the same as turning `draggable` off, which stops the sheet moving at all and
takes its handle with it. An undismissable sheet can still be dragged between its
detents.

**With only one size, it has no handle.** An undismissable sheet with the default
detents, hidden and expanded, has nowhere a drag could take it, so the handle is left
out and the content starts below the sheet's top padding instead. Given more than one
size, a half and the full height, it keeps the handle, which moves it between them.

### `alignment` follows the window while the sheet is open

On a window wider than a sheet's 560dp cap, `alignment` puts the sheet at the start,
centre or end of the bottom edge. See [`BottomSheet`](bottom-sheet.md), which explains
the cap and the reason for it. On a phone it does nothing.

<!--compose-->
It is read live. A modal sheet renders into the overlay host, and whatever it reads
directly is fixed at the moment it opens. Read that way, `alignment` would ignore a
window being resized under an open sheet until the sheet was closed and opened again.
<!--/compose-->

**Laying it out**: a `SheetHeader` insets itself. Give the rest of the content the
sheet's 16dp inset at its sides yourself.
[Patterns](../patterns.md#a-form-and-the-buttons-under-it) has a sheet with a form in
it.

---

## Accessibility

Everything on [`BottomSheet`](bottom-sheet.md) applies. The difference is that this
sheet is modal.

`paneTitle` matters more here, because the sheet is all the user can reach. While the
sheet is up, [`OverlayHost`](overlay-host.md) takes the page below it away from
assistive technology, so there is nothing else for a screen reader to find. The scrim
carries a labelled dismiss action (`dismissLabel`, the theme's "Close" by default) for
someone who cannot tap outside, and back or Escape closes the sheet.

Turning `dismissible` off removes all of those. Where you do, the content must offer its
own way out.

<!--svelte-->
In Svelte the phone's back gesture closes a sheet where the browser tells the page about
it, as Chrome does on Android. To have that everywhere, make the sheet a step in the
history: `const rename = new OverlayHistory('rename')`, from `@kontour-labs/ui-kit`, and
`bind:visible={rename.visible}`.
<!--/svelte-->

At [high contrast](../accessibility.md#what-high-actually-changes) the sheet
takes the same edge a `BottomSheet` does, and the scrim behind it is darker.

Under [reduced motion](../tokens.md#motion) it opens and closes as a `BottomSheet` does:
it fades in at its detent and out where it rests, with the scrim following. The page
behind stays where it is instead of receding. A drag still moves the sheet with the
finger.
