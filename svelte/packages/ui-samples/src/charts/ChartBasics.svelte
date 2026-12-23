<script lang="ts">
	import { type LocalDate } from '@kontour-labs/ui';
	import { Chart, ChartAxis, ChartSelectionState, line, rule } from '@kontour-labs/ui-charts';
	import { week } from './data.ts'; // not shown

	// The day that is chosen.
	const selection = new ChartSelectionState<LocalDate>();
</script>

<!-- A line per route, across the days of a week, with a reference line. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		line(week, {
			x: (it) => it.day,
			y: (it) => it.riders,
			series: (it) => ({ name: `Route ${it.route}` }),
			interpolation: 'monotone',
			showPoints: true,
		}),
		rule({ y: 800, label: 'Capacity' }),
	]}
	{selection}
	aria-label="Riders this week, by route"
/>
