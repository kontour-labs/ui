<script lang="ts">
	import EventChip from './EventChip.svelte';
	import type { WeekPlacement } from './week-packing.ts';

	interface Props {
		placement: WeekPlacement;
		days: number;
		/** How far down its row its first line is, in CSS. */
		slot?: string;
		reachable?: boolean;
		/** How far its title has gone along it, as the pages slide. */
		run?: number;
	}
	let { placement, days, slot = '0px', reachable, run = 0 }: Props = $props();
	const item = $derived(placement.item);
</script>

<!-- An event on its line, across the days of a row that it is on. -->
<EventChip
	class="k-event-piece"
	at={item.at}
	presentation={item.bar ? 'bar' : 'line'}
	cutStart={item.continuesBefore}
	cutEnd={item.continuesAfter}
	{reachable}
	data-line={placement.row}
	style="--_from: {item.from / days}; --_across: {(item.to - item.from + 1) / days}; top: calc({slot} + {placement.row} * var(--_event) + var(--_gap) / 2);{run ? ` --_run: ${run};` : ''}"
/>
