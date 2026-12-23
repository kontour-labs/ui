<script lang="ts">
	import { DragItems, dropList, DropListState, Icon, ListItem } from '@kontour-labs/ui';
	import { IconGripVertical } from '@tabler/icons-svelte-runes';
	import { taskType, type Task } from './stand-ins.ts'; // not shown

	class Lane {
		tasks = $state<Task[]>([]);
		// One call per drop: what, where, and where it came from. The arrays
		// are yours, and nothing in them moves until this moves it.
		list: DropListState<Task>;

		constructor(title: string, tasks: Task[]) {
			this.tasks = tasks;
			this.list = new DropListState({
				type: taskType,
				items: () => this.tasks,
				key: (task) => task.id,
				label: title,
				itemLabel: (task) => task.title,
				onDrop: ({ payload, index, fromIndex, fromList }) => {
					lanes.find((lane) => lane.list === fromList)!.tasks.splice(fromIndex!, 1);
					this.tasks.splice(index, 0, payload);
				},
			});
		}
	}

	const lanes = [
		new Lane('To do', [{ id: 1, title: 'Timetable' }, { id: 2, title: 'Fares' }]),
		new Lane('Done', [{ id: 3, title: 'Maps' }]),
	];
</script>

<div style="display: flex; height: 320px">
	{#each lanes as { list } (list.label)}
		<div style="flex: 1; overflow-y: auto" {@attach dropList(list)}>
			<DragItems state={list}>
				{#snippet children(task, _index, drag)}
					<ListItem label={task.title}>
						{#snippet trailing()}<Icon icon={IconGripVertical} {@attach drag.dragHandle} />{/snippet}
					</ListItem>
				{/snippet}
			</DragItems>
		</div>
	{/each}
</div>
