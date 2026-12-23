<script lang="ts" module>
	import { DragType } from '@kontour-labs/ui';
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Archive full'), flag('Disabled'), flag('Timetable gone')];
	const fileType = new DragType<string>('timetable');
</script>

<script lang="ts">
	import { Button, dragSource, DropTargetState, DropZone, Tag } from '@kontour-labs/ui';
	import { IconArchive } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const all = ['Timetable', 'Fares', 'Signage'];
	let archived = $state<string[]>([]);
	const left = $derived(all.filter((each) => !archived.includes(each) && !(values['Timetable gone'] && each === 'Timetable')));
	const archive = new DropTargetState('Archive', {
		type: fileType,
		accepts: () => values['Archive full'] !== true,
		onDrop: (name) => (archived = [...archived, name]),
	});
</script>

<div class="column">
	<div class="row">
		{#each left as name (name)}
			<span {@attach dragSource({ type: fileType, payload: name, label: name, disabled: values['Disabled'] === true })}><Tag>{name}</Tag></span>
		{/each}
	</div>
	<DropZone
		state={archive}
		title="Drop here to archive"
		message={archived.length ? archived.join(', ') : 'Drag a tag onto this'}
		leading={IconArchive}
		disabled={values['Disabled'] === true}
	/>
	{#if archived.length}<Button variant="ghost" size="small" onclick={() => (archived = [])}>Restore</Button>{/if}
</div>

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-md);
		width: min(420px, 100%);
	}
	.row {
		display: flex;
		gap: var(--k-spacing-sm);
		min-height: 24px;
	}
</style>
