# `PageIndicator`

**The current page is drawn wider** rather than only tinted. Colour alone fails
WCAG 1.4.1, and eight pixels of tinted circle is the hardest place in the system
to see a tint difference.

<!--sample:PageIndicatorBasics-->
```kotlin
val carousel = rememberCarouselState { 5 }
val scope = rememberCoroutineScope()

// Given `onPageClick` the dots become the control as well as the readout.
// The strip takes the tap and sends it to the nearest dot, so the indicator
// stays the width of its own ink rather than 48dp per page.
PageIndicator(
    state = carousel,
    onPageClick = { page -> scope.launch { carousel.animateScrollToPage(page) } },
)
```

<!--sample:PageIndicatorBasics-->
```svelte
<script lang="ts">
	import { PageIndicator } from '@kontour-labs/ui';

	let page = $state(0);
</script>

<!-- Given `onPageClick` the dots become the control as well as the readout.
	The strip takes the press and sends it to the nearest dot. -->
<PageIndicator
	state={{ pageCount: 5, currentPage: page }}
	onPageClick={(it) => (page = it)}
	aria-label="Photos"
/>
```

Without `onPageClick` the dots are decorative *and* hidden from the
accessibility tree — the carousel already says "3 of 5", and a screen reader
walking five unlabelled dots after it is noise. Pass a handler and each dot
becomes a radio button naming the page it goes to.

<!--svelte-->
In Svelte the `state` is anything with a `pageCount` and a `currentPage`, so an
object of your own will do. With a `pagePosition` as well, a fraction between two
pages, the pill follows a page that is being dragged.
<!--/svelte-->

The default style rests like a widened dot and travels like a worm; the three
styles and what separates them are under
[carousel § indicator styles](carousel.md#indicator-styles).

### Dragged along, page by page

With `onPageClick`, a press that moves along the dots **scrubs**: the page under
the finger is chosen as it passes, each one once, and a pill grows out of the
dots for as long as the drag lasts, so the strip shows itself as the thing being
dragged. It starts as a line through their centres and swells round them, and
on release it shrinks back into them. It comes up to its colour over the first
half of that, so the line it starts as is faint rather than a hard thin bar, and
fades the same way going back. Past the last dot is the last page, and before the first,
the first. A tap is still a tap on the nearest dot.

Only along the strip. A press that moves across it first is a scroll of whatever
the dots sit in, and is left for that. Each page passed under the finger is a
`Snap`, as a segmented control's segments are; the carousel moving because of it
says nothing, as any page reached in code does.

The pill is in the theme's `pill` shape: a squircle, round at its ends round the
round dots inside them, however a theme caps its capsules. It is `outline`, the
track a slider's thumb runs on, in either scheme: the well a segmented
control's track is, which it was, is too near the page to see — in the dark,
and in the light over a hero's fade. At high contrast it is the well with an
edge, since `outline` there is darker than the dots.

In a [hero bar](top-bar.md#hero-a-large-bar-over-a-picture) the dots are given
room for the pill all round, so it is drawn whole wherever the bar is drawn.
Under reduced motion it fades in at its size rather than growing.

### Vertical

A vertical `orientation` stacks the dots top to bottom, for a pager
that turns vertically or the edge of a full-screen story. Everything that runs
along the row runs down the column instead: the current dot grows taller rather
than wider, the pill travels down, a tap goes to the nearest dot by height, a
drag scrubs up and down, and
`previousIcon` and `nextIcon` go above and below — pass glyphs that point up and
down. The first page is at the top in either layout direction.

**The gap between dots is 8dp**, up from six. Six was set while every dot reserved
48dp of row and the gap that was drawn was not the gap anyone saw; once the strip
stopped doing that, six read as cramped — which it had been all along.

---

## Accessibility

<!--compose-->
With `onPageClick` the dots become a `selectableGroup` of `Role.RadioButton`
nodes, each described by `label(page, count)` — `Theme.strings.pageOfCount` by
default, so "Page 2 of 5" rather than a dot with no name.
<!--/compose-->

<!--svelte-->
In Svelte the dots become a `radiogroup`, each a radio button named by
`pageDescription(page, count)`: "Page 2 of 5" where you leave it out, rather than a
dot with no name. Give the group an `aria-label`.
<!--/svelte-->

**And one Tab stop.** The strip takes focus once, with a ring round it, and the
arrows along it ask for the page before or after, the way the text runs: Left
goes on in a right-to-left language. Up and Down do it in a vertical strip, and
Home and End ask for the first and the last. A disabled strip takes no focus,
says it is disabled, and is drawn in the disabled grey, as a slider is: the
current page's pill grey and the rest on the sunken ground, so it does not look
as if it could be pressed.

**The strip is one touch target, not one per dot.** That is the second version of
this. Each dot used to carry its own touch target, and on Android that
reserves 48dp of row apiece — so five dots showing 52dp of ink were laid out
across 264dp and sat five times further from each other than they looked. It was
reported from a phone as the indicator feeling too spread out, and this page had
the symptom written down as if it were a feature.

So the duty moved up one level. The row reserves the minimum target once, as a
full-height band the width of the dots, and a tap goes to whichever dot centre is
nearest the finger. Nothing inside the band is dead — the gaps between the old
48dp boxes selected nothing at all, which no one could see and everyone could feel.

**What that trades.** A slice of the band is one dot's pitch wide — 16dp between
two plain dots, rising to 22dp for the widened one — where WCAG 2.5.8 asks for
24dp; the old layout cleared that and this does not. Two things make it the better arrangement anyway,
and both are worth stating rather than implying:

- the exact route is unaffected. Each dot is still a control of its own to TalkBack
  and VoiceOver, which activate the focused one and not a rectangle — and it costs no
  layout at all.
- the slice is taller and contiguous where the target was square and isolated. An
  8dp dot inside a 48dp box was never what anyone aimed at; a 16 × 48dp column
  under the dot you can see is closer to what the gesture actually is.

Where a 24dp target for each page is the requirement rather than the goal, pass
`previousIcon` and `nextIcon`: those are `IconButton`s and carry full targets, and
they are the arrangement to reach for on a page a mouse or a switch device is
driving.

Without `onPageClick` it is a read-out and carries nothing, including the band:
the [`Carousel`](carousel.md) it belongs to is what announces the page.

The travelling styles change nothing about what is announced. Under reduced motion
the *dot widening* is a short tween with no overshoot rather than a spring. The
pill follows the page position, so it follows a finger for as long as there is one
on the screen, and a page changed in code
arrives at once, with the pill already on it.

At high contrast a `Worm` rests as `Pill` does, with the current dot widened,
because a row of identical dots says where you are by colour alone. The dots
that are not current are `inactive` by default, the tier's colour for the off
half of a pair, and the step buttons, which are ghosts, gain an outline.
