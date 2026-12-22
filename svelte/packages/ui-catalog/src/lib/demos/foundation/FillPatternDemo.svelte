<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Scale', ['1', '0.7', '2'])];
</script>

<script lang="ts">
	import { fillPattern, Text, type FillPattern } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const scale = $derived(Number(values['Scale']));
	const patterns: [string, FillPattern][] = [
		...(['solid', 'diagonal', 'reverseDiagonal', 'horizontal', 'vertical', 'crossHatch', 'grid', 'dots'] as const).map((name): [string, FillPattern] => [name, name]),
		['open', { lines: ['rising'], spacing: 14, weight: 2 }],
		['halftone', { dots: 3, spacing: 8, staggered: true }],
		['plus', { tile: '<path d="M5 2v6M2 5h6" stroke="currentColor" stroke-width="2" />', width: 10, height: 10 }],
	];
</script>

<div class="all">
	{#each patterns as [name, pattern] (name)}
		<div class="swatch" data-pattern={name} style={fillPattern(pattern, 'color-mix(in srgb, currentColor 35%, transparent)', { scale })}><Text textStyle="labelMedium">{name}</Text></div>
	{/each}
</div>

<style>
	.all {
		display: grid;
		grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
		gap: 12px;
		width: 100%;
	}
	.swatch {
		display: grid;
		place-items: center;
		height: 72px;
		border-radius: var(--k-shape-small);
		background-color: var(--k-colour-accent-container);
		color: var(--k-colour-accent-on-container);
	}
</style>
