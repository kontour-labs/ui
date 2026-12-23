<script lang="ts">
	import { Button, FilePicker, FileTypes } from '@kontour-labs/ui';
	import { upload } from './stand-ins.ts'; // not shown

	const picker = new FilePicker(async (files) => {
		// Read when you are ready, not when it is picked.
		for (const file of files) await upload(file.name, await file.readBytes());
	});
</script>

<!--
	Launched straight from the press: a browser opens a picker only
	while the press that asked for it is being handled.
-->
<Button onclick={() => picker.launch(FileTypes.of('image/*'), true)}>Add photos</Button>
