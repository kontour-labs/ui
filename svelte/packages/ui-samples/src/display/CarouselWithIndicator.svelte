<script lang="ts">
	import { Carousel, CarouselState, PageIndicator } from '@kontour-labs/ui';
	import { photos } from './stand-ins.ts'; // not shown

	const carousel = new CarouselState({ pageCount: () => photos.length });
</script>

<Carousel state={carousel} aria-label="Stop photos">
	{#snippet children(page)}<img src={photos[page]!.url} alt={photos[page]!.alt} />{/snippet}
</Carousel>
<PageIndicator state={carousel} onPageClick={(page) => carousel.animateScrollToPage(page)} />
