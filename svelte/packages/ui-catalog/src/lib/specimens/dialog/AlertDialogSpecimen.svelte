<script lang="ts">
	import { AlertDialog } from '@kontour-labs/ui';
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, disabled: _, ...rest }: SpecimenProps = $props();
</script>

<DemoWindow {...rest} height={340}>
	<AlertDialog
		visible
		title="Remove this favourite?"
		message="Perth Underground will be taken off your home screen."
		confirmLabel="Remove"
		onConfirm={() => onactivate?.()}
		onDismissRequest={() => {}}
		destructive
	/>
</DemoWindow>
