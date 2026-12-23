<!-- A chart with an axis each way, and only the marks it draws. -->
<script lang="ts">
	import { KontourTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';

	const riders = [
		{ day: 'Mon', count: 640 },
		{ day: 'Tue', count: 720 },
	];
</script>

<KontourTheme>
	<Chart
		xAxis={ChartAxis.category()}
		yAxis={ChartAxis.number()}
		marks={[bar(riders, { x: (it) => it.day, y: (it) => it.count })]}
		aria-label="Riders"
	/>
</KontourTheme>
