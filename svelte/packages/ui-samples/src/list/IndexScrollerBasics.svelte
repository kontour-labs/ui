<script lang="ts">
	import { IndexAlphabet, indexedBy, IndexScroller, ListItem, ListSection, useTheme } from '@kontour-labs/ui';
	import type { Stop } from './stand-ins.ts'; // not shown

	let { stops }: { stops: Stop[] } = $props();
	const theme = useTheme();
	const alphabet = $derived(IndexAlphabet.forLocale(theme.locale));
	// Grouped under the reader's alphabet, with where each group starts in
	// the list: one heading and its rows.
	const indexed = $derived(indexedBy(stops, alphabet, theme.formats, (stop) => stop.name));
	let list = $state<HTMLElement>();
</script>

<div style="position: relative; height: 100%">
	<!-- Room at the end for the letters, so no row runs under them. -->
	<div bind:this={list} style="height: 100%; overflow-y: auto; padding-inline-end: 20px">
		{#each indexed.groups as group (group.label)}
			<ListSection title={group.label}>
				{#each group.items as stop (stop.name)}<ListItem label={stop.name} />{/each}
			</ListSection>
		{/each}
	</div>
	<IndexScroller {list} sections={indexed.sections} {alphabet} />
</div>
