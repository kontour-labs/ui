<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		flag('Long press', true),
		flag('Shows its press', true),
		flag('Disabled'),
		choice('Press scale', ['0.97', '1', '0.9']),
		flag('Small'),
	];
</script>

<script lang="ts">
	import { pressable, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let said = $state('');
</script>

<button
	class={['tile', values['Small'] && 'small']}
	disabled={values['Disabled'] === true}
	onclick={() => (said = 'Opened')}
	{@attach pressable({
		onlongpress: values['Long press'] ? () => (said = 'Pinned') : undefined,
		longPressLabel: 'Pin',
		pressScale: Number(values['Press scale']),
		showsPress: values['Shows its press'] === true,
	})}
>
	{#if values['Small']}
		×
	{:else}
		<Text textStyle="titleSmall">Perth Station</Text>
		<Text textStyle="bodySmall" colour="contentMuted">12 routes</Text>
	{/if}
</button>
<output>{said}</output>

<style>
	.tile {
		display: grid;
		gap: 8px;
		padding: 16px;
		border: 0;
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background-color: var(--k-colour-surface-sunken);
		color: inherit;
		text-align: start;
	}
	.small {
		place-items: center;
		width: 16px;
		height: 16px;
		padding: 0;
	}
	.tile:disabled {
		color: var(--k-colour-content-disabled);
	}
</style>
