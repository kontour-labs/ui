<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Lines', ['none', 'rows', 'grid'], 'rows'),
		choice('Selection', ['none', 'single', 'multiple']),
		flag('Striped', true),
		flag('Outlined'),
		flag('Pin route', true),
		flag('Narrow pinned on scroll'),
		flag('Footer', true),
		choice('Rows', ['open', 'link', 'still']),
		flag('Button in each row'),
		flag('Disabled'),
	];

	const destinations = [
		'Elizabeth Quay', 'Fremantle', 'Joondalup', 'Midland', 'Armadale', 'Mandurah', 'Perth Airport', 'Ellenbrook', 'Scarborough Beach', 'Cannington',
	];
	const departures = Array.from({ length: 40 }, (_, index) => ({
		id: index,
		route: ['950', 'T1', '103', 'Y', '86', '30', 'FRM', 'MAN'][index % 8]!,
		destination: destinations[(index * 7) % destinations.length]!,
		platform: 1 + ((index * 5) % 9),
		departs: `${8 + Math.floor(index / 6)}:${String((index * 10) % 60).padStart(2, '0')}`,
		fare: 330 + (index % 4) * 145,
	}));
	type Departure = (typeof departures)[number];

	const orders: Record<string, (a: Departure, b: Departure) => number> = {
		Route: (a, b) => (a.route < b.route ? -1 : a.route > b.route ? 1 : 0),
		Destination: (a, b) => (a.destination < b.destination ? -1 : a.destination > b.destination ? 1 : 0),
		Platform: (a, b) => a.platform - b.platform,
		Fare: (a, b) => a.fare - b.fare,
	};
	const dollars = (cents: number) => `$${(cents / 100).toFixed(2)}`;
</script>

<script lang="ts">
	import { Button, Table, type TableLines, type TableSelection, type TableSort } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let sort = $state<TableSort | null>(null);
	let selected = $state.raw(new Set<number>());
	let opened = $state('');

	// Sorting is the caller's: the table says what was asked for, and this puts the rows in that order.
	const rows = $derived.by(() => {
		const by = sort && orders[sort.column];
		return by ? departures.toSorted((a, b) => (sort?.direction === 'descending' ? by(b, a) : by(a, b))) : departures;
	});
	const total = $derived(dollars(rows.reduce((sum, row) => sum + row.fare, 0)));
</script>

{#snippet remind(it: Departure)}
	<Button size="small" variant="secondary" aria-label="Remind me of the {it.departs}" onclick={() => (opened = `Will remind you of the ${it.departs}`)}>Remind</Button>
{/snippet}

<div style="display: grid; gap: var(--k-spacing-sm); width: 100%">
	<Table
		aria-label="Departures"
		items={rows}
		key={(it) => it.id}
		columns={[
			{ title: 'Route', width: 72, text: (it) => it.route },
			{ title: 'Destination', weight: 1, minWidth: 160, text: (it) => it.destination },
			{ title: 'Platform', numeric: true, text: (it) => it.platform },
			{ title: 'Departs', numeric: true, sortable: false, text: (it) => it.departs, footer: values['Footer'] ? `${rows.length} services` : undefined },
			{ title: 'Fare', numeric: true, text: (it) => dollars(it.fare), footer: values['Footer'] ? total : undefined },
			...(values['Button in each row'] ? [{ title: 'Reminder', sortable: false, cell: remind }] : []),
		]}
		disabled={values['Disabled'] === true}
		stickyColumns={values['Pin route'] ? 1 : 0}
		narrowStickyColumns={values['Narrow pinned on scroll'] === true}
		striped={values['Striped'] === true}
		lines={values['Lines'] as TableLines}
		outlined={values['Outlined'] === true}
		{sort}
		onSortChange={(next) => (sort = next)}
		selection={values['Selection'] as TableSelection}
		bind:selected
		rowHref={values['Rows'] === 'link' ? (it) => `#service-${it.id}` : undefined}
		onRowClick={values['Rows'] === 'still' ? undefined : (it) => (opened = `Opened the ${it.departs} to ${it.destination}`)}
		style="height: 320px"
	/>
	<output>{opened}</output>
</div>
