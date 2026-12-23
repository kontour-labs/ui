<script lang="ts">
	import { untrack } from 'svelte';
	import { ChartSelectionState, SectorChart, sectors, type ChartSeries } from '@kontour-labs/ui-charts';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();

	const selection = new ChartSelectionState<ChartSeries>();
	$effect(() => {
		if (selection.x) untrack(() => onactivate?.());
	});
	const parts = [
		{ name: 'Rent', share: 45 },
		{ name: 'Food', share: 30 },
		{ name: 'Travel', share: 25 },
	];
</script>

<SectorChart
	{...rest}
	{disabled}
	{selection}
	innerRadius={0.6}
	sectors={sectors(parts, { value: (it) => it.share, series: ({ name }) => ({ name }) })}
	animateData={false}
	aria-label="Spending in September"
	style="height: 180px; {style}"
/>
