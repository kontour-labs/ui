<script lang="ts" module>
	import type { FillPattern } from '@kontour-labs/ui';

	/** What a pattern's `<pattern>` is called, so that a shape can be filled with it. */
	export const tileId = (uid: string, pattern: FillPattern): string => {
		const name = typeof pattern === 'string' ? pattern : JSON.stringify(pattern);
		let hash = 0;
		for (const letter of name) hash = (hash * 31 + letter.codePointAt(0)!) | 0;
		return `${uid}-${(hash >>> 0).toString(36)}`;
	};
</script>

<script lang="ts">
	import { tileOf } from './tiles.ts';

	let { patterns, ink, uid, scale = 1 }: { patterns: readonly FillPattern[]; ink: string; uid: string; scale?: number } = $props();

	const tiles = $derived([...new Map(patterns.map((pattern) => [tileId(uid, pattern), tileOf(pattern)]))]);
</script>

<!-- The patterns that shapes are filled with. In the chart's own space, so that the lines of two shapes side by side meet. -->
<defs>
	{#each tiles as [id, tile] (id)}
		{#if tile}
			<pattern {id} width={tile.width} height={tile.height} patternUnits="userSpaceOnUse" patternTransform={scale === 1 ? undefined : `scale(${scale})`} style:color={ink}>
				{#if tile.lines}<path d={tile.lines} style:stroke-width={tile.weight} />{/if}
				{#each tile.dots?.at ?? [] as [x, y], index (index)}<circle cx={x} cy={y} style:r={tile.dots?.size && `${tile.dots.size / 2}px`} />{/each}
				<!-- eslint-disable-next-line svelte/no-at-html-tags -- An app's own drawing, given as SVG. -->
				{#if tile.markup}{@html tile.markup}{/if}
			</pattern>
		{/if}
	{/each}
</defs>

<style>
	/* Half again a border, and a dot wider than a line, to be as dark: `fillPattern`'s own. */
	path {
		fill: none;
		stroke: currentColor;
		stroke-width: calc(var(--k-sizing-border-width) * 1.5);
	}
	circle {
		fill: currentColor;
		r: calc(var(--k-sizing-border-width) * 1.5 * 1.1);
	}
</style>
