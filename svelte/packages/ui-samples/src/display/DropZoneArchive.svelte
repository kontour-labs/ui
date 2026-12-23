<script lang="ts">
	import { Card, dragSource, DropTargetState, DropZone, Text } from '@kontour-labs/ui';
	import { IconArchive } from '@tabler/icons-svelte-runes';
	import { taskType, type Task } from './stand-ins.ts'; // not shown

	let tasks = $state<Task[]>([{ id: 1, title: 'Timetable' }, { id: 2, title: 'Fares' }]);
	let archived = $state<Task[]>([]);

	// A drop target, drawn: dashed at rest, the accent while a task is
	// carried, its ground once one is over it.
	const archive = new DropTargetState('Archive', {
		type: taskType,
		onDrop(task) {
			tasks = tasks.filter((each) => each.id !== task.id);
			archived.push(task);
		},
	});
</script>

{#each tasks as task (task.id)}
	<Card {@attach dragSource({ type: taskType, payload: task, label: task.title })}>
		<Text>{task.title}</Text>
	</Card>
{/each}
<DropZone state={archive} leading={IconArchive} title="Archive" message="Drop a task here to put it away." />
