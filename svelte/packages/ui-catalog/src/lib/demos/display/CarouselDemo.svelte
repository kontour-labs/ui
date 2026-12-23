<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Pages', ['slide', 'hero']),
		// Off is the component's own: one page in the frame, and the gap only there while a swipe is.
		flag('Peek'),
		// A drift behind the closing edge, well short of a slide.
		flag('Parallax'),
		choice('Style', ['pill', 'dots', 'worm']),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { Card, Carousel, CarouselState, PageIndicator, Text, type CarouselStyle, type PageIndicatorStyle } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const carousel = new CarouselState({ pageCount: () => 4 });
</script>

<div class="demo">
	<Carousel
		state={carousel}
		aria-label="Stop photos"
		carouselStyle={values['Pages'] as CarouselStyle}
		peek={values['Peek'] ? 96 : undefined}
		parallax={values['Parallax'] ? 0.3 : 0}
		disabled={values['Disabled'] === true}
	>
		{#snippet children(page)}
			<Card variant="filled" style="width: 100%; height: 120px">
				<div class="photo"><Text textStyle="titleMedium">Photo {page + 1}</Text></div>
			</Card>
		{/snippet}
	</Carousel>
	<PageIndicator state={carousel} indicatorStyle={values['Style'] as PageIndicatorStyle} onPageClick={(page) => carousel.animateScrollToPage(page)} />
</div>

<style>
	.demo {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		justify-items: center;
		gap: var(--k-spacing-xs);
		width: 100%;
	}
	.photo {
		display: grid;
		justify-items: center;
	}
</style>
