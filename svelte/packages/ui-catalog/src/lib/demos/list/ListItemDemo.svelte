<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [
		flag('Supporting', true),
		flag('Overline'),
		flag('Leading', true),
		flag('Trailing', true),
		flag('Selected'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { Button, groupPosition, Icon, ListItem } from '@kontour-labs/ui';
	import { IconTrain } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const stops = ['Perth Underground', 'Elizabeth Quay', 'Canning Bridge'];
	let open = $state('');
</script>

{#snippet train()}<Icon icon={IconTrain} />{/snippet}
{#snippet save()}<Button size="small" variant="secondary" onclick={() => (open = 'Saved')}>Save</Button>{/snippet}

<div style="display: grid; gap: var(--k-list-item-spacing); width: min(360px, 100%)">
	{#each stops as stop, index (stop)}
		<ListItem
			label={stop}
			supporting={values['Supporting'] ? `Platform ${index + 1}` : undefined}
			overline={values['Overline'] ? 'Mandurah line' : undefined}
			leading={values['Leading'] ? train : undefined}
			trailing={values['Trailing'] ? (index === 1 ? save : `${index + 2} min`) : undefined}
			selected={index === 0 && values['Selected'] === true}
			disabled={values['Disabled'] === true}
			position={groupPosition(index, stops.length)}
			onclick={() => (open = stop)}
		/>
	{/each}
	<output>{open}</output>
</div>
