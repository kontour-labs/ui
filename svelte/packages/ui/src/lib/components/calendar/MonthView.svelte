<script lang="ts">
	import { onDestroy, tick, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { dayOfWeek } from '../../locale/date-maths.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import DayList, { type DayListing } from './DayList.svelte';
	import DaysGhost from './DaysGhost.svelte';
	import { dayKeys, dayName } from './event-keys.ts';
	import { periodTitle } from './event-words.ts';
	import { dominantMonth, eventHeight, fewestWeeks, linesIn, mostWeeksIn, rowHeight, weekForMonth, weeksInView, zoomAnchor, type MonthSizes } from './month-maths.ts';
	import { zooms } from './month-zoom.ts';
	import MonthWeek from './MonthWeek.svelte';
	import { RowScroll } from './row-scroll.svelte.ts';
	import { dateOfDay, daysPerWeek, epochDay } from './wall-time.ts';

	/** How many events a day is drawn with before there is a script to measure how many fit. */
	const guess = 3;
	/** How long after something carried has been put down the weeks come to rest on one. */
	const settleAfter = 150;

	const scope = useCalendar('The month');
	const { given, edit } = scope;
	const { state: calendar } = given;

	// Three centuries of weeks, as the date pickers have: a browser has a limit to how long an element is.
	const origin = $derived(calendar.periods.weekOf(epochDay({ year: 1900, month: 1, day: 1 })));
	const count = untrack(() => calendar.periods.weekOf(epochDay({ year: 2199, month: 12, day: 31 })) - origin + 1);
	const rowOf = (day: number) => calendar.periods.weekOf(day) - origin;
	const startOf = (row: number) => calendar.periods.startOfWeek(row + origin);

	let sizes = $state.raw<MonthSizes>();
	const mostWeeks = $derived(sizes ? mostWeeksIn(sizes) : weeksInView);
	const weeks = $derived(Math.min(Math.max(calendar.monthRows, fewestWeeks), mostWeeks));
	const tall = $derived(sizes && eventHeight(sizes, weeks, mostWeeks));
	const most = $derived(sizes && tall ? Math.max(0, Math.floor((rowHeight(sizes, weeks) - sizes.date) / tall + 0.001)) : guess);

	/** The month that a scroll, or a movement here, has already had the calendar be about. */
	let heard = untrack(() => calendar.periods.indexOf(calendar.date, 'month'));
	const rows = untrack(
		() =>
			new RowScroll({
				count,
				opening: Math.min(Math.max(weekForMonth(calendar.periods, calendar.date, weeksInView) - origin, 0), count - weeksInView),
				inView: weeksInView,
				beyond: 4,
				far: 26,
				seen: (place, going) => untrack(() => seen(place, going)),
			}),
	);
	const drawn = $derived.by(() => rows.drawn([rowOf(epochDay(calendar.date)), focused === undefined ? undefined : rowOf(focused)]));
	const base = $derived(rows.live ? 0 : rows.opening);
	let focused = $state<number>();
	let scroller: HTMLElement;

	function seen(place: number, going: boolean) {
		if (!rows.bridged) calendar.showsWeeks(startOf(Math.floor(place + 0.01)), startOf(Math.ceil(place + rows.inView - 0.01)) - 1);
		if (going) return;
		const month = dominantMonth(calendar.periods, place + origin, rows.inView, heard);
		if (month === heard) return;
		heard = month;
		const { year, month: named } = calendar.periods.startOf(month, 'month');
		const last = new Date(Date.UTC(year, named, 0)).getUTCDate();
		calendar.scrolledTo({ year, month: named, day: Math.min(calendar.date.day, last) });
	}

	$effect.pre(() => {
		const { date } = calendar;
		void calendar.todayRequest;
		untrack(() => {
			if (date === calendar.scrolledDate) return;
			const month = calendar.periods.indexOf(date, 'month');
			const cuts = scope.motion.reduceMotion;
			if (month !== heard) {
				heard = month;
				void rows.go(weekForMonth(calendar.periods, date, Math.floor(rows.inView + 0.01)) - origin, cuts);
			} else rows.reveal(rowOf(epochDay(date)), cuts);
		});
	});

	const measures: Attachment<HTMLElement> = (element) =>
		untrack(() => {
			const probe = (name: string) => element.querySelector(`[data-probe="${name}"]`)!.getBoundingClientRect().height;
			return rows.attach(element, () => {
				// The room there is, and not what the weeks have been cut to.
				const viewport = Math.floor(element.parentElement!.parentElement!.clientHeight);
				sizes = { viewport, date: probe('date'), line: probe('line'), pad: probe('pad') };
				const least = mostWeeksIn(sizes);
				return rowHeight(sizes, Math.min(Math.max(calendar.monthRows, fewestWeeks), least));
			});
		});

	// Zoom.

	let zooming = $state(false);
	function zoomTo(next: number, from: number, to: number = from) {
		if (!sizes || !rows.row) return;
		const held = Math.min(Math.max(next, fewestWeeks), mostWeeks);
		const row = rowHeight(sizes, held);
		const top = zoomAnchor(rows.place, from, to, rows.row, row);
		calendar.zoomTo(held, mostWeeks);
		rows.resize(zooming ? sizes.viewport : Math.min(sizes.viewport, row * held), row, top);
	}
	function begin() {
		rows.settle();
		zooming = true;
		rows.free(true);
	}
	function settle(at: number) {
		zoomTo(Math.round(weeks), at);
		zooming = false;
		void rows.go(Math.round(rows.place), scope.motion.reduceMotion).then(() => {
			if (!zooming) rows.free(false);
		});
	}
	function step(by: 1 | -1, at: number) {
		begin();
		zoomTo(Math.round(weeks) + by, at);
		settle(at);
	}
	const attachZoom = zooms({
		enabled: () => !given.disabled && !edit.live,
		begin,
		pinch: (factor, at, from) => zoomTo(weeks / factor, from, at),
		settle,
		step,
	});

	// Left between two weeks by something carried, they come to rest on one.
	let carried = false;
	let resting: ReturnType<typeof setTimeout> | undefined;
	$effect(() => {
		const live = edit.live && edit.pointer !== undefined;
		untrack(() => {
			clearTimeout(resting);
			if (live) {
				carried = true;
				rows.free(true);
			} else if (carried) {
				carried = false;
				resting = setTimeout(() => void rows.go(Math.round(rows.place), scope.motion.reduceMotion).then(() => rows.free(false)), settleAfter);
			}
		});
	});
	onDestroy(() => clearTimeout(resting));

	// The keyboard.

	async function keydown(event: KeyboardEvent & { currentTarget: HTMLElement }) {
		if (!given.disabled && (event.ctrlKey || event.metaKey) && ['=', '+', '-', '_'].includes(event.key)) {
			event.preventDefault();
			const place = rowOf(epochDay(calendar.date)) - rows.place + 0.5;
			return step(event.key === '-' || event.key === '_' ? 1 : -1, place >= 0 && place <= rows.inView ? place * rows.row : rows.viewport / 2);
		}
		if (!(event.target instanceof Element) || !event.target.hasAttribute('data-day')) return;
		const activates = event.key === 'Enter' || event.key === ' ';
		// The button's own press does that.
		if (activates || !dayKeys(scope, event)) return;
		await tick();
		scroller.querySelector<HTMLElement>('[data-cursor]')?.focus({ preventScroll: true });
	}

	// The list of a day.

	let listing = $state.raw<DayListing>();
	let room: HTMLElement;
	function more(day: number, from: HTMLElement) {
		const [box, over] = [from.getBoundingClientRect(), room.getBoundingClientRect()];
		listing = { day, from: new DOMRect(box.x - over.x, box.y - over.y, box.width, box.height) };
	}

	// Where a finger scrolls, somewhere for each week to come to rest, for five years either way.
	const stops = 260;
	let settles = $state(false);
	let middle = $state(untrack(() => rows.opening));
	let still: ReturnType<typeof setTimeout> | undefined;
	function scrolled() {
		if (!settles) return;
		clearTimeout(still);
		// Not while it moves: the browser is on its way to one of them.
		still = setTimeout(() => {
			if (Math.abs(rows.first - middle) > stops / 2) middle = rows.first;
		}, 200);
	}
	$effect(() => {
		const coarse = matchMedia('(pointer: coarse)');
		const change = () => {
			middle = rows.first;
			settles = coarse.matches;
		};
		change();
		coarse.addEventListener('change', change);
		return () => {
			coarse.removeEventListener('change', change);
			clearTimeout(still);
		};
	});

	const box = $derived(sizes && !zooming ? Math.min(sizes.viewport, rowHeight(sizes, weeks) * weeks) : undefined);
	const head = $derived(dateOfDay(calendar.periods.weekStart(epochDay(calendar.date))));
</script>

<!--
The weeks of a month, one under another, scrolling for three centuries, with the
month that most of the days on screen are in the one that the calendar is about.
-->
<!-- The days in it have the focus. -->
<!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
<div
	class="month"
	role="group"
	aria-label={periodTitle(calendar, given.formats, given.strings)}
	onkeydown={keydown}
	onfocusin={(event) => {
		const day = (event.target as HTMLElement).dataset['day'];
		focused = day === undefined ? focused : Number(day);
	}}
	onfocusout={(event) => {
		if (!event.currentTarget.contains(event.relatedTarget as Node | null)) focused = undefined;
	}}
>
	<div class="weekdays" aria-hidden="true">
		{#each { length: daysPerWeek }, column (column)}
			{const weekday = $derived(dayOfWeek(dateOfDay(epochDay(head) + column)))}
			{const short = $derived(given.formats.weekdayName(weekday, 'abbreviated'))}
			<span class="weekday" data-long={short.length > 4 ? '' : undefined}>
				<span class="short">{short}</span><span class="letter">{given.formats.weekdayName(weekday, 'narrow')}</span>
			</span>
		{/each}
	</div>
	<div class="room" bind:this={room}>
		<div class="frame" style:height={box === undefined ? undefined : `${box}px`}>
			<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
			<div
				bind:this={scroller}
				class="scroller"
				tabindex="-1"
				data-scrolls
				data-off={given.disabled ? '' : undefined}
				data-live={rows.live && rows.row ? '' : undefined}
				data-settles={settles ? '' : undefined}
				data-zooming={zooming ? '' : undefined}
				style:--_row={rows.row ? `${rows.row}px` : undefined}
				onscroll={scrolled}
				{@attach measures}
				{@attach attachZoom}
			>
				<div class="weeks" style:--_event={tall ? `${tall}px` : undefined} data-lines={sizes && tall ? linesIn(tall, sizes) : 1}>
					{#each drawn as { at, row } (row)}
						{const start = $derived(startOf(row))}
						<div class="week" style:top="calc(var(--_row) * {at - base})" data-days="days" data-from={start} data-count={daysPerWeek}>
							<MonthWeek {start} {most} cursor={epochDay(calendar.date)} onmore={more} />
						</div>
					{/each}
					{#if edit.live && edit.byDays}
						<DaysGhost
							start={startOf(rows.first)}
							days={daysPerWeek}
							rows={Math.ceil(rows.inView) + 1}
							top="calc(var(--_row) * {rows.first - base})"
							row="var(--_row)"
							slot="var(--_head)"
						/>
					{/if}
					<div class="length" style:height="calc(var(--_row) * {rows.live ? count : weeksInView})">
						{#if settles}
							{#key middle}
								{#each { length: stops * 2 + 1 }, index (index)}
									{const row = $derived(middle - stops + index)}
									{#if row >= 0 && row < count}<i style:top="calc(var(--_row) * {row})"></i>{/if}
								{/each}
							{/key}
						{/if}
					</div>
				</div>
				<span class="probe" data-probe="date" style:height="var(--_head)"></span>
				<span class="probe" data-probe="line" style:height="var(--_line)"></span>
				<span class="probe" data-probe="pad" style:height="var(--_pad)"></span>
			</div>
		</div>
		<DayList {listing} onclose={() => (listing = undefined)} />
	</div>
</div>

<style>
	.month {
		/* A date, and what is round it. */
		--_head: calc(var(--_date) + var(--k-spacing-xxs) * 2);
		flex: 1 1 auto;
		min-height: 0;
		display: flex;
		flex-direction: column;
		outline: 0;
	}
	.weekdays {
		flex: none;
		display: flex;
		padding-block: var(--k-spacing-xxs);
	}
	.weekday {
		flex: 1 1 0;
		min-width: 0;
		container-type: inline-size;
		overflow: clip;
		color: var(--_quiet);
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
		text-align: center;
		white-space: nowrap;
	}
	.letter {
		display: none;
	}
	@container (width < 40px) {
		.short {
			display: none;
		}
		.letter {
			display: inline;
		}
	}
	@container (width < 4.5rem) {
		[data-long] > .short {
			display: none;
		}
		[data-long] > .letter {
			display: inline;
		}
	}
	/* Six weeks, each with a date and three events, where it isn't given a height. */
	.room {
		position: relative;
		flex: 1 1 calc((var(--_head) + var(--_item) * 3) * 6);
		min-height: 0;
	}
	.frame {
		position: relative;
		height: 100%;
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		overflow: hidden;
		overflow: clip;
	}
	.frame::after {
		content: '';
		position: absolute;
		inset: 0;
		z-index: 4;
		border: var(--k-sizing-border-width) solid var(--_grid-line);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
	.scroller {
		position: absolute;
		inset: 0;
		container-type: size;
		overflow: hidden auto;
		overflow-anchor: none;
		overscroll-behavior: contain;
		scrollbar-width: none;
		outline: 0;
		touch-action: pan-y;
	}
	.scroller::-webkit-scrollbar {
		display: none;
	}
	.scroller[data-off] {
		overflow-y: hidden;
	}
	.scroller[data-settles] {
		scroll-snap-type: y mandatory;
	}
	.weeks {
		position: relative;
		--_event: var(--_item);
	}
	/* The server's, which hasn't measured anything: a sixth of the room, or as short as a week can be. */
	.scroller:not([data-live]) > .weeks {
		--_row: max(100cqh / 6, var(--_head) + var(--_item));
	}
	.week {
		position: absolute;
		inset-inline: 0;
		height: var(--_row);
	}
	/* Whole events only, as many as such a room is likely to have. */
	@container (height < 37.5rem) {
		.scroller:not([data-live]) .week > :global([data-line='2']) {
			display: none;
		}
	}
	@container (height < 29.5rem) {
		.scroller:not([data-live]) .week > :global([data-line='1']) {
			display: none;
		}
	}
	.length > i {
		position: absolute;
		inset-inline-start: 0;
		width: 1px;
		height: 1px;
		scroll-snap-align: start;
	}
	.probe {
		position: absolute;
		visibility: hidden;
		pointer-events: none;
	}
</style>
