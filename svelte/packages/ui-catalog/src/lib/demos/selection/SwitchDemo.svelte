<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('In a row', true), flag('Disabled')];
</script>

<script lang="ts">
	import { SelectionRow, Switch } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	let live = $state(true);
</script>

<div style="display: grid; justify-items: center; width: min(360px, 100%)">
	{#if values['In a row']}
		<SelectionRow role="switch" label="Show live vehicles" name="live" bind:selected={live} {disabled}>
			{#snippet trailing()}<Switch />{/snippet}
		</SelectionRow>
	{:else}
		<Switch aria-label="Show live vehicles" name="live" bind:checked={live} {disabled} />
	{/if}
	<output>{live ? 'On' : 'Off'}</output>
</div>
