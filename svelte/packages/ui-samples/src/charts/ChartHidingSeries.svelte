<script lang="ts">
	import { Chart, ChartAxis, ChartSeriesVisibilityState, line } from '@kontour-labs/ui-charts';
	import { week } from './data.ts'; // not shown

	const shown = new ChartSeriesVisibilityState();
</script>

<!-- The legend's entries become checkboxes: one hides a route, and the chart closes
	in on the one that is left. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	seriesVisibility={shown}
	aria-label="Riders this week, by route"
/>
