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
			{ id: 'plan', label: 'Plan a trip', onAction: () => onactivate?.(), shortcut: '⌘T' },
			{ id: 'saved', label: 'Saved trips', onAction: nothing },
			{ id: 'nearby', label: 'Nearby stops', onAction: nothing },
			{ id: 'alerts', label: 'Service alerts', onAction: nothing, shortcut: '⌘A' },
		]}
		maxHeight={288}
		topInset="var(--k-spacing-md)"
	/>
</DemoWindow>
