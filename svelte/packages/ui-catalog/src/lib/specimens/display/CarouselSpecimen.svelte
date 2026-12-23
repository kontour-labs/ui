<script lang="ts">
	import { Carousel, CarouselState, PageIndicator, Surface, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();

	const carousel = new CarouselState({ pageCount: () => 3 });
</script>

<div style="display: grid; grid-template-columns: minmax(0, 1fr); justify-items: center; gap: 8px; width: 100%; {style ?? ''}" {...rest}>
	<Carousel state={carousel} aria-label="Stop photos" style="height: 80px" {disabled}>
		{#snippet children(page)}
			<Surface shape="small" containerColour="surfaceSunken" style="height: 80px; justify-items: center"><Text>Photo {page + 1}</Text></Surface>
		{/snippet}
	</Carousel>
	<PageIndicator
		state={carousel}
		onPageClick={(page) => {
			onactivate?.();
			void carousel.animateScrollToPage(page);
		}}
	/>
</div>
