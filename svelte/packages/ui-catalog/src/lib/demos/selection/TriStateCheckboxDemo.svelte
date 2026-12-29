<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('In a row'), flag('Disabled')];
</script>

<script lang="ts">
	import { Checkbox, SelectionRow, TriStateCheckbox, type ToggleableState } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	const lines = $state([
		{ name: 'Mandurah line', on: true },
		{ name: 'Fremantle line', on: false },
		{ name: 'Yanchep line', on: false },
	]);
	const chosen = $derived(lines.filter((line) => line.on).length);
	const all: ToggleableState = $derived(chosen === 0 ? 'off' : chosen === lines.length ? 'on' : 'indeterminate');

	function toggleAll() {
		const to = all !== 'on';
		for (const line of lines) line.on = to;
	}
</script>

<div style="width: min(360px, 100%)">
	{#if values['In a row']}
		<SelectionRow role="checkbox" label="Every line" selected={all === 'on'} onSelectedChange={toggleAll} {disabled}>
			{#snippet leading()}<TriStateCheckbox state={all} />{/snippet}
		</SelectionRow>
	{:else}
		<label><TriStateCheckbox state={all} onclick={toggleAll} {disabled} /> Every line</label>
	{/if}
	{#each lines as line (line.name)}
		<SelectionRow role="checkbox" label={line.name} bind:selected={line.on} {disabled}>
			{#snippet leading()}<Checkbox />{/snippet}
		</SelectionRow>
	{/each}
</div>

<style>
	label {
		display: flex;
		align-items: center;
		gap: 12px;
		padding: 0 12px;
	}
</style>
