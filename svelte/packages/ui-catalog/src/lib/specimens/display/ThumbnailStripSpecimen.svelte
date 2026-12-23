<script lang="ts">
	import { CarouselState, ThumbnailStrip } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();

	const carousel = new CarouselState({ pageCount: () => 12 });
	const tones = ['info', 'success', 'warning', 'accent'];
	let was = 0;
	$effect(() => {
		if (carousel.currentPage !== was) onactivate?.();
		was = carousel.currentPage;
	});
</script>

<ThumbnailStrip state={carousel} {disabled} {...rest} style="width: 260px; max-width: 100%; {style ?? ''}">
	{#snippet thumbnail(page)}<div style="height: 100%; background: var(--k-colour-{tones[page % 4]}-solid)"></div>{/snippet}
</ThumbnailStrip>
