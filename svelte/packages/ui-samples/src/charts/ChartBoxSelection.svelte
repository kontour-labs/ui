<script lang="ts">
	import { Chart, ChartAxis, ChartRangeSelectionState, point } from '@kontour-labs/ui-charts';
	import { days } from './data.ts'; // not shown

	const box = new ChartRangeSelectionState<number, number>({ mode: 'box' });
</script>

<!-- A box round some of a scatter's points: the hot days that used the most. -->
<Chart
	xAxis={ChartAxis.number({ title: 'Hottest, °C' })}
	yAxis={ChartAxis.number({ title: 'kWh' })}
	marks={[point(days, { x: (it) => it.hottest, y: (it) => it.used })]}
	rangeSelection={box}
	aria-label="Each day's heat against its use"
/>
