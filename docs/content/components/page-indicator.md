# `PageIndicator`

**The current page is drawn wider**, not only tinted. Colour alone fails WCAG 1.4.1,
and a tint is hard to see on a circle eight pixels across.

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

Without `onPageClick` the dots are decorative and hidden from the accessibility
tree. The carousel already says "3 of 5", and a screen reader walking five
unlabelled dots after it is noise. Pass a handler and each dot becomes a radio
button naming the page it goes to.

<!--svelte-->
In Svelte the `state` is anything with a `pageCount` and a `currentPage`, so an
object of your own will do. With a `pagePosition` as well, a fraction between two
pages, the pill follows a page that is being dragged.
<!--/svelte-->

The default style, `Pill`, rests like a widened dot and travels like a worm. The
three styles are described under [carousel § indicator
styles](carousel.md#indicator-styles).

### Dragged along, page by page

With `onPageClick`, a press that moves along the dots **scrubs**: the page under the
finger is chosen as it passes, each one once. Past the last dot is the last page,
and before the first, the first. A tap is still a tap on the nearest dot.

A pill grows out of the dots for as long as the drag lasts, to show the strip as the
thing being dragged. It starts as a line through their centres and swells round
them, and on release it shrinks back into them. It comes up to its colour over the
first half of that, so the line is faint at first, and fades the same way going
back.

Only a press that moves along the strip scrubs. One that moves across it first is
left to scroll whatever the dots sit in. Each page passed under the finger is a
`Snap` haptic, as a segmented control's segments are. The carousel moving because of
it makes none, as with any page reached in code.

The pill is in the theme's `pill` shape: a squircle, round at its ends round the
round dots inside them, however a theme caps its capsules. It is `outline`, the
colour of the track a slider's thumb runs on, in either scheme. The well of a
segmented control's track is too near the page to see, in the dark and in the light
over a hero's fade. At high contrast the pill is that well with an edge, since
`outline` there is darker than the dots.

In a [hero bar](top-bar.md#hero-a-large-bar-over-a-picture) the dots are given room
for the pill all round, so it is drawn whole wherever the bar is drawn. Under
reduced motion it fades in at its size and does not grow.

### Vertical

A vertical `orientation` stacks the dots top to bottom, for a pager that turns
vertically or the edge of a full-screen story. Everything that runs along the row
runs down the column instead. The current dot grows taller, the pill travels down, a
tap goes to the nearest dot by height, and a drag scrubs up and down. `previousIcon`
and `nextIcon` go above and below, so pass glyphs that point up and down. The first
page is at the top in either layout direction.

**The gap between dots is 8dp.**

---

## Accessibility

<!--compose-->
With `onPageClick` the dots become a `selectableGroup` of `Role.RadioButton` nodes.
Each is described by `label(page, count)`, which is `Theme.strings.pageOfCount` by
default: "Page 2 of 5".
<!--/compose-->

<!--svelte-->
In Svelte the dots become a `radiogroup`, each a radio button named by
`pageDescription(page, count)`: "Page 2 of 5" where you leave it out. Give the group
an `aria-label`.
<!--/svelte-->

**The strip is one Tab stop.** It takes focus once, with a ring round it. The arrows
along it ask for the page before or after, the way the text runs: Left goes on in a
right-to-left language. Up and Down do it in a vertical strip, and Home and End ask
for the first and the last. A disabled strip takes no focus, says it is disabled,
and is drawn in the disabled grey, as a slider is: the current page's pill is grey
and the rest are on the sunken ground.

**The strip is one touch target, not one per dot.** The row reserves the minimum
target once, as a full-height band the width of the dots, and a tap goes to
whichever dot centre is nearest the finger. Nothing inside the band is dead. A
target per dot would reserve 48dp of row each and spread the dots far apart.

**What that trades.** A slice of the band is one dot's pitch wide, 16dp between two
plain dots, rising to 22dp for the widened one. WCAG 2.5.8 asks for 24dp, so a slice
does not meet it. Two things make up for that:

- Each dot is still a control of its own to TalkBack and VoiceOver, which activate
  the focused one and not a rectangle. This costs no layout.
- The slice is tall, and there is no gap between one and the next. An 8dp dot has a
  16 × 48dp column of its own to press.

Where each page must have a 24dp target, pass `previousIcon` and `nextIcon`. Those
are `IconButton`s and carry full targets. Use them on a page a mouse or a switch
device is driving.

Without `onPageClick` it is a read-out and carries nothing, including the band. The
[`Carousel`](carousel.md) it belongs to announces the page.

The travelling styles change nothing about what is announced. Under reduced motion
the dot widens with a short tween and no overshoot, not a spring. The pill follows
the page position, so it follows a finger for as long as there is one on the screen.
A page changed in code arrives at once, with the pill already on it.

At high contrast a `Worm` rests as `Pill` does, with the current dot widened,
because a row of identical dots says where you are by colour alone. The dots that
are not current are `inactive` by default, the tier's colour for the off half of a
pair. The step buttons are ghosts, and gain an outline.
