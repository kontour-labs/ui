# `OverlayHost`

*Also on this page: `ScrimStyle`, `BackdropStyle`.*

Everything that draws over the screen renders here. Install one, at the root, inside the
theme.

<!--sample:OverlayHostBasics-->
```kotlin
// One host at the root of the window. Every dialog, menu, popover and
// tooltip below it draws into this, above everything and clipped by nothing.
OverlayHost(Modifier.fillMaxSize()) {
    Screen()
}
```

<!--sample:OverlayHostBasics-->
```svelte
<script lang="ts">
	import { KontourTheme, OverlayHost } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<!-- One host at the root of the window, in `+layout.svelte`. Every dialog, menu,
     popover and tooltip below it draws into this, above everything and clipped
     by nothing. -->
<KontourTheme>
	<OverlayHost>
		{@render children()}
	</OverlayHost>
</KontourTheme>
```

Every dialog, menu, popover, tooltip, toast and modal sheet finds the **nearest** host and
renders into it. A screen with no host throws, so a missing one is never silent. A panel
that installs its own host contains its overlays inside that panel's bounds.

Check which host is nearest when an overlay covers more or less than you expect. A demo
card with its own host keeps its dialog inside the card. The same dialog without one
covers the whole page, scrim and all.

<!--compose-->
The host is found through `LocalOverlayHost`.
<!--/compose-->

<!--svelte-->
In Svelte `useOverlayHost()` answers the same host, for an overlay of your own:
`host.show({ key, layer, content })` puts a snippet on the stack and `host.hide(key)`
takes it away.
<!--/svelte-->

`ScrimStyle` says what the layer behind an entry does:

- `None` dims nothing and lets pointers through.
- `Transparent` blocks without dimming. A menu uses it, so a tap outside closes the menu
  without the screen going grey.
- `Dimmed` does both.

`BackdropStyle` says what happens to the content behind an entry, besides dimming it:

- `None` leaves it alone.
- `Blur` softens it.
- `Scale` insets it by 12dp, the way one card slides under another.
- `BlurAndScale` does both.

It belongs to the entry on the stack and is not a parameter of a component, because
components derive it. `Dialog` and `Popover` take the default, which follows the scrim:
blur for anything that dims, nothing for anything that does not. A dropdown does not
blur, because it sits over content the reader is still using.

<!--svelte-->
In Svelte the choices are written `'none'`, `'transparent'` and `'dimmed'`, and
`'none'`, `'blur'`, `'scale'` and `'blurAndScale'`.
<!--/svelte-->

**A backdrop needs a dimmed scrim.** The scrim and the backdrop are one movement, so the
host only takes a backdrop from an entry that dims. Set `backdrop` on an undimmed entry
and nothing happens.

**Every dimmed entry's backdrop applies, not only the topmost's.** A dialog over a sheet
blurs the page while the sheet keeps it pushed back. Each effect is as far in as the
furthest-in entry asking for it. See [several overlays at
once](../overlays.md#several-overlays-at-once).

The blur has a cost on every frame. [The overlay guide](../overlays.md) says what it is,
and why sheets recede and do not blur.

The stack, the queue, back handling and focus order are in
[the overlay guide](../overlays.md).

---

## Accessibility

The host puts each overlay where assistive technology can reach it.

<!--compose-->
Each entry is an `isTraversalGroup` with `traversalIndex = index + 1`, and the screen
underneath is `traversalIndex = 0`. Traversal order therefore follows the stack: a
screen reader reaches the newest overlay first and the page after it, however the
composables happen to be nested. Without that, an overlay drawn last in a `Box` is read
after the content it covers.
<!--/compose-->

<!--svelte-->
In Svelte the stack is written after the page, so a reader meets the page first and then
the overlays in the order they stack. The focus moves a reader into an overlay: a menu,
a popover, a dialog and a modal sheet each take it as they open.
<!--/svelte-->

**A dimmed overlay removes the page, and does not only order it last.** While any entry
with a dimmed scrim is on the stack, such as a dialog or a modal sheet, the content
underneath is gone for assistive technology. The dimming tells a sighted user the same,
and the focus trap a keyboard user.

<!--compose-->
It is cleared from the semantics tree, so a button under an open sheet cannot be
announced or activated by assistive technology.
<!--/compose-->

<!--svelte-->
In Svelte the page is `inert`, and doesn't scroll, for as long as the overlay is up.
<!--/svelte-->

Menus and popovers don't do this. A transparent scrim blocks pointer input without
dimming, and the page behind stays readable.

<!--compose-->
Turning a wheel or scrolling a trackpad over the page closes a menu, and a popover
unless its `dismissOnScroll` is off. The rest of the scroll then moves the page. A
finger dragged over the page does not scroll it.
<!--/compose-->

<!--svelte-->
In Svelte a wheel or a trackpad still scrolls the page, and closes a menu as it does,
and a popover unless its `dismissOnScroll` is off. A finger dragged over the page does
not scroll it.
<!--/svelte-->

Where an overlay is dismissible, its scrim carries an action with a real label:
"Dismiss", or whatever the overlay passes. Someone who cannot tap outside can close the
overlay with it. Where an overlay is not dismissible, the scrim still consumes input, so
taps cannot reach content the user can no longer see.

**Once an overlay is dismissed, the page can be used again at once**, while the overlay
is still animating away. Its scrim fades without taking taps, focus and screen readers
go back to the page, and back goes past it. That includes a sheet sliding down, a FAB
menu folding and a search panel going back into its pill. An entry that animates its own
exit (`managesOwnExit`) is removed the moment it is hidden, with no fade of the host's
on top.

At high contrast a dimmed scrim is darker, because what it separates from is higher
contrast too. The host draws no edge of its own. Each panel's page says what the panel
does at this tier.

Under [reduced motion](../tokens.md#motion) the host brings an entry in on a short tween
and not a spring. A dialog, menu, popover or tooltip fades in where it will sit instead
of scaling into place. `Scale` and `BlurAndScale` stop insetting the page, while the
dimming and the blur stay.

<!--compose-->
A back gesture still drives an entry's exit with the finger.
<!--/compose-->
