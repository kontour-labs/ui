<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Button', true), flag('Disabled')];
</script>

<script lang="ts">
	import { Button, DropTargetState, DropZone, ExternalDrops, FilePicker, FileTypes, type PickedFile } from '@kontour-labs/ui';
	import { IconFileUpload } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const types = FileTypes.of('application/pdf', 'text/csv');
	let files = $state<PickedFile[]>([]);
	const add = (more: PickedFile[]) => (files = [...files, ...more]);
	const timetables = new DropTargetState('Timetables', { external: ExternalDrops.files(add, { types }) });
	const picker = new FilePicker(add);
</script>

<DropZone
	state={timetables}
	title="Drop timetables here"
	message={files.length ? files.map((it) => it.name).join(', ') : 'PDF or CSV, up to 10 MB'}
	leading={IconFileUpload}
	action={values['Button'] ? choose : undefined}
	disabled={values['Disabled'] === true}
	style="max-width: 420px"
/>

{#snippet choose()}
	<Button variant="secondary" size="small" disabled={values['Disabled'] === true} onclick={() => picker.launch(types, true)}>
		Choose files
	</Button>
{/snippet}
