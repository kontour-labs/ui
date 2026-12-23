<script lang="ts">
	import { Text, useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis, ChartSelectionState } from '@kontour-labs/ui-charts';
	import { quarter } from './data.ts'; // not shown

	const theme = useTheme();
	const selection = new ChartSelectionState<string>();
	const money = (amount: number) => theme.formats.currency(amount, 'AUD');
</script>

<!-- The selected month's tooltip says what was left of a budget, in place of each
	category's figure. -->
<Chart
	xAxis={ChartAxis.category<string>()}
	yAxis={ChartAxis.number()}
	marks={[bar(quarter, { x: (it) => it.month, y: (it) => it.amount, series: (it) => ({ name: it.category }) })]}
	{selection}
	aria-label="Spending by month"
>
	{#snippet tooltip(shown)}
		{const spent = $derived(shown.values.reduce((sum, it) => sum + it.value, 0))}
		<Text as="div" textStyle="labelSmall" colour="contentMuted">{shown.label}</Text>
		<Text as="div" textStyle="titleSmall">{money(spent)}</Text>
		<Text as="div">{money(2500 - spent)} under budget</Text>
	{/snippet}
</Chart>
