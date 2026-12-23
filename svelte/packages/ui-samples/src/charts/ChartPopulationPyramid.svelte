<script lang="ts">
	import { useTheme } from '@kontour-labs/ui';
	import { bar, Chart, ChartAxis } from '@kontour-labs/ui-charts';
	import { cohorts } from './data.ts'; // not shown

	const theme = useTheme();
</script>

<!-- Men to the left as negatives and women to the right, both written as the number
	of people they are. -->
<Chart
	xAxis={ChartAxis.number({ title: 'People', label: (it) => theme.formats.decimal(Math.abs(it), 0) })}
	yAxis={ChartAxis.category<string>()}
	marks={[bar(cohorts, { x: (it) => it.people, y: (it) => it.ages, series: (it) => ({ name: it.sex }) })]}
	aria-label="Population by age and sex"
/>
