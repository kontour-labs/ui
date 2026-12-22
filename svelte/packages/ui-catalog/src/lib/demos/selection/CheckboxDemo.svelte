<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('In a row', true), flag('Disabled')];
</script>

<script lang="ts">
	import { Checkbox, SelectionRow } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	let delays = $state(true);
	let favourites = $state(false);
</script>

<div style="display: grid; gap: 4px; width: min(360px, 100%)">
	{#if values['In a row']}
		<SelectionRow role="checkbox" label="Notify me about delays" name="notify" value="delays" bind:selected={delays} {disabled}>
			{#snippet trailing()}<Checkbox />{/snippet}
		</SelectionRow>
		<SelectionRow role="checkbox" label="Only for favourited routes" name="notify" value="favourites" bind:selected={favourites} {disabled}>
			{#snippet trailing()}<Checkbox />{/snippet}
		</SelectionRow>
	{:else}
		<label><Checkbox name="notify" value="delays" bind:checked={delays} {disabled} /> Notify me about delays</label>
		<label><Checkbox name="notify" value="favourites" bind:checked={favourites} {disabled} /> Only for favourited routes</label>
	{/if}
	<output>{[delays && 'delays', favourites && 'favourites'].filter(Boolean).join(', ')}</output>
</div>

<style>
	label {
		display: flex;
		align-items: center;
		gap: 8px;
	}
</style>
