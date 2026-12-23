# `OverlayHost`

*Also on this page: `ScrimStyle`, `BackdropStyle`.*

Where everything that draws over the screen actually renders. Installed once, at
the root, inside the theme.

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

Every dialog, menu, popover, tooltip, toast and sheet finds the **nearest** host
and renders into it — which is why a screen with no
host throws rather than quietly drawing nothing, and why a panel that installs
its own host contains its overlays inside that panel's bounds.

That "nearest wins" rule is the one that surprises people. A demo card with its
own host keeps its dialog inside the card; the same dialog without one covers the
whole page, scrim and all. Both are correct and only one is usually wanted.

<!--compose-->
The host is found through `LocalOverlayHost`.
<!--/compose-->

<!--svelte-->
In Svelte `useOverlayHost()` answers the same host, for an overlay of your own:
`host.show({ key, layer, content })` puts a snippet on the stack and
`host.hide(key)` takes it away.
<!--/svelte-->

`ScrimStyle` says what the layer behind an entry does: `None` dims nothing and
lets pointers through, `Transparent` blocks without dimming — which is what a
menu wants, so a tap outside closes it without the screen going grey — and
`Dimmed` does both.

`BackdropStyle` says what happens to the content *behind* an entry, past dimming
it: `None` leaves it alone, `Blur` softens it, `Scale` insets it by 12dp the way
one card slides under another, and `BlurAndScale` does both. It belongs to the
entry on the stack rather than being a
parameter of a component, because **components derive it** — `Dialog` and
`Popover` take the default, which follows the scrim: blur for anything that dims,
nothing for anything that does not. A dropdown sits over content the reader is
still using and has no business softening it.

<!--svelte-->
In Svelte the choices are written `'none'`, `'transparent'` and `'dimmed'`, and
`'none'`, `'blur'`, `'scale'` and `'blurAndScale'`.
<!--/svelte-->

**A backdrop needs a dimmed scrim.** The host only takes one from an entry that
dims, because the scrim and the recede are one movement and half of it is worse
than neither. Set `backdrop` on an undimmed entry and nothing happens.

**Every dimmed entry's backdrop applies, not only the topmost's.** A dialog over
a sheet blurs the page while the sheet keeps it pushed back, and each effect is
as far in as the furthest-in entry asking for it. See
[several overlays at once](../overlays.md#several-overlays-at-once).

The blur is not free — see [the overlay guide](../overlays.md) for what it costs
per frame, and why sheets recede rather than blur.

The stack, the queue, back handling and focus order are in
[the overlay guide](../overlays.md).

---

## Accessibility

The host is what makes an overlay reachable rather than merely visible.

<!--compose-->
Each entry is an `isTraversalGroup` with `traversalIndex = index + 1`, and the
screen underneath is `traversalIndex = 0`. Traversal order therefore follows the
stack: a screen reader reaches the newest overlay first and the page after it,
however the composables happen to be nested. Without that, an overlay drawn last
in a `Box` is read *after* the content it covers.
<!--/compose-->

<!--svelte-->
In Svelte the stack is written after the page, so a reader meets the page first and
the overlays in the order they stack. What moves a reader into an overlay is the
focus, which a menu, a popover, a dialog and a modal sheet each take as they open.
<!--/svelte-->

**A dimmed overlay removes the page rather than ordering it last.** While any
entry with a dimmed scrim is on the stack — a dialog, a modal sheet — the
content underneath is gone for assistive technology, so there is no page to
traverse to. That is the same statement the dimming makes to a sighted
user and the focus trap makes to a keyboard one.

<!--compose-->
It is cleared from the semantics tree; before it was, a button under an open sheet
kept its click action and could be announced and activated by assistive technology
alone.
<!--/compose-->

<!--svelte-->
In Svelte the page is `inert`, and doesn't scroll, for as long as the overlay is
up.
<!--/svelte-->

Menus and popovers are deliberately outside that. A transparent scrim blocks
pointer input without dimming, and the page behind stays readable.

<!--compose-->
The page behind a dropdown keeps scrolling.
<!--/compose-->

<!--svelte-->
In Svelte the page can still scroll, and a menu or a popover closes when it does.
<!--/svelte-->

The scrim is not decoration. Where an overlay is dismissible it carries an action
with a real label — "Dismiss", or whatever the overlay passes — so "tap outside to close" exists for someone who cannot tap
outside. Where it is not, the scrim still consumes input, so taps cannot reach
content the user can no longer see.

**Once an overlay is dismissed, the page is the reader's again at once**, while
the overlay is still animating away. Its scrim fades without taking taps, focus
and screen readers go back to the page, and back goes past it. That includes a
sheet sliding down, a FAB menu folding and a search panel going back into its
pill. An entry that animates its own exit (`managesOwnExit`) is removed the
moment it is hidden, with no fade of the host's on top.

At high contrast a dimmed scrim is darker, because what it separates from is
higher contrast too. The host draws no edge of its own; each panel in it takes
the tier on its own page.

Under [reduced motion](../tokens.md#motion) the host brings an entry in on a
short tween rather than a spring, and a dialog, menu, popover or tooltip fades in
where it will sit rather than scaling into place. `Scale` and `BlurAndScale` stop
insetting the page, while the dimming and the blur stay.

<!--compose-->
A back gesture still drives an entry's exit with the finger.
<!--/compose-->
