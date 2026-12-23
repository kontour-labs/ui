<script lang="ts">
	import { DocumentTabs, Surface, Text } from '@kontour-labs/ui';

	// Open documents as tabs: closed by their ×, opened by the "+", dragged
	// into another order, and the open one joined to its page below.
	const first = [
		{ id: 1, title: 'Timetable' },
		{ id: 2, title: 'Fares' },
		{ id: 3, title: 'Route map' },
	];
	let papers = $state.raw(first);
	let open = $state.raw<(typeof first)[number] | undefined>(first[0]);
	let next = 4;
</script>

<DocumentTabs
	aria-label="Open documents"
	items={papers}
	key={(paper) => String(paper.id)}
	itemLabel={(paper) => paper.title}
	bind:value={open}
	onDrop={({ payload, index }) => (papers = papers.filter((paper) => paper !== payload).toSpliced(index, 0, payload))}
	onClose={(closing) => {
		papers = papers.filter((paper) => paper !== closing);
		if (open === closing) open = papers.at(-1);
	}}
	onAdd={() => {
		open = { id: next++, title: 'Untitled' };
		papers = [...papers, open];
	}}
	panelId={() => 'paper'}
/>
<Surface id="paper" role="tabpanel" aria-label={open?.title ?? 'Nothing open'} tabindex={0} style="height: 160px">
	<Text>{open?.title ?? 'Nothing open'}</Text>
</Surface>
