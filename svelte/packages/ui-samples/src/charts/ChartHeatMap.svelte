<script lang="ts">
	import { cell, Chart, ChartAxis } from '@kontour-labs/ui-charts';
	import { mornings } from './data.ts'; // not shown
</script>

<!-- Riders by day and hour, each cell shaded by how many, with the scale under the
	plot. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.category<string>()}
	marks={[cell(mornings, { x: (it) => it.day, y: (it) => it.hour, value: (it) => it.riders })]}
	aria-label="Morning riders by day and hour"
/>
