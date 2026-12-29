<script lang="ts">
	import type { Drawn } from './draw.ts';
	import { tileId } from './Tiles.svelte';

	let { shapes, uid }: { shapes: readonly Drawn[]; uid: string } = $props();
</script>

<!-- By their order, and not by a key: one frame's shapes are the last one's, moved. -->
{#each shapes as { d, fill, pattern, ink, stroke, strokeWidth, dash, opacity, cut }, index (index)}
	<path
		{d}
		style:fill={pattern ? `url(#${tileId(uid, pattern, ink)})` : (fill ?? 'none')}
		style:stroke
		style:stroke-width={strokeWidth}
		stroke-dasharray={dash}
		opacity={opacity === undefined || opacity >= 1 ? undefined : Math.round(opacity * 1e4) / 1e4}
		clip-path={cut && `url(#${uid}-${cut})`}
	/>
{/each}

<style>
	path {
		stroke-linecap: var(--k-line-cap, round);
		stroke-linejoin: round;
		/* As thick as it is meant to be while a chart drawn before its size was known is stretched to it. */
		vector-effect: non-scaling-stroke;
	}
</style>
