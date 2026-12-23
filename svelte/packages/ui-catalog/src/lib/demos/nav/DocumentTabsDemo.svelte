<script lang="ts" module>
	import { DragType } from '@kontour-labs/ui';
	import { flag } from '../../knobs.ts';
	import type { OpenDocument } from './DocumentPane.svelte';

	export const knobs = [
		flag('Close buttons', true),
		flag('Add button', true),
		flag('Middle click closes', true),
		// Two strips side by side, which take each other's tabs: drag one down off its strip and across.
		flag('Split view'),
	];

	const documentType = new DragType<OpenDocument>('document');
</script>

<script lang="ts">
	import type { DropEvent, IconSource } from '@kontour-labs/ui';
	import { IconAlertTriangle, IconClock, IconMap, IconPin, IconTicket } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';
	import DocumentPane from './DocumentPane.svelte';

	let { values }: { values: KnobValues } = $props();
	const split = $derived(values['Split view'] === true);

	let next = 5;
	const make = (title: string, icon: IconSource): OpenDocument => ({ id: String(next++), title, icon });
	let left = $state.raw<readonly OpenDocument[]>([
		{ id: '0', title: 'Timetable', icon: IconClock },
		{ id: '1', title: 'Fares', icon: IconTicket },
		{ id: '2', title: 'Route map', icon: IconMap },
		{ id: '3', title: 'Service alerts', icon: IconAlertTriangle },
	]);
	let right = $state.raw<readonly OpenDocument[]>([{ id: '4', title: 'Stops near you', icon: IconPin }]);

	/** Out of whichever pane it was in, and into this one. */
	function move({ payload, index }: DropEvent<OpenDocument>, into: 'left' | 'right') {
		const [fromLeft, fromRight] = [left, right].map((pane) => pane.filter((it) => it !== payload)) as [OpenDocument[], OpenDocument[]];
		left = into === 'left' ? fromLeft.toSpliced(index, 0, payload) : fromLeft;
		right = into === 'right' ? fromRight.toSpliced(index, 0, payload) : fromRight;
	}
	const shared = $derived({
		type: documentType,
		closes: values['Close buttons'] === true,
		adds: values['Add button'] === true,
		middleClick: values['Middle click closes'] === true,
		split,
		make,
	});
</script>

<div class="demo">
	<DocumentPane {...shared} label={split ? 'Left pane' : 'Open documents'} page="document" bind:documents={left} onDrop={(drop) => move(drop, 'left')} />
	{#if split}
		<DocumentPane {...shared} label="Right pane" page="document-right" bind:documents={right} onDrop={(drop) => move(drop, 'right')} />
	{/if}
</div>

<style>
	.demo {
		display: flex;
		gap: var(--k-spacing-md);
		width: 100%;
	}
</style>
