<script lang="ts">
	import { DropTargetState, DropZone } from '@kontour-labs/ui';
	import { IconFileUpload } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
	const timetables = new DropTargetState('Timetables');
</script>

<DropZone
	state={timetables}
	title="Drop timetables here"
	message="PDF or CSV, up to 10 MB"
	leading={IconFileUpload}
	{disabled}
	{...rest}
	style="max-width: 260px; {style ?? ''}"
/>
