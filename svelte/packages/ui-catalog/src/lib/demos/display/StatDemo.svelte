<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Trend', ['positive', 'negative', 'neutral']), choice('Alignment', ['start', 'center', 'end'])];
</script>

<script lang="ts">
	import { Stat, type StatProps, type StatTrend } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const alignment = $derived(values['Alignment'] as StatProps['alignment']);
</script>

<div>
	<Stat value="4 min" label="Next departure" supporting="Platform 2" {alignment} />
	<Stat value="94%" label="On time" trend="2% on last week" trendDirection={values['Trend'] as StatTrend} {alignment} />
</div>

<style>
	div {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xl);
	}
</style>
