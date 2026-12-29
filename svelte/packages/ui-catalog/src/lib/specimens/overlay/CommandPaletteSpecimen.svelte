<script lang="ts">
	import { CommandPalette } from '@kontour-labs/ui';
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, disabled: _, ...rest }: SpecimenProps = $props();
	const nothing = () => {};
</script>

<DemoWindow {...rest} height={320}>
	<CommandPalette
		visible
		onDismissRequest={nothing}
		commands={[
			{ id: 'plan', label: 'Plan a trip', onAction: () => onactivate?.(), shortcut: '⌘T', group: 'Trips' },
			{ id: 'saved', label: 'Saved trips', onAction: nothing, group: 'Trips' },
			{ id: 'nearby', label: 'Nearby stops', onAction: nothing, group: 'Stops' },
			{ id: 'alerts', label: 'Service alerts', onAction: nothing, shortcut: '⌘A', group: 'Stops' },
		]}
		maxHeight={288}
		topInset="var(--k-spacing-md)"
	/>
</DemoWindow>
