<script lang="ts">
	import { area, Chart, ChartAxis } from '@kontour-labs/ui-charts';
	import { week } from './data.ts'; // not shown
</script>

<!-- The week's riders by route, stacked about the middle: how thick each route is
	says how many it carried. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		area(week, {
			x: (it) => it.day,
			y: (it) => it.riders,
			series: (it) => ({ name: `Route ${it.route}` }),
			stacking: 'centred',
			interpolation: 'monotone',
		}),
	]}
	aria-label="Riders this week, by route"
/>
