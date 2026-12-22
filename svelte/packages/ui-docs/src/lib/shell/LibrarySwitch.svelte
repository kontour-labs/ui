<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';
	import type { Library } from '#content/types.ts';
	import { useSettings } from '#lib/settings.svelte.ts';

	let { class: className }: { class?: string } = $props();
	const settings = useSettings();
	const names: Record<Library, string> = { compose: 'Compose', svelte: 'Svelte' };
</script>

<SegmentedControl
	class={className}
	style="flex: none; inline-size: 200px"
	aria-label="Library"
	options={['compose', 'svelte'] as const}
	optionLabel={(library) => names[library]}
	bind:value={() => settings.library, (library) => settings.choose({ library })}
/>
