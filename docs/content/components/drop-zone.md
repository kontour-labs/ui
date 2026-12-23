# `DropZone`

A place to put things down: a bin, an upload area, the end of a column. It is a
[drop target](../drag-and-drop.md) that shows where a drag stands with it. It is
laid out as an [`EmptyState`](empty-state.md) is, with an icon, a title, a line on
what happens, and an action.

<!--sample:DropZoneArchive-->
```kotlin
val tasks = remember { mutableStateListOf(Task(1, "Timetable"), Task(2, "Fares")) }
val archived = remember { mutableStateListOf<Task>() }

// A drop target, drawn: dashed at rest, the accent while a task is
// carried, its ground once one is over it.
val archive = rememberDropTargetState(TaskType, label = "Archive", onDrop = { task ->
    tasks.remove(task)
    archived.add(task)
})
Column {
    for (task in tasks) {
        Card(Modifier.dragSource(TaskType, task, label = task.title)) { Text(task.title) }
    }
    DropZone(archive) {
        leading { +Tabler.Outline.Archive }
        +"Archive"
        message { +"Drop a task here to put it away." }
    }
}
```

<!--sample:DropZoneArchive-->
```svelte
<script lang="ts">
	import { Card, dragSource, DropTargetState, DropZone, Text } from '@kontour-labs/ui';
	import { IconArchive } from '@tabler/icons-svelte-runes';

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
```



**It shows four things**, from the target's `status`:

| Status | What it looks like |
|---|---|
| `Idle` | A dashed edge, and no ground of its own. |
| `Available` | Something it would take is being carried elsewhere: the dashed edge turns the accent. |
| `Over` | That thing is over it and would be taken: a solid accent edge on the accent's ground. |
| `Refused` | The thing is over it, but is turned away: the same in the danger colour. |

What turns a thing away is the state's `accepts`. When it is let go, the thing goes
home. A `dropList` that refuses makes no room for it either: a full column's items
stay where they are. A drag from outside the app that the zone does not take leaves it
idle.

Disabled, it takes nothing and is drawn as a disabled control is.

<!--compose-->
**The state decides what it takes.** Make one with `rememberDropTargetState`, as for
any other target. It holds the type it takes, what it is called, what to do with a
drop, and what it turns away.
<!--/compose-->

<!--svelte-->
**The state decides what it takes.** In Svelte, make a `DropTargetState` with what the
zone is called, the type it takes, what to do with a drop, and what it turns away.
<!--/svelte-->

## Files from outside the app

<!--compose-->
For an upload area, make the state with the overload that takes no in-app type.
It takes files and text dragged in from the desktop, another window, or the
Files app, and nothing carried within the app:
<!--/compose-->

<!--svelte-->
In Svelte, give the state an `ExternalDrops` as its `external`, and no `type`. It takes
files dragged in from the desktop, another window, or the Files app, and nothing carried
within the app:
<!--/svelte-->

<!--sample:DropZoneUpload-->
```kotlin
val types = FileTypes.of(".pdf", ".csv")

// Files from outside the app only: no in-app type, so nothing in the app
// can be carried here.
val upload = rememberDropTargetState(
    label = "Timetables",
    external = ExternalDrops.files(types) { files, _ -> attach(files) },
)
// Nobody drags with a screen reader or a keyboard, so the zone has a
// button that does the same thing.
val picker = rememberFilePicker(attach)
DropZone(upload) {
    leading { +Tabler.Outline.FileUpload }
    +"Drop timetables here"
    message { +"PDF or CSV" }
    action { Button(onClick = { picker.launch(types, multiple = true) }) { +"Choose files" } }
}
```

<!--sample:DropZoneUpload-->
```svelte
<script lang="ts">
	import { Button, DropTargetState, DropZone, ExternalDrops, FilePicker, FileTypes } from '@kontour-labs/ui';
	import { IconFileUpload } from '@tabler/icons-svelte-runes';

	const types = FileTypes.of('.pdf', '.csv');

	const upload = new DropTargetState('Timetables', {
		external: ExternalDrops.files((files) => attach(files), { types }),
	});
	// Nobody drags with a screen reader or a keyboard, so the zone has a
	// button that does the same thing.
	const picker = new FilePicker(attach);
</script>

<DropZone state={upload} leading={IconFileUpload} title="Drop timetables here" message="PDF or CSV">
	{#snippet action()}
		<Button onclick={() => picker.launch(types, true)}>Choose files</Button>
	{/snippet}
</DropZone>
```

**Always pair it with a picker.** Nobody drags with a screen reader or a keyboard,
and on a phone there is usually nothing to drag from. The action is where the same
files come in another way.

A drag from outside the app can happen on the desktop, in a browser, and on an iPad
or Android tablet with another app beside yours. The [drag and drop
guide](../drag-and-drop.md) has what each platform reports while a drag is under
way.

---

## Accessibility

The zone is part of the page, not an announcement. Its words are read where they
are, and nothing is said when it appears. A zone that takes files from outside the
app cannot be reached without dragging, so it needs its picker.

<!--compose-->
A drop zone that takes things carried within the app is reached from the thing to
be moved: "Move to Archive" is among its actions, from its target's label, and the
move is announced as any other is.
<!--/compose-->

<!--svelte-->
In Svelte a drop zone that takes things carried within the app is reached from the thing
to be moved: after it is a button a screen reader finds, "Move to Archive" and the
thing's name, from the zone's label. The move is announced as any other is.
<!--/svelte-->

The status is not colour alone: the edge goes from dashed to solid as a thing comes
over it, and a refused thing goes home when let go. At rest the edge is an outlined
field's colour. At high contrast it is drawn at the strong width in every state.

Reduced motion changes nothing. Nothing in a drop zone moves, and its colours still
fade between states over the theme's fast duration, since a fade is not movement.
