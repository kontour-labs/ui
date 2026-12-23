# `TopBar`

*Also on this page: `HeroImages`.*

A title and its actions, in four styles: `Small`, `Centred`, `Large` and `Hero`.

`Centred` centres the title on the bar where it fits. Only the title decides that: a
subtitle under it is fitted to the same width with an ellipsis. Where the controls
leave the title too little room, the bar is laid out exactly as `Small`, with the
title against the leading controls.

<!--sample:TopBarCollapsing-->
```kotlin
val collapse = rememberTopBarCollapseState()

// The bar collapses as the list scrolls: its collapse goes on something
// that holds both, so the bar takes the scroll until it has collapsed and
// the rows move with the finger the whole way.
Column(Modifier.topBarCollapse(collapse)) {
    TopBar(
        style = TopBarStyle.Large,
        onBack = { back() },
        collapseState = collapse,
    ) {
        +"Perth Underground"
        supporting { +"Platform 2" }
    }
    LazyColumn {
        stopRows()
    }
}
```

<!--sample:TopBarCollapsing-->
```svelte
<script lang="ts">
	import { TopBar, TopBarCollapseState } from '@kontour-labs/ui';

	const collapse = new TopBarCollapseState();
</script>

<!-- The bar stays at the top of whatever scrolls it, the page or a box, and
     collapses as that scrolls. -->
<TopBar barStyle="large" label="Perth Underground" supporting="Platform 2" backHref="/stops" collapseState={collapse} />
<StopRows />
```

### `Large`, and how it collapses

`Large` puts the actions on a first line and a large title on a second, and
collapses into a `Small` bar as the content scrolls.

With no back button, navigation or actions, the first line is left out. The title
then has the same margin above it as at its sides: the theme's `md`, or the status
bar where that is deeper, not the two added.

**The title travels.** It rises into the first line, shrinking from the large type
to the small, and lands where a `Small` bar's title sits: beside the back button
when there is one, and at the margin when there is not, so without one it rises
straight up. The bar grows shorter in step, from both lines to one. Over the last
part of the way the small title takes over from the large one, at the same size on
the same baseline, so only the weight seems to change. If the large type wraps onto
two lines, the second line fades early, as its words arrive beside the first.

**The subtitle travels too**, under the title the whole way, and lands under the
small title. Collapsed, the bar is a `Small` bar with its subtitle.

<!--svelte-->
In Svelte the bar follows whatever scrolls it by itself, the document or the box it
is in, once it is given a `new TopBarCollapseState()`. It keeps the room it had
open, so nothing under it jumps. For a list that scrolls by itself under the bar,
write the list straight after the bar in a column and put the collapse on the list:

```svelte
<TopBar barStyle="large" label="Departures" collapseState={collapse} />
<div class="list" {@attach topBarCollapse(collapse)}>…</div>
```

To drive it from anything else, pass `collapseProgress` instead: 0 open, 1
collapsed. The function of the same name works one out from any two numbers.
<!--/svelte-->

<!--compose-->
The bar does not own the scroll. `rememberTopBarCollapseState()` is the usual way to
drive it: put `Modifier.topBarCollapse(state)` on something that holds both the bar
and the list, as above, and hand the state to the bar.

The bar then takes the scroll until it has collapsed, and the rows move exactly with
the finger the whole way. If the bar shrank while the list scrolled under it, the
rows would move twice as far as the finger. Scrolling back, the list returns to its
top first and the bar opens after it. If the finger leaves a collapse part-way, it
finishes to whichever end is nearer.

**Past the content's end, the bar goes with the content.** On iOS the system's
overscroll is a rubber band that slides the whole content. On a page only just long
enough to scroll, that would carry the page up under a bar that had not finished
collapsing. So on iOS `topBarCollapse` hands the push to the bar instead, through a
rubber band as stiff as the system's. The page goes no further up than the bar's
foot, the push carries the collapse on, and the collapse finishes as any does.

On iOS a page that cannot scroll at all gets no overscroll from the system. Once the
page has shown it cannot move, the rest of the push folds the bar on through the
band, and the bar opens again when the finger lifts. Android's stretch and the
desktop never move the content's top, so they are left as they are.

**A mouse wheel opens it all the way too.** A list at its top declines a wheel's
notch before it becomes a scroll, so nothing listening to the scroll hears it.
`topBarCollapse` hears the notches the content declined, and moves the bar as far as
each would have scrolled, the way the wheel turned. A trackpad's small pieces of
scroll move it as little as they go, so a slow scroll opens it slowly. To wire the
scroll yourself, use the state's `nestedScrollConnection` with
`Modifier.nestedScroll`, which does not hear those notches.

To drive it from anything else, pass `collapseProgress` directly: 0 open, 1
collapsed. `collapseProgress(scrolled, distance)` works one out from any two
numbers.

For a bar drawn over its list instead of above it, as in the Hero example below,
hand the bar `rememberTopBarCollapseState(list)` and not
`collapseProgress(listState)`. The state follows the list where the bar lays out.
The function reads the scroll in composition, so the screen that calls it recomposes
on every frame of the scroll.
<!--/compose-->

### `Hero`: a large bar over a picture

<!--sample:TopBarHeroCollapsing-->
```kotlin
val list = rememberLazyListState()
val collapse = rememberTopBarCollapseState(list)

Box {
    // Under the bar, starting where the open bar ends: the list is the
    // only thing that scrolls, and the bar follows it. The collapse on
    // the list is for a push past its end, which takes the bar with it.
    LazyColumn(
        state = list,
        modifier = Modifier.topBarCollapse(collapse),
        contentPadding = PaddingValues(top = collapse.openHeight),
    ) {
        stopRows()
    }
    // The picture runs under the status bar and fades into the bar's colour
    // under the title, and the bar collapses as the rows go up under it.
    TopBar(
        style = TopBarStyle.Hero,
        onBack = { back() },
        image = { StopPhoto(Modifier.fillMaxSize()) },
        collapseState = collapse,
    ) {
        +"Kings Park"
        supporting { +"Fraser Avenue" }
    }
}
```

<!--sample:TopBarHeroCollapsing-->
```svelte
<script lang="ts">
	import { TopBar, TopBarCollapseState } from '@kontour-labs/ui';

	const collapse = new TopBarCollapseState();
</script>

<!-- The picture runs under the status bar and fades into the bar's colour under
     the title, and the bar collapses as the rows go up under it. -->
<TopBar barStyle="hero" label="Kings Park" supporting="Fraser Avenue" backHref="/stops" collapseState={collapse}>
	{#snippet image()}<img src={photo} alt="" />{/snippet}
</TopBar>
<StopRows />
```

A `Large` bar with a picture behind it, for the page of a place, a person or an
album. Use the `Hero` style and give the picture as `image`. The picture runs to the
window's top, under the status bar. It is `expandedHeight` tall, 360dp (about half a
phone) unless you say, or taller if the title needs it. The controls stay below the
status bar, and the title rests at the foot, as a `Large` bar's does.

**The picture runs under the title and fades into the bar's colour.** It is left
alone down to a little above the title, then eases into the bar's background. It is
most of the way there by the title's top, and by the subtitle there is only the
bar's colour. So the title and subtitle stand over the fade in the bar's own ink,
and there is no line between the picture and the page below.

**The controls have their own ground.** Over the picture, the back button and each
action sit on a disc of the bar's colour, so a dark glyph is not lost on a dark
photograph. The discs go as the bar collapses.

<!--compose-->
**It is drawn over its list, and follows the list's scroll.**
`rememberTopBarCollapseState(list)`, or `(scrollState)` for a `verticalScroll`,
reads how far the list has gone. The list pads its top by the state's `openHeight`,
which is the bar's height open, status bar included.

The list is the only thing that scrolls. As the rows go up, the bar's foot goes with
them, and the picture goes as the title comes in. Wherever the finger leaves the
list, the bar stays: it does not finish to the nearer end over a tall picture.

A hero can also be laid out above its list with `topBarCollapse`, as a `Large` bar
is. It then shares each drag with the list, and on an iPhone the system's stretch,
still relaxing from a pull, can take the start of the next drag before the bar gets
it.

**`topBarCollapse` goes on the list**, never round the bar. It handles a push past
the list's end, which the scroll cannot report. With it, the bar takes the push: the
rows go up and the bar's foot with them, through a band as stiff as the system's,
and both come back down to where the scroll left them when the finger lifts. On a
`verticalScroll` it goes ahead of the scroll.

Without it the bar still follows the list, but on iOS, on a list that scrolls less
far than the bar collapses, the system's rubber band can slide the rows up under the
picture.

Put round a box that holds the bar as well, it moves that box. A bar inside its own
collapse puts itself back, so the list still goes up and the bar stays where it is,
but the list is the right place for it.
<!--/compose-->

<!--svelte-->
In Svelte it is written above its rows like any other bar, and follows the page's
scroll. As the rows go up, the bar's foot goes with them, and the picture goes as
the title comes in.
<!--/svelte-->

Collapsed, it is a `Small` bar to the pixel. The title travels into the first line.
The picture rises behind the bar at half the speed, and fades out over the second
half of the way.

**Several pictures are a `HeroImages`**, swiped between:

<!--sample:TopBarHeroImages-->
```kotlin
val pictures = rememberCarouselState { photos.size }

// Several pictures, swiped between, with the carousel's dots over the
// fade just above the title.
TopBar(
    style = TopBarStyle.Hero,
    onBack = { back() },
    image = {
        HeroImages(pictures) { page -> StopPhoto(photos[page], Modifier.fillMaxSize()) }
    },
) {
    +"Kings Park"
    supporting { +"Fraser Avenue" }
}
```

<!--sample:TopBarHeroImages-->
```svelte
<script lang="ts">
	import { HeroImages, TopBar } from '@kontour-labs/ui';
</script>

<!-- Several pictures, swiped between, with the carousel's dots over the fade
     beside the end of the title. -->
<TopBar barStyle="hero" label="Kings Park" supporting="Fraser Avenue" backHref="/stops">
	{#snippet image()}
		<HeroImages pageCount={photos.length}>
			{#snippet children(page)}<img src={photos[page]} alt="" />{/snippet}
		</HeroImages>
	{/snippet}
</TopBar>
```

It is a [`Carousel`](carousel.md) filling the picture, one page at a time. The
carousel's [`PageIndicator`](page-indicator.md) is at the bottom end of the bar,
over the fade, on the last line of the title block: the subtitle, or the title
without one. That line stops short of the dots. One picture shows no dots.

A finger swipes anywhere on the picture that is not a button, and a pointer clicks
or drags along the dots. As the bar collapses the dots go up with the title, and are
gone a third of the way in, before the title nears the first line.

Like a single picture, it is decoration and hidden from screen readers, dots and
all. For a set of photos someone needs to page through, put a `Carousel` in the
page, where each page is announced.

**Without an `image`** it is a `Large` bar that opens to the hero's height, so a
page whose picture is sometimes missing keeps its shape. `expandedHeight` works on
`Large` too, as the least height it opens to, with the title resting at the foot of
the extra. `Small` and `Centred` ignore it, and only `Hero` draws an `image`.

**In a sheet**, give the sheet `dragHandleFloats`. The hero at the top of its
content then runs to the sheet's edge under the handle, and under the status bar at
full height, with its controls and title clear of both: see [the bottom
sheet](bottom-sheet.md#draghandlefloats--content-to-the-sheets-edge-under-the-handle).
Without it the hero starts below the handle's band.

### Content fading under the bar

`fadeUnder` lets content fade out as it passes under the bar, instead of stopping
square at its foot. The bar's ground thins out over its last 12dp, so content shows
faintly through there, and is gone 4dp past the foot, about where a divider would
be. It works with any style, and a collapsing bar's fade follows its foot. It is off
by default.

The content has to be under the bar for it to fade there. A
[`Scaffold`](scaffold.md) puts it there:

<!--compose-->
Outside one, put the bar over the content, not above it in a `Column`. The scaffold
hands the content the bar's height to pad by.
<!--/compose-->

```kotlin
Scaffold(
    topBar = { TopBar(fadeUnder = true) { +"Departures" } },
) { padding ->
    LazyColumn(contentPadding = padding) { … }
}
```

<!--sample:TopBarFadeUnder-->
```svelte
<script lang="ts">
	import { Scaffold, TopBar } from '@kontour-labs/ui';
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Departures" fadeUnder />{/snippet}
	<StopRows />
</Scaffold>
```

The fade is only drawn: a tap on a row under it reaches the row. A `showDivider`
line at the foot is where the fade starts, so you rarely want both.

### The back button

Without an `onBack` there is no back button.

<!--compose-->
In a page that a navigation host shows, pass `pageBack()`, which is null exactly
when back would not leave the page:
<!--/compose-->

<!--svelte-->
In Svelte give it a `backHref` where you know what the page is under. It is a link,
and works before any script has run. Under [`KontourKit`](navigation.md),
`usePageBack()` has the way back of the page it is in, and nothing where there is
none:
<!--/svelte-->

```kotlin
TopBar(onBack = pageBack()) { +"Perth Busport" }
```

<!--sample:TopBarBack-->
```svelte
<script lang="ts">
	import { TopBar, usePageBack } from '@kontour-labs/ui';

	const back = usePageBack();
</script>

<TopBar label="Perth Busport" onBack={back.current} />
```

<!--compose-->
Don't use `backStack.size > 1`. During a back gesture the back stack still holds the
page being swiped away, while the page under it is already on screen. A button shown
by the stack's size would appear on the root page while the gesture runs. See
[Navigation 3](../navigation3.md#a-back-button-from-the-page).
<!--/compose-->

---

## Accessibility

The title is marked as a heading, so a screen reader can jump straight to it. That
is how a user finds out what screen they are on after navigating.

<!--svelte-->
In Svelte it is an `<h1>`, or the level you give as `headingLevel`: 2 for a bar in
a sheet, whose page has a title already.
<!--/svelte-->

The back button carries `backLabel`. Action icons need a name of their own, because
the bar cannot invent one.

The bar keeps clear of the top edge by default, so it is not under the status bar on
an iOS PWA. A `Large` bar's collapse moves the title and changes nothing about what
is announced: the title is heard once, from the large one, however far the bar has
collapsed.

At high contrast the bar takes the enhanced scheme's colours and adds no edge of its
own, since it is the page's ground by default. The rule that `showDivider` draws
under it thickens with the tier. `fadeUnder` draws no fade there, and content stops
square at the bar's foot, so that it never passes under text. The back button is a
ghost [`IconButton`](icon-button.md), so it gains a ring there.

A `Hero` bar's picture is hidden from screen readers: the title says what the page
is about, and a picture behind a bar is decoration. If the picture says something
the title does not, describe it in the page.

At the title's top the fade leaves 40% of the picture. That gives the title's ink
about 5:1 over the worst of pictures, where large type needs 3:1, and the subtitle
is on the bar's colour alone. At high contrast the fade is a solid band of the bar's
colour under the words, with nothing of the picture behind them, and the discs
behind the controls take an edge. Under reduced motion the picture does not rise as
the bar collapses: it fades where it is.

<!--compose-->
`windowInsets` is for a bar at the top of the window. **A bar anywhere else, such as
in a card, a sheet or a demo on a page, passes `WindowInsets(0)`.** Otherwise it
pads itself by the status bar's height wherever it is, and over a `Hero` picture
that puts the buttons too far down.
<!--/compose-->

Reduced motion leaves the large title's collapse as it is, because the scroll
position drives it and not a clock: the title moves only as the content under it
does. A collapse left part-way lands at once instead of travelling the rest of the
way, and a push past the content's end is let go of at once. The back button keeps
its press wash and does not shrink.
