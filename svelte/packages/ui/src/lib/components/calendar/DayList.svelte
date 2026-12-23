<script lang="ts" module>
	/** A day's list, and the "+N" it is opened from. */
	export interface DayListing {
		readonly day: number;
		readonly from: DOMRect;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import Popover from '../../overlay/Popover.svelte';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import DayListRows from './DayListRows.svelte';
	import { dateOfDay } from './wall-time.ts';

	let { listing, onclose }: { listing: DayListing | undefined; onclose: () => void } = $props();

	const scope = useCalendar("A day's list");
	const { edit, given } = scope;
	/** Kept as it goes, since it fades out from where it was. */
	let last = $state.raw<DayListing>();
	$effect.pre(() => {
		if (listing) last = listing;
	});

	/** Taken out of the list and over the month: the list is out of the way, and still there, since the pointer is its own. */
	const handing = $derived(listing !== undefined && edit.live && edit.pointer !== undefined && edit.travelled);
	let handed = false;
	$effect(() => {
		if (handing) handed = true;
		else if (handed) {
			handed = false;
			untrack(onclose);
		}
	});
</script>

<!-- Every event of a day, in a panel that points at the "+N" that stood for them. -->
<div class="anchor" style:left="{last?.from.x ?? 0}px" style:top="{last?.from.y ?? 0}px" style:width="{last?.from.width ?? 0}px" style:height="{last?.from.height ?? 0}px">
	<Popover visible={listing !== undefined} onDismissRequest={onclose} title={last && given.formats.date(dateOfDay(last.day), 'long')} class={handing ? 'k-event-handing' : undefined}>
		{#if last}<DayListRows {scope} day={last.day} />{/if}
	</Popover>
</div>

<style>
	.anchor {
		position: absolute;
		pointer-events: none;
	}
	:global(.k-event-handing) {
		visibility: hidden;
	}
</style>
