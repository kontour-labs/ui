<script lang="ts">
	import { Chart, ChartAxis, point, stem } from '@kontour-labs/ui-charts';
	import { fares } from './data.ts'; // not shown
</script>

<!-- Each route's two fares, joined by a stem: a dumbbell. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number({ title: 'Fare' })}
	marks={[
		stem(fares, { x: (it) => it.route, yStart: (it) => it.offPeak, yEnd: (it) => it.peak, style: { colour: 'outlineStrong' } }),
		point(fares, { x: (it) => it.route, y: (it) => it.offPeak, series: () => ({ name: 'Off-peak' }) }),
		point(fares, { x: (it) => it.route, y: (it) => it.peak, series: () => ({ name: 'Peak' }) }),
	]}
	aria-label="Fares by route"
/>
