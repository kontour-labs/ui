<script lang="ts">
	import { type LocalDate } from '@kontour-labs/ui';
	import { Chart, ChartAxis, ChartSelectionState, line } from '@kontour-labs/ui-charts';
	import { week } from './data.ts'; // not shown

	const selection = new ChartSelectionState<LocalDate>();
</script>

<!-- A mouse selects a day by clicking it, as a finger does by tapping: moving across
	the chart leaves the selected day where it is. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	{selection}
	hoverSelection="never"
	aria-label="Riders this week, by route"
/>
