<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Photo shapes', true), flag('Disabled')];

	/** A trip's photos, as tinted boxes: forty, enough to scrub through. */
	const photos = Array.from({ length: 40 }, (_, i) => `hsl(${(i * 37) % 360} 56% 66%)`);
	/** Landscapes, portraits, a square, a sliver and a panorama, in turn. */
	const shapes = [1.5, 0.75, 1, 0.25, 16 / 9, 3, 0.8, 4 / 3];
	const shape = (page: number) => shapes[page % shapes.length]!;
</script>

<script lang="ts">
	import { Carousel, CarouselState, ThumbnailStrip } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const pages = new CarouselState({ pageCount: () => photos.length });
	const shaped = $derived(values['Photo shapes'] === true);
	const disabled = $derived(values['Disabled'] === true);
</script>

<div class="demo">
	<Carousel state={pages} aria-label="Trip photos" style="height: 220px" {disabled}>
		{#snippet children(page)}
			<div class="page">
				<div class="photo" style:background={photos[page]} style:aspect-ratio={shaped ? shape(page) : undefined} style:width={shaped ? `min(100%, ${220 * shape(page)}px)` : '100%'} style:height={shaped ? undefined : '100%'}>{page + 1}</div>
			</div>
		{/snippet}
	</Carousel>
	<ThumbnailStrip state={pages} thumbnailAspectRatio={shaped ? shape : undefined} {disabled}>
		{#snippet thumbnail(page)}<div style:background={photos[page]} style:height="100%"></div>{/snippet}
	</ThumbnailStrip>
</div>

<style>
	.demo {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.page {
		display: grid;
		place-items: center;
		height: 100%;
	}
	.photo {
		display: grid;
		place-items: center;
		color: black;
	}
</style>
