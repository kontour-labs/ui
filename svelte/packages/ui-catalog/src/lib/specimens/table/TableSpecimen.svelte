<script lang="ts">
	import { Table } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();

	const rows = [
		{ route: '950', destination: 'Elizabeth Quay' },
		{ route: 'T1', destination: 'Fremantle' },
		{ route: '103', destination: 'Joondalup' },
	];
</script>

<Table
	items={rows}
	columns={[
		{ title: 'Route', width: 72, text: (it) => it.route },
		{ title: 'Destination', weight: 1, sortable: false, text: (it) => it.destination },
	]}
	stickyColumns={1}
	striped
	sort={{ column: 'Route' }}
	onSortChange={onactivate}
	{disabled}
	{...rest}
/>
