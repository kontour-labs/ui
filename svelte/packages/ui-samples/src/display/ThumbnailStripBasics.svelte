<script lang="ts">
	import { Carousel, CarouselState, ThumbnailStrip } from '@kontour-labs/ui';
	import { photos } from './stand-ins.ts'; // not shown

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
