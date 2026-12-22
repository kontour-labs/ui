<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Stepped'), flag('Ticks', true), flag('Value label', true), flag('Enabled', true)];
</script>

<script lang="ts">
	import { RangeSlider, Text, useTheme, type ValueRange } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	let part = $state<ValueRange>([0.25, 0.7]);
	let hours = $state<ValueRange>([8, 17]);
	const disabled = $derived(!values['Enabled']);
	const hour = (value: number) => `${Math.round(value)}:00`;
</script>

<div>
	{#if values['Stepped']}
		<!-- A departure window in whole hours, which is what `minDistance` and the marks are for. -->
		<RangeSlider
			bind:value={hours}
			aria-label="Depart between"
			valueRange={[6, 20]}
			steps={13}
			showTicks={values['Ticks'] === true}
			minDistance={1}
			valueLabel={values['Value label'] ? hour : undefined}
			stateDescription={([from, to]) => `${hour(from)} to ${hour(to)}`}
			{disabled}
		/>
		<Text textStyle="labelSmall" colour="contentMuted">{hour(hours[0])} to {hour(hours[1])}</Text>
	{:else}
		<RangeSlider
			bind:value={part}
			aria-label="Part of the ride"
			valueLabel={values['Value label'] ? (value) => theme.formats.percent(value) : undefined}
			{disabled}
		/>
	{/if}
</div>

<style>
	div {
		width: 100%;
	}
</style>
