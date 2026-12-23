<script lang="ts">
	import { box, Chart, ChartAxis } from '@kontour-labs/ui-charts';
	import { journeys } from './data.ts'; // not shown
</script>

<!-- How long a trip takes on each route: the box is the middle half of the trips, and
	the slow one on the 950 is a dot past its whisker. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number({ title: 'Minutes' })}
	marks={[box(journeys, { x: (it) => it.route, samples: (it) => it.minutes })]}
	aria-label="Trip times by route"
/>
