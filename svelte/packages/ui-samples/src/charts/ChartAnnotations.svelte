<script lang="ts">
	import { band, Chart, ChartAxis, line, region, rule } from '@kontour-labs/ui-charts';
	import { ahead, holidays, newTimetable, route950, today } from './data.ts'; // not shown

	const series = () => ({ name: 'Route 950' });
</script>

<!-- The week so far, a forecast's likely range after today, and what else happened:
	a span shaded and named, events pinned above the plot. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[
		region({ xStart: today, label: 'Forecast' }),
		region({ xStart: holidays.from, xEnd: holidays.to, label: 'School holidays' }),
		band(ahead, { x: (it) => it.day, yStart: (it) => it.low, yEnd: (it) => it.high, series }),
		line(route950, { x: (it) => it.day, y: (it) => it.riders, series }),
		line(ahead, { x: (it) => it.day, y: (it) => it.likely, series, style: { line: 'dashed' } }),
		rule({ x: newTimetable, label: 'Timetable change' }),
		rule({ y: 800, label: 'Capacity' }),
	]}
	aria-label="Route 950 this week, and the next two days"
	style="height: 240px"
/>
