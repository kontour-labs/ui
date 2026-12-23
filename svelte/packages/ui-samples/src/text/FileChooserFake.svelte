<script lang="ts">
	import { PickedFile, provideFileChooser } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte'; // not shown
	let { children }: { children: Snippet } = $props(); // not shown

	const timetable = new PickedFile({
		name: 'timetable.pdf',
		size: 2_400_000,
		mimeType: 'application/pdf',
		read: async () => new Uint8Array(),
	});
	provideFileChooser(() => ({
		choose: (_types, _multiple, onResult) => onResult([timetable]),
	}));
</script>
<!-- not shown -->
{@render children()}<!-- not shown -->
