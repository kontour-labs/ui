<script lang="ts">
	import { HorizontalTimeline, ListDetailPaneScaffold, ListItem, NavBar, NavSearch, NavSearchState, NavSlot, Table, TextArea, TimelineItem, tooltip, type PaneFocus } from '@kontour-labs/ui';

	// What `scrollers.spec.ts` drives, and nothing anyone is shown: what in the library scrolls and is no list.
	const rows = Array.from({ length: 40 }, (_, at) => ({ id: at, name: `Row ${at}` }));
	let note = $state('');
	let focus = $state<PaneFocus>('list');
	const search = new NavSearchState();
	const columns = [
		{ title: 'Name', width: 120, text: (it: (typeof rows)[number]) => it.name, footer: '40 rows' },
		...['A', 'B', 'C', 'D'].map((title) => ({ title, width: 160, text: (it: (typeof rows)[number]) => `${title} ${it.id}` })),
	];
</script>

<div data-case="table"><Table aria-label="Rows" items={rows} key={(it) => it.id} {columns} stickyColumns={1} style="max-height: 240px" /></div>
<div data-case="short"><Table aria-label="Two" items={rows.slice(0, 2)} key={(it) => it.id} columns={columns.slice(0, 1)} style="max-height: 240px" /></div>
<div data-case="area"><TextArea bind:value={note} label="Note" maxLines={6} /></div>
<button onclick={() => (note = '')}>Clear</button>
<div data-case="timeline">
	<HorizontalTimeline>
		{#each rows.slice(0, 12) as { id, name } (id)}<TimelineItem label={name} />{/each}
	</HorizontalTimeline>
</div>
<div data-case="panes" style="height: 240px">
	<ListDetailPaneScaffold {focus} onBack={() => (focus = 'list')}>
		{#snippet list()}<button onclick={() => (focus = 'detail')}>Open</button>{#each rows as { id, name } (id)}<p>{name}</p>{/each}{/snippet}
		{#snippet detail()}{#each rows as { id, name } (id)}<p>Detail {name}</p>{/each}{/snippet}
	</ListDetailPaneScaffold>
</div>
<button {@attach tooltip('Words that go on. '.repeat(400))}>Hint</button>
<div data-case="search">
	<NavBar>
		<NavSlot weight={1}>
			<NavSearch state={search} placeholder="Search rows">
				{#snippet results()}{#each rows as { id, name } (id)}<ListItem label={name} />{/each}{/snippet}
			</NavSearch>
		</NavSlot>
	</NavBar>
</div>

<style>
	div {
		width: 360px;
		margin-block-end: 24px;
	}
	[data-case='panes'] {
		width: 100%;
	}
</style>
