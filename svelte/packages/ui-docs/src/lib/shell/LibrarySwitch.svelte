<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';
	import type { Library } from '#content/types.ts';
	import { useSettings } from '#lib/settings.svelte.ts';

	let { class: className }: { class?: string } = $props();
	const settings = useSettings();
	const names: Record<Library, string> = { compose: 'Compose', svelte: 'Svelte' };
</script>

<SegmentedControl
	class={['switch', className]}
	aria-label="Library"
	options={['compose', 'svelte'] as const}
	optionLabel={(library) => names[library]}
	bind:value={() => settings.library, (library) => settings.choose({ library })}
/>

<style>
	:global(.switch) {
		flex: none;
		width: 200px;
	}
</style>
