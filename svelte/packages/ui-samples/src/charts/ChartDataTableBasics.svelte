<script lang="ts">
	import { ChartAxis, ChartDataTable, line } from '@kontour-labs/ui-charts';
	import { week } from './data.ts'; // not shown
</script>

<!-- The same week as a table: a row a day, a column a route. -->
<ChartDataTable
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[line(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	aria-label="Riders this week, by route"
/>
