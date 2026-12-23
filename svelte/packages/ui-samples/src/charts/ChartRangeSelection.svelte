<script lang="ts">
	import { type LocalDate, useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis, ChartRangeSelectionState } from '@kontour-labs/ui-charts';
	import { week } from './data.ts'; // not shown

	const theme = useTheme();
	const range = new ChartRangeSelectionState<LocalDate, number>();
	const order = ({ year, month, day }: LocalDate) => Date.UTC(year, month - 1, day);
	const marked = $derived.by(() => {
		const { xStart: from, xEnd: to } = range;
		if (!from || !to) return undefined;
		const days = week.filter((it) => order(it.day) >= order(from) && order(it.day) <= order(to));
		return { from, to, riders: days.reduce((sum, it) => sum + it.riders, 0) };
	});
</script>

<!-- Drag across the week to mark some days, and say what they came to. -->
<Chart
	xAxis={ChartAxis.date()}
	yAxis={ChartAxis.number({ title: 'Riders' })}
	marks={[bar(week, { x: (it) => it.day, y: (it) => it.riders, series: (it) => ({ name: `Route ${it.route}` }) })]}
	rangeSelection={range}
	aria-label="Riders this week, by route"
/>
{#if marked}
	<p>{theme.formats.decimal(marked.riders, 0)} riders, {theme.formats.date(marked.from)} to {theme.formats.date(marked.to)}</p>
{/if}
