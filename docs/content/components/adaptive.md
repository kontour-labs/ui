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
**`WindowAdaptiveInfo` bundles size with input modality** because the decisions
are rarely about one alone. A 900dp touchscreen held in the hands is not a 900dp
desktop window, and a resize handle is a very different proposition in each.

<!--compose-->
**`Scaffold` hands the content the whole area plus the padding to inset by**,
rather than squeezing it into the gap between the bars. That is what lets a list
scroll *under* a translucent bar.

The padding is the **larger** of the bar and the inset on each edge, never their
sum — a bar has already padded itself for the inset it sits under, and adding
both insets the content twice. A real scaffold is rendered and measured on
every build, because a double-inset looks like a slightly generous gap rather
than a bug.
<!--/compose-->

<!--svelte-->
**`Scaffold`'s content scrolls under its bars.** In Svelte the page scrolls, and the
content starts clear of the bars and the window's edges, so there is no padding to
apply. What is to sit under a bar takes the room back: see [`Scaffold`](scaffold.md).
<!--/svelte-->

**A pane scaffold decides layout, not state.** The caller keeps the selection,
which is what makes back work: on one pane it clears the selection, on two panes
there is nothing to go back from and it does not appear.

---

## Motion presets
The choice between them says what the *relationship* between two states is:

| | For | Says |
|---|---|---|
| `fadeThrough` | Unrelated content in the same place | "a different thing" |
| `sharedAxis` | A step forward or back in a sequence | "further along" |
| `containerTransform` | One thing becoming a bigger view of itself | "the same thing" |

Picking the wrong one is not cosmetic. A shared-axis slide between two unrelated
tabs implies an order that is not there; a fade between a list row and its detail
throws away the one cue connecting them.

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

Every preset collapses to a plain cross-fade under reduced motion, and so do
`revealOnScroll`, `parallax` and `shimmer` — movement is the thing the preference
exists to remove. The full list of what reduced motion changes is with the
[motion tokens](../tokens.md#motion).

---

## There is no portable backdrop blur — for a floating bar

<!--compose-->
Compose's `Modifier.blur` blurs a layer's *own* content, not what is behind it,
and there is no common equivalent of CSS's `backdrop-filter` or iOS's
`UIVisualEffectView`. The only way to frost a bar over live content is to
compose that content **twice**, once blurred behind the bar — fine for a static
image, not for the live map a floating bar actually sits over. So the library has
no frosted bar: bars and rails are painted.

**A modal is not the same problem, and does blur properly.** The wall above is
about a bar that is a sibling *above* live content: there is no single node that
holds "everything behind the bar". Behind a modal there is — `OverlayHost`
composes the whole app as one full-size sibling of the overlay stack, in the same
render tree. Blurring a node's own content is exactly what `Modifier.blur` does,
so every dimmed overlay softens the screen behind it with nothing composed twice
and nothing handed in by the caller. See [overlays](../overlays.md#the-backdrop).

The one platform that cannot is Android below API 31, where `RenderEffect` does
not exist and Compose drops it silently. That is a texture missing from one
design, not a second design: the shapes, the scrim, the motion and the layout are
the same everywhere, which is why the scrim still has to carry the separation on
its own.
<!--/compose-->

<!--svelte-->
In Svelte there is one, CSS's `backdrop-filter`, and a dialog softens the page behind
it with that, with nothing for you to do. See [overlays](../overlays.md#the-backdrop).
Bars and rails are painted and not frosted, as Compose's are.
<!--/svelte-->

The [atmosphere](atmosphere.md) is opt-in and deliberately not baked into `Surface`. It is
a treatment for a hero or an onboarding screen; a gradient behind every list is
one nobody notices and everybody pays for.
