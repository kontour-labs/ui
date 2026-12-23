<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Rows', ['1', '2', '3', '6'], '3'), flag('Wrapped')];
</script>

<script lang="ts">
	import { ListGroup, ListItem, SelectionRow, Switch } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const stops = ['Perth Underground', 'Elizabeth Quay', 'Canning Bridge', 'Bull Creek', 'Murdoch', 'Cockburn Central'];
	let alerts = $state(true);
</script>

<ListGroup style="width: min(360px, 100%)">
	{#each stops.slice(0, Number(values['Rows'])) as stop, index (stop)}
		{#if values['Wrapped'] === true}
			<div><ListItem label={stop} supporting="Platform {index + 1}" onclick={() => {}} /></div>
		{:else}
			<ListItem label={stop} supporting="Platform {index + 1}" onclick={() => {}} />
		{/if}
	{/each}
	<SelectionRow role="switch" label="Notify me about delays" bind:selected={alerts}>
		{#snippet trailing()}<Switch />{/snippet}
	</SelectionRow>
</ListGroup>
