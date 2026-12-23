<script lang="ts">
	import { scrollbar } from '../list/scrollbar.ts';
	import BarPiece from './BarPiece.svelte';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import DayPages from './DayPages.svelte';
	import DaysGhost from './DaysGhost.svelte';
	import { dayKeys, dayName } from './event-keys.ts';
	import { dayAt } from './day-places.ts';
	import { runOf } from './run-on.ts';
	import { dateOfDay, epochDay } from './wall-time.ts';
	import { packWeek, weekItems, type WeekPack } from './week-packing.ts';

	const scope = useCalendar('The days');
	const { given, pager, edit } = scope;

	const days = $derived(pager.days);
	const packs = $derived.by(() => {
		const { all, monthRows } = scope;
		const count = days;
		const kept = new Map<number, WeekPack>();
		return (start: number): WeekPack => {
			let pack = kept.get(start);
			if (!pack) kept.set(start, (pack = packWeek(weekItems(start, all, true, count), Infinity, count, monthRows)));
			return pack;
		};
	});
	/** As long as the longest there is, so that a page coming in is as far down as the one that is going. */
	const lines = $derived(Math.max(1, ...pager.pages.flatMap((page) => packs(page.start).placed.map((it) => it.row + 1))));
	const cursorDay = $derived(epochDay(given.state.date));
	const beside = (start: number) => pager.pages.some((it) => it.start === start);

	/** A day's empty space opens it, as a day of a month does. */
	function click(event: MouseEvent) {
		if (event.target instanceof Element && event.target.closest('[data-event]')) return;
		const day = scope.root && dayAt(scope.root, 'days', { x: event.clientX, y: event.clientY });
		if (day !== undefined) scope.openDay(dateOfDay(day));
	}
	function keydown(event: KeyboardEvent & { currentTarget: HTMLElement }) {
		if (dayKeys(scope, event)) scope.say(dayName(scope, epochDay(given.state.date)));
	}
</script>

<!-- The days with no hours: what is on each, one under another. -->
<div class="frame">
	<div class="scroller" data-scrolls data-off={given.disabled ? '' : undefined} tabindex="-1" {@attach scrollbar()}>
		<!-- The keyboard has the button in it, which says what day it is. -->
		<!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions -->
		<div class="length" onclick={click}>
			<button
				type="button"
				class="cursor"
				data-cursor
				disabled={given.disabled}
				aria-label={dayName(scope, cursorDay)}
				style:inset-inline-start="calc({(cursorDay - pager.start - pager.place) / days} * 100%)"
				style:width="{100 / days}%"
				onkeydown={keydown}
			></button>
			<DayPages days="days">
				{#snippet children(page)}
					{const pack = $derived(packs(page.start))}
					{const before = $derived(pager.moving && beside(page.start - days) ? packs(page.start - days) : undefined)}
					{const after = $derived(pager.moving && beside(page.start + days) ? packs(page.start + days) : undefined)}
					<div class="columns" style:--_days={days} style:height="calc({lines + 1} * var(--_event) + var(--_top))"></div>
					{#each pack.placed as placement (placement.item.at.event.id)}
						<BarPiece
							{placement}
							{days}
							slot="var(--_top)"
							reachable={cursorDay >= page.start + placement.item.from && cursorDay <= page.start + placement.item.to}
							run={pager.moving ? runOf(placement, days, pager.place - page.offset, before, after) : 0}
						/>
					{/each}
					{#if edit.live && page.offset === 0}<DaysGhost start={page.start} {days} rows={1} slot="var(--_top)" />{/if}
				{/snippet}
			</DayPages>
		</div>
	</div>
</div>

<style>
	.frame {
		--_event: calc(var(--_line) * 2 + var(--_pad) * 2);
		--_top: var(--k-spacing-xxs);
		position: relative;
		grid-area: 3 / 1 / auto / -1;
		box-sizing: border-box;
		height: calc(var(--_hour) * 8);
		min-height: 100%;
		max-height: 100%;
		border: var(--k-sizing-border-width) solid var(--_grid-line);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		overflow: hidden;
		overflow: clip;
	}
	.scroller {
		height: 100%;
		overflow: hidden auto;
		overscroll-behavior: contain;
		outline: 0;
	}
	.scroller[data-off] {
		overflow-y: hidden;
	}
	.length {
		position: relative;
		display: grid;
		min-height: 100%;
	}
	.length > :global(.window) {
		grid-area: 1 / 1;
	}
	/* A line where each day starts, as in the hours. */
	.columns {
		min-height: 100%;
		background: repeating-linear-gradient(
			calc(90deg * var(--k-direction, 1)),
			var(--_grid-line) 0 var(--k-sizing-border-width),
			transparent var(--k-sizing-border-width) calc(100% / var(--_days))
		);
	}
	.cursor {
		position: absolute;
		inset-block: 0;
		z-index: 4;
		margin: 0;
		border: 0;
		padding: 0;
		background: none;
		outline: 0;
		pointer-events: none;
	}
	.cursor:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}
</style>
