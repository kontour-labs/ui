<script lang="ts">
	import { Button, DropTargetState, DropZone, ExternalDrops, FilePicker, FileTypes } from '@kontour-labs/ui';
	import { IconFileUpload } from '@tabler/icons-svelte-runes';
	import { attach } from './stand-ins.ts'; // not shown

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
