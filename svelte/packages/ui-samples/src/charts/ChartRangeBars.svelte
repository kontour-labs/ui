<script lang="ts">
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';
	import { autumn } from './data.ts'; // not shown
</script>

<!-- Each month from its coldest to its warmest, a bar from one to the other. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number({ title: '°C' })}
	marks={[bar(autumn, { x: (it) => it.month, yStart: (it) => it.low, yEnd: (it) => it.high })]}
	aria-label="Temperatures in autumn"
/>
