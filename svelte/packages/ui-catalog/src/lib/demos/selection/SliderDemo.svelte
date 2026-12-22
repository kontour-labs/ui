<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Stepped'), flag('Ticks', true), flag('Minor ticks', true), flag('Value label', true), flag('Enabled', true)];
</script>

<script lang="ts">
	import { Slider, Text, useTheme } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	let amount = $state(0.35);
	let stepped = $state(3);
	const disabled = $derived(!values['Enabled']);
</script>

<div>
	{#if values['Stepped']}
		<Slider
			bind:value={stepped}
			aria-label="Crowding"
			valueRange={[1, 5]}
			steps={3}
			minorTicks={values['Minor ticks'] ? 1 : 0}
			showTicks={values['Ticks'] === true}
			valueLabel={values['Value label'] ? (value) => theme.formats.integer(value) : undefined}
			stateDescription={(value) => `${theme.formats.integer(value)} of 5`}
			{disabled}
		/>
		<Text textStyle="labelSmall" colour="contentMuted">{theme.formats.integer(stepped)} of 5</Text>
	{:else}
		<Slider
			bind:value={amount}
			aria-label="Volume"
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
