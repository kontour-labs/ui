<script lang="ts">
	import { Card, dragSource, dropTarget, DropTargetState, Icon, Text } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
	import { taskType, type Task } from './stand-ins.ts'; // not shown

	let tasks = $state<Task[]>([{ id: 1, title: 'Timetable' }, { id: 2, title: 'Fares' }]);

	// Anything can be carried, and anything can take it: a card here, a bin
	// there, and the type between them.
	const bin = new DropTargetState('Bin', {
		type: taskType,
		onDrop: (task) => (tasks = tasks.filter((each) => each.id !== task.id)),
	});
</script>

<div style="display: flex; gap: var(--k-spacing-sm)">
	{#each tasks as task (task.id)}
		<Card {@attach dragSource({ type: taskType, payload: task, label: task.title })}>
			<Text>{task.title}</Text>
		</Card>
	{/each}
	<div {@attach dropTarget(bin)}>
		<!-- Its status says when something it would take is over it. -->
		<Icon icon={IconTrash} aria-label={bin.label} tint={bin.status === 'over' ? 'danger.solid' : undefined} />
	</div>
</div>
