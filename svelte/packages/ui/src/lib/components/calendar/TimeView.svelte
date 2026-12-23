<script lang="ts">
	import AllDayStrip from './AllDayStrip.svelte';
	import { swipesDays } from './calendar-gestures.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import CondensedDays from './CondensedDays.svelte';
	import DayHeadings from './DayHeadings.svelte';
	import DayPages from './DayPages.svelte';
	import HoursView from './HoursView.svelte';

	let { hourPixels }: { hourPixels: number } = $props();

	const scope = useCalendar('The days');
	const { given } = scope;
	/** A day alone keeps its hours, which say more about it than a list would. */
	const condensed = $derived(!given.showTimedEvents || (given.daysStyle === 'condensed' && given.state.view !== 'day'));
</script>

<!-- A day, some days or some weeks side by side, by the hour or as a list each. -->
<div class="time" data-condensed={condensed ? '' : undefined} {@attach swipesDays(scope)}>
	<div class="headings">
		<DayPages>
			{#snippet children(page)}<DayHeadings {page} />{/snippet}
		</DayPages>
	</div>
	{#if condensed}
		<CondensedDays />
	{:else}
		<AllDayStrip />
		<HoursView {hourPixels} />
	{/if}
</div>

<style>
	.time {
		flex: 1 1 auto;
		min-height: 0;
		display: grid;
		grid-template-columns: max-content minmax(0, 1fr);
		grid-template-rows: auto auto minmax(0, 1fr);
		touch-action: pan-y;
		user-select: none;
		-webkit-user-select: none;
	}
	.time[data-condensed] {
		grid-template-columns: minmax(0, 1fr);
	}
	.headings {
		grid-row: 1;
		grid-column: -2 / -1;
		min-width: 0;
	}
</style>
