<script lang="ts">
	import { useTheme } from '@kontour-labs/ui';
	import { SectorChart, sectors } from '@kontour-labs/ui-charts';
	import { september } from './data.ts'; // not shown

	const theme = useTheme();
</script>

<!-- September's spending as a donut, with the total in its hole. -->
<SectorChart
	sectors={sectors(september, { value: (it) => it.amount, series: (it) => ({ name: it.category }) })}
	innerRadius={0.6}
	aria-label="Spending in September"
>
	{#snippet centre()}{theme.formats.currency(2025, 'AUD')}{/snippet}
</SectorChart>
