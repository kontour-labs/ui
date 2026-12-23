<script lang="ts" module>
	import { DragType } from '@kontour-labs/ui';
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Drag handles', true), flag('Two at most in Doing')];

	interface Task {
		id: number;
		title: string;
	}
	const taskType = new DragType<Task>('task');
</script>

<script lang="ts">
	import { Button, DragItems, dropList, DropListState, dropTarget, DropTargetState, Icon, ListItem, Surface, Text } from '@kontour-labs/ui';
	import { IconGripVertical, IconTrash } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const handles = $derived(values['Drag handles'] === true);
	const limit = $derived(values['Two at most in Doing'] ? 2 : undefined);

	const lanes = $state({
		'To do': [{ id: 1, title: 'Fares' }, { id: 2, title: 'Stops' }, { id: 3, title: 'Signage' }],
		Doing: [{ id: 4, title: 'Maps' }],
	} as Record<string, Task[]>);
	let binned = $state<Task[]>([]);
	let last = $state('');
	const full = (title: string, tasks: Task[]) => title === 'Doing' && limit !== undefined && tasks.length >= limit;

	const lists = Object.keys(lanes).map((title) => {
		const list: DropListState<Task> = new DropListState({
			type: taskType,
			items: () => lanes[title]!,
			key: (task) => task.id,
			label: title,
			itemLabel: (task) => task.title,
			onDrop({ payload, index, fromIndex, fromList }) {
				lanes[lists.find((each) => each.list === fromList)!.title]!.splice(fromIndex!, 1);
				lanes[title]!.splice(index, 0, payload);
				last = `Moved ${payload.title} to ${title}, ${index + 1} of ${lanes[title]!.length}`;
			},
			// A card that is here already is only moving along. One from elsewhere needs room.
			accepts: (task) => lanes[title]!.some((each) => each.id === task.id) || !full(title, lanes[title]!),
			previewShape: 'container',
		});
		return { title, list };
	});
	const bin = new DropTargetState('Bin', {
		type: taskType,
		onDrop(task: Task) {
			for (const title in lanes) lanes[title] = lanes[title]!.filter((each) => each.id !== task.id);
			binned.push(task);
			last = `Binned ${task.title}`;
		},
	});
	function putBack() {
		lanes['To do']!.push(...binned.splice(0));
		last = 'Put back';
	}
</script>

<div class="board">
	<Text textStyle="bodySmall" colour="contentMuted">
		{handles
			? 'Drag a card by its grip — within a lane, to the other, or to the bin. With a keyboard, Space on a grip picks it up.'
			: 'Hold a card, or drag it with a mouse — within a lane, to the other, or to the bin. With a keyboard, Alt and an arrow.'}
	</Text>
	<div class="lanes">
		{#each lists as { title, list } (title)}
			<Surface shape="container" containerColour="surfaceSunken" style="flex: 1; min-width: 0">
				<Text textStyle="titleSmall" class="title">
					{title === 'Doing' && limit !== undefined ? `${title} · ${lanes[title]!.length} of ${limit}` : title}
				</Text>
				<div class="lane" data-lane={title} {@attach dropList(list)}>
					<DragItems state={list}>
						{#snippet children(task, _index, drag)}
							<ListItem label={task.title} containerColour="surface">
								{#snippet trailing()}
									{#if handles}<Icon icon={IconGripVertical} {@attach drag.dragHandle} />{/if}
								{/snippet}
							</ListItem>
						{/snippet}
					</DragItems>
				</div>
			</Surface>
		{/each}
	</div>
	<div class="bin" data-status={bin.status} {@attach dropTarget(bin)}>
		<Icon icon={IconTrash} />
		<Text textStyle="bodyMedium" style="flex: 1">{binned.length ? `Bin · ${binned.length}` : 'Bin'}</Text>
		{#if binned.length}<Button variant="ghost" size="small" onclick={putBack}>Put back</Button>{/if}
	</div>
	<Text textStyle="bodySmall" colour="contentMuted" class="last">{last}</Text>
</div>

<style>
	.board {
		display: grid;
		gap: var(--k-spacing-sm);
		width: min(560px, 100%);
	}
	.lanes {
		display: flex;
		gap: var(--k-spacing-sm);
	}
	.lanes :global(.title) {
		display: block;
		padding: var(--k-spacing-sm) var(--k-spacing-sm) 0 var(--k-spacing-md);
	}
	.lane {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		height: 232px;
		padding: var(--k-spacing-xs);
		overflow: hidden auto;
	}
	.bin {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		min-height: 48px;
		padding-inline: var(--k-spacing-md);
		border: var(--k-sizing-border-width) solid var(--k-colour-outline);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background: var(--k-colour-surface);
	}
	.bin[data-status='available'] {
		background: var(--k-colour-surface-sunken);
	}
	.bin[data-status='over'] {
		background: var(--k-colour-danger-container);
	}
</style>
