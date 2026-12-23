<script lang="ts">
	import { ListItem, ReorderableItem, ReorderableState } from '@kontour-labs/ui';
	import { IconGripVertical } from '@tabler/icons-svelte-runes';
	import { untrack } from 'svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, dragging = false, ...rest }: SpecimenProps & { dragging?: boolean } = $props();
	const reorder = new ReorderableState({ onMove: () => {} });
	if (untrack(() => dragging)) reorder.start(0);
</script>

<ReorderableItem state={reorder} index={0} itemCount={3} {disabled} handleIcon={dragging ? IconGripVertical : undefined} {...rest}>
	<ListItem label="Perth Underground" position="first" />
</ReorderableItem>
