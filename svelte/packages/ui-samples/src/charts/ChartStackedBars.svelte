<script lang="ts">
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';
	import { quarter } from './data.ts'; // not shown
</script>

<!-- Bars of categories, stacked into each month's whole. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number()}
	marks={[
		bar(quarter, {
			x: (it) => it.month,
			y: (it) => it.amount,
			series: (it) => ({ name: it.category }),
			stacking: 'stacked',
		}),
	]}
	aria-label="Spending by month"
/>
