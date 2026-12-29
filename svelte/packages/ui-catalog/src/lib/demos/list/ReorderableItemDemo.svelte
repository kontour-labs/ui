<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		flag('Drag handles', true),
		choice('Handle side', ['end', 'start']),
		choice('Start', ['auto', 'immediate', 'longPress']),
		flag('Uneven'),
		flag('Swipes too'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { type DragStart, Icon, ListGroup, ListItem, ReorderableItem, ReorderableState, SwipeActions, type ReorderHandleSide } from '@kontour-labs/ui';
	import { IconBus, IconGripVertical, IconTrash } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let stops = $state(['Perth Underground', 'Elizabeth Quay', 'Canning Bridge', 'Bull Creek', 'Murdoch', 'Cockburn Central', 'Aubin Grove', 'Kwinana']);
	const reorder = new ReorderableState({ onMove: (from, to) => stops.splice(to, 0, ...stops.splice(from, 1)) });
	const tall = (stop: string) => values['Uneven'] === true && stop.startsWith('C');
</script>

{#snippet row(stop: string)}
	<ListItem label={stop} minHeight={tall(stop) ? 120 : undefined}>
		{#snippet leading()}<Icon icon={IconBus} />{/snippet}
	</ListItem>
{/snippet}

<!-- Its height is its own, as a list that scrolls has to have. -->
<div class="list">
	<ListGroup>
		{#each stops as stop, index (stop)}
			<ReorderableItem
				state={reorder}
				{index}
				itemCount={stops.length}
				disabled={values['Disabled'] === true}
				handleIcon={values['Drag handles'] ? IconGripVertical : undefined}
				handleSide={values['Handle side'] as ReorderHandleSide}
				start={values['Start'] as DragStart}
			>
				{#if values['Swipes too']}
					<SwipeActions end={[{ label: 'Remove', icon: IconTrash, containerColour: 'danger.solid', onAction: () => (stops = stops.filter((each) => each !== stop)) }]}>
						{@render row(stop)}
					</SwipeActions>
				{:else}
					{@render row(stop)}
				{/if}
			</ReorderableItem>
		{/each}
	</ListGroup>
</div>

<style>
	.list {
		width: min(420px, 100%);
		height: 220px;
		overflow: hidden auto;
	}
</style>
