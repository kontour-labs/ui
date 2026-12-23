# `Carousel`

Pages shown one at a time, that snap. A carousel can be dragged with a pointer as
well as scrolled with a finger, so the indicator dots are not the only way to turn a
page on desktop.

<!--sample:CarouselWithIndicator-->
```kotlin
val scope = rememberCoroutineScope()
val carousel = rememberCarouselState { photos.size }

Carousel(carousel, contentDescription = "Stop photos") { page ->
    Text(photos[page])
}
PageIndicator(carousel, onPageClick = { scope.launch { carousel.animateScrollToPage(it) } })
```

<!--sample:CarouselWithIndicator-->
```svelte
<script lang="ts">
	import { Carousel, CarouselState, PageIndicator } from '@kontour-labs/ui';

	const carousel = new CarouselState({ pageCount: () => photos.length });
</script>

<Carousel state={carousel} aria-label="Stop photos">
	{#snippet children(page)}<img src={photos[page]!.url} alt={photos[page]!.alt} />{/snippet}
</Carousel>
<PageIndicator state={carousel} onPageClick={(page) => carousel.animateScrollToPage(page)} />
```

It always settles on a page. Stopped between two, it would be showing neither, and
the indicator under it would be wrong.

**A quarter of a page turns it**, counted from wherever the gesture began, and so does
a flick, however short. Snapping usually goes to the nearest page. A carousel's page
fills the viewport, so that would mean dragging a full-width card past its own middle,
and anything less would slide all the way back.
<!--compose-->
The quarter is `CarouselDefaults.SnapThreshold`.
<!--/compose-->

A **trackpad** uses the same threshold. A two-finger sideways push moves a little at
a time, so with a half-page threshold it would land back where it started every
time.

<!--svelte-->
In Svelte the pages are in a scroller of the browser's own, and it is the browser that
scrolls them, with its own momentum, and snaps them. So they can be swiped before any
script has run. Every page is in the document, for the browser's own search to find and
for the first HTML to have, so give a long set's pictures `loading="lazy"`. They can't
be selected or dragged out of the page, because a mouse's drag turns it.

`new CarouselState({ pageCount })` takes a function, so that a set that is still loading
is counted again. `scrollToPage` goes to a page at once, and `animateScrollToPage`
slides there. Both answer with a promise.
<!--/svelte-->

`currentPage` is derived from the scroll **offset**, and is the page nearest the
middle. The first page with a single pixel showing would flip the indicator at the very
start of a drag back, while the user is still looking at the page they were on.

### The swipe is a shortcut, not the route

The rule from [collections](collections.md#gestures-are-shortcuts-never-routes)
applies here too. A drag is invisible, has no keyboard equivalent, and is
unreachable for anyone who cannot make a sustained one. So:

- the carousel carries **previous** and **next** for a screen reader;
- it says "3 of 5";
- `PageIndicator` becomes a real target when you give it `onPageClick`. It is one
  full-height band that sends a tap to the nearest dot, a named radio button
  per page for a screen reader, and one Tab stop whose arrows move through the
  pages: [its keys](page-indicator.md#accessibility).

A carousel with a decorative indicator and no arrows can only be operated by one
input method, and the app has four.

### Page styles

**`CarouselStyle.Slide` is the default.** The pages are a strip, and the strip moves
under the viewport.

**`CarouselStyle.Hero` wipes boxes over pictures that hold still.** By default it
shows one page at a time. A swipe opens a gap that sweeps across the frame. The page
leaving is closed over from its end, the page arriving is uncovered from its start,
and neither picture moves.

Give it a `peek` and the next page waits as a narrow box beside the current one,
trading width with it as you swipe. This is Material's hero carousel. Use it for a
row of pictures, where the next one should be visible to show that the row
continues.

```kotlin
Carousel(
    carousel,
    contentDescription = "Stop photos",
    style = CarouselStyle.Hero,
    peek = 96.dp,
) { page -> Image(photos[page]) }
```

```svelte
<Carousel state={carousel} aria-label="Stop photos" carouselStyle="hero" peek={96}>
	{#snippet children(page)}<img src={photos[page].url} alt={photos[page].alt} />{/snippet}
</Carousel>
```

`peek` is how much of the next page shows, and `pageSpacing` is the gap between the
two boxes. Keep the peek to a third of the frame or less. Past that the next box
competes with the page you are looking at. Nothing clamps it, so an over-wide peek
costs the hero its width.

There is no peek by default. The frame holds only the hero, and the gap opens
between the two boxes only while a swipe is in flight. The picture then holds still
for the whole swipe. With a peek, a page arriving is still until its box reaches the
hero's width, and then slides the last gap-and-a-peek of the way home.

`parallax` is how much of the strip's travel the content of the page being left
behind keeps. Its box is pinned to the frame's start and closes over it:

- At `0` the picture holds still and is taken away.
- At `1` it travels with the strip and slides out under a shrinking window.
- At `0.2` to `0.3` it drifts behind the closing edge.

**The page arriving drifts by the same share**, in from the end as its box opens, so
the two pictures move together behind the wipe. At `0` both hold still: the arriving
picture is end-aligned in a box whose leading edge wipes across it. `parallax` is
ignored under reduced motion, and the boxes still trade width.

Use `Hero` when each page is **one picture**. Avoid it for pages with structure,
such as a form or a list. A page is measured once at the hero's width and masked
down to whatever its box currently is, so its content is **cropped, not reflowed**.
Laying text out again sixty times a second under a finger would cost too much.

The last page grows to the whole frame, past a hero's width, because there is no
page after it to fill the gap and the peek.

The drag, the snap, the keys and what a screen reader is told are the same as a
slide's.

### Indicator styles

**The default, `PageIndicatorStyle.Pill`**, puts a pill over the current dot at
rest. While a page travels, the pill stretches from the dot it is leaving to the one
it is arriving at, then contracts onto it.

The pill is at its longest exactly halfway between two pages, so it shows the middle
of a swipe. That needs a fractional page position, which is
`CarouselState.pagePosition`. Use `currentPage` for anything that has to name a
page, and `pagePosition` for anything that has to draw the space between two.

`PageIndicatorStyle.Worm` is the same travel with the pill contracting to a dot, so
at rest it looks like an indicator with no current page at all. A screen reader is
still told which dot is the current one.

`PageIndicatorStyle.Dots` widens the current dot and nothing travels. Use it where
the indicator is never the subject of a gesture.

`Pill` and `Dots` have the same layout. The row widens the current dot, and the pill
at rest is that dot's own box. So the gaps are equal all the way along, and
switching between the two moves nothing. `Worm` is narrower because it widens no
dot.

The styles differ only in the travel. The strip is one target under every style: see
[page-indicator](page-indicator.md).

---

## What it refuses

The `pageCount` lambda must not return a negative number. Zero is fine: it is what a
collection reports before it has loaded, and an empty carousel draws nothing.

A negative count is nearly always a subtraction against something that has not
arrived. The carousel throws where it is read, naming the carousel and the parameter.
<!--compose-->
Otherwise the error would be a `NegativeArraySizeException` from inside
[`PageIndicator`](page-indicator.md), which sizes an array with the count.
<!--/compose-->

## Accessibility

Its name is required. It names the set, "Stop photos", because a carousel is one
control containing several pages.

<!--compose-->
The name is `contentDescription`. The current page is the carousel's
`stateDescription`, and it exposes previous and next as `CustomAccessibilityAction`s,
so paging does not depend on a swipe or a pointer.
<!--/compose-->

<!--svelte-->
In Svelte the name is `aria-label`. The pages are a group in it, called "3 of 5", with a
previous and a next button before them that only a screen reader finds. The new page is
read out after one of those or a key, and not after a swipe. The pages are one Tab stop,
whose left and right arrows turn a page, mirrored for right-to-left reading, and whose
Home and End go to the first and last. Tab goes on into what is in a page, and turns to
it.
<!--/svelte-->

A carousel hides content by default, so anything essential inside one is behind a
gesture. Give it a [`PageIndicator`](page-indicator.md) with `onPageClick`, or
reconsider the carousel.

The carousel draws no edge or line of its own, so at high contrast only the
pages' own content changes. A `PageIndicator` beside it takes the tier: the dots
that are not current are `inactive`, and a `Worm` rests with the current dot
widened.

Under reduced motion a page reached by the previous and next actions, a dot or
`animateScrollToPage` arrives at once, without sliding, and `parallax` is ignored. A
swipe still follows the finger, and the settle onto the nearest page when it lets go
has no overshoot.
