<script lang="ts">
	import { bar, ChartAxis, ChartDataTable } from '@kontour-labs/ui-charts';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _, onactivate: __, ...rest }: SpecimenProps = $props();

	const riders = [
		{ month: 'Jul', riders: 620 },
		{ month: 'Aug', riders: 710 },
		{ month: 'Sep', riders: 680 },
	];
</script>

<ChartDataTable
	{...rest}
	striped
	xAxis={ChartAxis.category({ categories: riders.map((it) => it.month) })}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		bar(riders, { x: (it) => it.month, y: (it) => it.riders, series: () => ({ name: 'Route 950' }) }),
		bar(riders, { x: (it) => it.month, y: (it) => it.riders - 240, series: () => ({ name: 'Route 951' }) }),
	]}
/>
