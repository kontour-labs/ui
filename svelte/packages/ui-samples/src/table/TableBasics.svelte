<script lang="ts">
	import { Table, type TableSort } from '@kontour-labs/ui';
	import { openService, services } from '../stand-ins.ts'; // not shown

	let sort = $state<TableSort | null>(null);
	// The table says what the reader asked for; the caller does the sorting.
	const rows = $derived.by(() => {
		const by = sort?.column === 'Route' ? 'route' : 'time';
		const turn = sort?.direction === 'descending' ? -1 : 1;
		return services.toSorted((a, b) => (a[by] < b[by] ? -turn : a[by] > b[by] ? turn : 0));
	});
</script>

<Table
	aria-label="Departures"
	items={rows}
	columns={[
		{ title: 'Route', width: 72, text: (it) => it.route },
		{ title: 'Destination', weight: 1, text: (it) => it.destination },
		{ title: 'Departs', align: 'end', text: (it) => it.time },
	]}
	stickyColumns={1}
	striped
	{sort}
	onSortChange={(next) => (sort = next)}
	onRowClick={(it) => openService(it)}
	style="height: 240px"
/>
