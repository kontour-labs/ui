<script lang="ts">
	import { DocumentTabs, MenuItem } from '@kontour-labs/ui';

	const first = [
		{ id: 1, title: 'Timetable' },
		{ id: 2, title: 'Fares' },
		{ id: 3, title: 'Route map' },
	];
	type Paper = (typeof first)[number];
	let papers = $state.raw(first);
	let closed = $state.raw<Paper[]>([]);
	let open = $state.raw<Paper | undefined>(first[0]);
	let next = 4;

	function close(...closing: Paper[]) {
		papers = papers.filter((paper) => !closing.includes(paper));
		closed = [...closed, ...closing];
		if (open && closing.includes(open)) open = papers.at(-1);
	}
	function add(paper: Paper) {
		papers = [...papers, paper];
		open = paper;
	}
</script>

<!-- A right click on a tab, or a finger held still on it, opens its menu with
     that tab; the "+" has one of its own. A row closes the menu as it runs. A
     middle click still closes a tab: `closeOnMiddleClick={false}` leaves the
     button to the app. -->
<DocumentTabs
	aria-label="Open documents"
	items={papers}
	key={(paper) => String(paper.id)}
	itemLabel={(paper) => paper.title}
	bind:value={open}
	onDrop={({ payload, index }) => (papers = papers.filter((paper) => paper !== payload).toSpliced(index, 0, payload))}
	onClose={(paper) => close(paper)}
	onAdd={() => add({ id: next++, title: 'Untitled' })}
>
	{#snippet tabMenu(paper)}
		<MenuItem
			label="Close others"
			disabled={papers.length < 2}
			onclick={() => {
				close(...papers.filter((other) => other !== paper));
				open = paper;
			}}
		/>
	{/snippet}
	{#snippet addMenu()}
		<MenuItem
			label="Reopen closed tab"
			disabled={closed.length === 0}
			onclick={() => {
				const last = closed.at(-1);
				closed = closed.slice(0, -1);
				if (last) add(last);
			}}
		/>
	{/snippet}
</DocumentTabs>
