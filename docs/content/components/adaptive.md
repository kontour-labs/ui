# Adaptive layout and motion

| | |
|---|---|
| [`WindowSizeClass` / `WindowSizeClassProvider`](window-size-class.md) | Compact / medium / expanded / large, from a measured window |
| [`WindowAdaptiveInfo`](window-size-class.md) | Size class *and* input modality, together |
| [`Scaffold`](scaffold.md) | Top bar, bottom bar, FAB, and the room the content keeps clear of them |
| [`ListDetailPaneScaffold`](pane-scaffold.md) | Two panes when there is room, one at a time when there is not |
| [`SupportingPaneScaffold`](pane-scaffold.md) | Content with a helper pane, or a sheet when narrow |
| [Navigation 3 scenes](../navigation3.md) | Both pane scaffolds, driven by a Navigation 3 back stack |
| [`AspectRatioBox`](aspect-ratio-box.md) | Reserves a media slot before its content loads |
| [`Modifier.pointerCursor`](modifier-pointer-cursor.md) | The mouse cursor over a component, named for what it is |
| [`Modifier.transformGesture`](modifier-transform-gesture.md) | A pinch, a twist and a two-finger pan, from a touchscreen or a trackpad |
| [`fadeThrough` / `sharedAxis` / `containerTransform`](#motion-presets) | Transition presets |
| [`PageTransition`](page-transition.md) | Whole-page changes, carrying shared elements across |
| [`Modifier.revealOnScroll`](scroll-effects.md) | Fades content in the first time it appears |
| [`Modifier.parallax`](scroll-effects.md#modifierparallax) | Scroll-linked drift |
| [`Modifier.edgeVignette`](scroll-effects.md#modifieredgevignette) | Soft falloff at the edges of a scrolling page |
| [`Modifier.atmosphere`](atmosphere.md) | The radial glow both websites use behind a hero |
| [`Modifier.shimmer`](skeleton.md#modifiershimmer) | A skeleton's travelling highlight, for any shape |

---

## Layout
**`WindowAdaptiveInfo` bundles size with input modality** because layout decisions
often need both. A 900dp touchscreen held in the hands is not used like a 900dp
desktop window, and a resize handle has to suit the one it is in.

<!--compose-->
**`Scaffold` hands the content the whole area, plus the padding to inset by.** So a
list can scroll under a translucent bar.

On each edge the padding is the **larger** of the bar and the inset, never their sum.
A bar has already padded itself for the inset it sits under, so adding both would
inset the content twice.
<!--/compose-->

<!--svelte-->
**`Scaffold`'s content scrolls under its bars.** In Svelte the page scrolls, and the
content starts clear of the bars and the window's edges, so there is no padding to
apply. To put something under a bar, take the room back: see
[`Scaffold`](scaffold.md).
<!--/svelte-->

**A pane scaffold decides layout and leaves the state to you.** Because you keep the
selection, back works: on one pane it clears the selection, and on two panes there is
nothing to go back from, so it does not appear.

---

## Motion presets
Choose by how the two states are related:

| | For | Says |
|---|---|---|
| `fadeThrough` | Unrelated content in the same place | "a different thing" |
| `sharedAxis` | A step forward or back in a sequence | "further along" |
| `containerTransform` | One thing becoming a bigger view of itself | "the same thing" |

The wrong one misleads. A shared-axis slide between two unrelated tabs implies an
order that is not there. A fade between a list row and its detail loses the one cue
that connects them.

<!--compose-->
They are `Motion.fadeThrough`, `Motion.sharedAxis` and `Motion.containerTransform`.
<!--/compose-->

<!--svelte-->
In Svelte `useTransitions()` has them, each an `enter` and an `exit` for an element in
a `{#key}` block:

```svelte
{#key step}
	<div in:move.enter out:move.exit>…</div>
{/key}
```
<!--/svelte-->

Every preset collapses to a plain cross-fade under reduced motion, because movement is
what the preference is there to remove. For the same reason `revealOnScroll` and
`parallax` do nothing, and `shimmer` holds one flat tone. The full list of what reduced motion changes is with the
[motion tokens](../tokens.md#motion).

---

## There is no portable backdrop blur — for a floating bar

<!--compose-->
The library has no frosted bar: bars and rails are painted. Compose's `Modifier.blur`
blurs a layer's own content, not what is behind it, and there is no common equivalent
of CSS's `backdrop-filter` or iOS's `UIVisualEffectView`. The only way to frost a bar
over live content is to compose that content **twice**, once blurred behind the bar.
That is fine for a static image, but not for the live map a floating bar sits over.

**The screen behind a modal does blur.** A bar is a sibling above live content, and no
single node holds everything behind it. Behind a modal there is one: `OverlayHost`
composes the whole app as one full-size sibling of the overlay stack, in the same
render tree. `Modifier.blur` can blur that node, so every dimmed overlay softens the
screen behind it with nothing composed twice and nothing for you to pass in. See
[overlays](../overlays.md#the-backdrop).

The one platform that cannot is Android below API 31, where `RenderEffect` does not
exist and Compose drops the blur silently. The shapes, the scrim, the motion and the
layout are the same everywhere, so the scrim has to separate the modal from the
screen on its own.
<!--/compose-->

<!--svelte-->
In Svelte there is one, CSS's `backdrop-filter`. A dialog uses it to soften the page
behind it, with nothing for you to do. See [overlays](../overlays.md#the-backdrop).
Bars and rails are painted and not frosted, as Compose's are.
<!--/svelte-->

The [atmosphere](atmosphere.md) is opt-in and is not part of `Surface`. It is for a
hero or an onboarding screen. A gradient behind every list costs drawing time on every
screen, and nobody notices it.
