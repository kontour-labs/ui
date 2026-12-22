<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('In a group', true), flag('Supporting'), flag('Disabled')];
</script>

<script lang="ts">
	import { Checkbox, groupPosition, SelectionRow, Switch } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	const position = (index: number) => (values['In a group'] ? groupPosition(index, 3) : undefined);
	let live = $state(true);
	let delays = $state(false);
	let metric = $state(true);
</script>

<div style="display: grid; gap: {values['In a group'] ? 'var(--k-list-item-spacing)' : 0}; width: min(360px, 100%)">
	<SelectionRow
		role="switch"
		label="Show live vehicles"
		supporting={values['Supporting'] ? 'Where each one is on the map' : undefined}
		bind:selected={live}
		position={position(0)}
		{disabled}
	>
		{#snippet trailing()}<Switch />{/snippet}
	</SelectionRow>
	<SelectionRow role="checkbox" label="Notify me about delays" bind:selected={delays} position={position(1)} {disabled}>
		{#snippet trailing()}<Checkbox />{/snippet}
	</SelectionRow>
	<SelectionRow
		label="Distances"
		trailing={metric ? 'Kilometres' : 'Miles'}
		onclick={() => (metric = !metric)}
		position={position(2)}
		{disabled}
	/>
</div>
