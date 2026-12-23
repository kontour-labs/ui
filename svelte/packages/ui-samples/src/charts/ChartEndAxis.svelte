<script lang="ts">
	import { useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis, line, onEndAxis } from '@kontour-labs/ui-charts';
	import { takings } from './data.ts'; // not shown

	const theme = useTheme();
</script>

<!-- Two series in different units, each against its own axis: the riders up the
	start edge, and what they paid down the end. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	endYAxis={ChartAxis.number({ title: 'Takings', label: (it) => theme.formats.currency(it, 'AUD') })}
	marks={[
		bar(takings, { x: (it) => it.day, y: (it) => it.riders, series: () => ({ name: 'Riders' }) }),
		onEndAxis([line(takings, { x: (it) => it.day, y: (it) => it.fares, series: () => ({ name: 'Takings' }), showPoints: true })]),
	]}
	aria-label="Route 950's riders and takings this week"
/>
