# `ThumbnailStrip`

*Also on this page: `ThumbnailStripDefaults`.*

A row of thumbnails under a [`Carousel`](carousel.md), one a page, like a photo
app's filmstrip. The current page's is in the middle and wider than the rest. Drag
the row to scrub through the pages, or press a thumbnail to go to it.

<!--sample:ThumbnailStripBasics-->
```kotlin
val pages = rememberCarouselState { photoCount }

Column {
    Carousel(pages, contentDescription = "Trip photos") { page -> photo(page, Modifier.fillMaxWidth()) }
    // Under the photos: dragged, it scrubs through them; a thumbnail pressed goes to it.
    ThumbnailStrip(pages) { page -> photo(page, Modifier.fillMaxSize()) }
}
```

<!--sample:ThumbnailStripBasics-->
```svelte
<script lang="ts">
	import { Carousel, CarouselState, ThumbnailStrip } from '@kontour-labs/ui';

	const pages = new CarouselState({ pageCount: () => photos.length });
</script>

<Carousel state={pages} aria-label="Trip photos">
	{#snippet children(page)}<img src={photos[page]!.url} alt={photos[page]!.alt} />{/snippet}
</Carousel>
<!-- Under the photos: dragged, it scrubs through them; a thumbnail pressed goes to it. -->
<ThumbnailStrip state={pages}>
	{#snippet thumbnail(page)}<img src={photos[page]!.url} alt="" />{/snippet}
</ThumbnailStrip>

<style>
	img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
</style>
```

**It shares the carousel's state.** Give it the `CarouselState` the carousel has,
and the two move together. Swipe the photos and the strip slides with them, a
thumbnail widening as its page comes to the middle and narrowing as it leaves. Drag
the strip and the photos follow the finger. Let go and it settles on the nearest
page, or a little further on if it was let go moving, as a flick does. Each page
passed under the finger is felt as a detent where the platform has haptics.

**`thumbnail` draws a page's thumbnail**, filling the box it is given: the same
picture as the page, cropped to fit. Each is cut to the theme's smallest corner.
Only the thumbnails on screen are drawn, so a strip of thousands of photos costs
what a screenful does.

**`pageDescription`** says what a thumbnail is, "Page 2 of 40" by default, as a
[`PageIndicator`](page-indicator.md)'s dot is. Where the carousel's own
name does not say what the pages are, name them here: "Photo 2 of
40".

**`thumbnailAspectRatio` gives the current thumbnail its photo's own shape.** It
returns each page's width over its height, so a portrait widens less than a
landscape does. A page it returns `null` for takes the usual width, 64dp. Moving from one
page to the next, the strip slides from one shape to the other without a jump.

The width is kept between a thumbnail's own 28dp and 112dp, a little over a 7:3 panorama
at the strip's height, so one panorama does not take the strip. A photo narrower
than a thumbnail is shown whole at that width, with black bars at its sides.

<!--sample:ThumbnailStripShapes-->
```kotlin
val pages = rememberCarouselState { photos.size }

Column {
    Carousel(pages, contentDescription = "Trip photos") { page -> photo(photos[page], Modifier.fillMaxWidth()) }
    // The current one widens to its photo's own shape.
    ThumbnailStrip(
        pages,
        thumbnailAspectRatio = { page -> photos[page].width.toFloat() / photos[page].height },
    ) { page -> photo(photos[page], Modifier.fillMaxSize()) }
}
```

<!--sample:ThumbnailStripShapes-->
```svelte
<script lang="ts">
	import { Carousel, CarouselState, ThumbnailStrip } from '@kontour-labs/ui';

	const pages = new CarouselState({ pageCount: () => photos.length });
</script>

<Carousel state={pages} aria-label="Trip photos">
	{#snippet children(page)}<img src={photos[page]!.url} alt={photos[page]!.alt} />{/snippet}
</Carousel>
<!-- The current one widens to its photo's own shape. -->
<ThumbnailStrip state={pages} thumbnailAspectRatio={(page) => photos[page]!.width / photos[page]!.height}>
	{#snippet thumbnail(page)}<img src={photos[page]!.url} alt="" />{/snippet}
</ThumbnailStrip>

<style>
	img {
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
</style>
```

The strip is a fingertip's 48dp tall. Disabled, it is shown without letting it be
pressed, dragged or stepped.

<!--compose-->
`ThumbnailStripDefaults` has the sizes: `Height`; `ThumbnailWidth`, how wide each
thumbnail beside the current one is; `CurrentWidth`, how wide the current one grows;
and `Gap`.
<!--/compose-->

## Accessibility

A screen reader reaches each thumbnail as one of a group, read by `pageDescription`
and as selected when it is the current page. Activating one goes to its page. A
keyboard reaches the strip as one stop, with a focus ring. The left and right arrows
step a page, mirrored for right-to-left reading, and Home and End go to the first
and last.

Under reduced motion a thumbnail pressed, a key or a screen reader's action goes to
its page at once without sliding there, as a carousel's own arrows do. A drag still
follows the finger, because the reader is moving it.

At high contrast nothing changes, because the strip draws no ink of its own. The
thumbnails are the app's pictures, the current page is told apart by its width and
not by a colour, and the focus ring is the tier's.
