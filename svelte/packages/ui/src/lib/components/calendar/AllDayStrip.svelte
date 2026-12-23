<script lang="ts">
	import BarPiece from './BarPiece.svelte';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import DayPages from './DayPages.svelte';
	import DaysGhost from './DaysGhost.svelte';
	import MoreChip from './MoreChip.svelte';
	import { runOf } from './run-on.ts';
	import { dateOfDay } from './wall-time.ts';
	import { packWeek, weekItems, type WeekPack } from './week-packing.ts';

	/** As many lines as there are before a day says how many more it has. */
	const most = 3;

	const scope = useCalendar('What takes the whole day');
	const { given, pager, edit } = scope;

	const days = $derived(pager.days);
	const packs = $derived.by(() => {
		const { all, stripRows } = scope;
		const count = days;
		const kept = new Map<number, WeekPack>();
		return (start: number): WeekPack => {
			let pack = kept.get(start);
			if (!pack) kept.set(start, (pack = packWeek(weekItems(start, all, false, count), most, count, stripRows)));
			return pack;
		};
	});
	const carrying = $derived(edit.live && edit.byDays);
	/** A bar carried to days it wasn't on has a line of its own there, to be seen in. */
	const visited = (start: number) =>
		carrying && edit.first < start + days && edit.last >= start && !packs(start).placed.some((it) => it.item.at.event.id === edit.at?.event.id);
	const lines = (start: number): number => {
		const pack = packs(start);
		return Math.max(0, ...pack.placed.map((it) => it.row + 1)) + (pack.more.some(Boolean) ? 1 : 0) + (visited(start) ? 1 : 0);
	};
	/** As tall as each page's share of the screen makes it. */
	const height = $derived.by(() => {
		const here = lines(pager.start);
		const { place } = pager;
		if (!pager.moving || !place) return here;
		const beside = pager.pages.find((it) => Math.sign(it.offset) === Math.sign(place));
		return here + ((beside ? lines(beside.start) : here) - here) * Math.min(Math.abs(place) / days, 1);
	});
	const shown = $derived(carrying || pager.pages.some((it) => lines(it.start) > 0));
	const beside = (start: number) => pager.pages.some((it) => it.start === start);
</script>

<!-- What takes the whole day, or days, above the hours: bars across them. -->
{#if shown}
	<div class="strip" style:height="calc({height} * var(--_event))">
		<DayPages days="days">
			{#snippet children(page)}
				{const pack = $derived(packs(page.start))}
				{const before = $derived(pager.moving && beside(page.start - days) ? packs(page.start - days) : undefined)}
				{const after = $derived(pager.moving && beside(page.start + days) ? packs(page.start + days) : undefined)}
				{#each pack.placed as placement (placement.item.at.event.id)}
					<BarPiece {placement} {days} run={pager.moving ? runOf(placement, days, pager.place - page.offset, before, after) : 0} />
				{/each}
				{#each pack.more as more, column (column)}
					{#if more}
						<MoreChip
							class="k-event-piece"
							count={more}
							style="--_from: {column / days}; --_across: {1 / days}; top: calc({pack.shownRows[column]} * var(--_event) + var(--_gap) / 2)"
							onclick={() => given.state.show(dateOfDay(page.start + column), 'day')}
						/>
					{/if}
				{/each}
				{#if carrying && page.offset === 0}
					<DaysGhost start={page.start} {days} rows={1} line={visited(page.start) ? lines(page.start) - 1 : undefined} />
				{/if}
			{/snippet}
		</DayPages>
	</div>
{/if}

<style>
	.strip {
		--_event: var(--_item);
		grid-row: 2;
		grid-column: 2;
		min-width: 0;
	}
	.strip > :global(*) {
		height: 100%;
	}
</style>
