<script lang="ts">
	import { onMount, tick, untrack } from 'svelte';
	import { dayOfWeek, plusMonths } from '../../locale/date-maths.ts';
	import '../../interaction/press.css';
	import { press } from '../../interaction/press.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import { scheduleItems, scheduleRowFor, type ScheduleItem } from './schedule.ts';
	import ScheduleRow from './ScheduleRow.svelte';
	import { epochDay } from './wall-time.ts';

	/** How many months are listed either side of the one in hand. */
	const monthsBack = 6;
	const monthsOn = 12;
	/** Further than this many rows, it is a cut rather than a slide. */
	const far = 30;
	const slide = { dampingRatio: 1, stiffness: 1500 };

	const scope = useCalendar('The schedule');
	const { given } = scope;
	const { state: calendar } = given;

	const today = $derived(given.now && epochDay(given.now));
	const month = $derived(calendar.periods.indexOf(calendar.date, 'schedule'));
	const items = $derived.by(() => {
		const first = calendar.periods.startOf(month, 'schedule');
		return scheduleItems(scope.all, epochDay(plusMonths(first, -monthsBack)), epochDay(plusMonths(first, monthsOn)), today);
	});
	let live = $state(false);
	/** The server's starts at its day, since there is nothing to scroll it by. */
	const listed = $derived(live ? items : items.slice(scheduleRowFor(items, epochDay(calendar.date))));

	let scroller: HTMLElement;
	const keyOf = (item: ScheduleItem) => ('month' in item ? epochDay(item.month) * 2 + 1 : item.day * 2);
	const elements = () => [...scroller.children[0]!.children] as HTMLElement[];

	let going: number | undefined;
	const spring = new SpringValue(0, { threshold: 0.5, onframe: () => going !== undefined && (scroller.scrollTop = spring.value) });
	function settle() {
		if (going === undefined) return;
		spring.stop();
		scroller.scrollTop = going;
		going = undefined;
	}

	/** Which row is at the top, and how far into it. */
	let top: { key: number; by: number } | undefined;
	function reads() {
		const at = scroller.scrollTop;
		const rows = elements();
		// The last that starts at the top or over it.
		let [low, high] = [0, rows.length - 1];
		while (low < high) {
			const middle = Math.ceil((low + high) / 2);
			if (rows[middle]!.offsetTop <= at + 0.5) low = middle;
			else high = middle - 1;
		}
		const [item, row] = [items[low], rows[low]];
		if (!item || !row) return undefined;
		top = { key: keyOf(item), by: at - row.offsetTop };
		return item;
	}
	function scrolled() {
		if (!live) return;
		const item = reads();
		if (going !== undefined || !item) return;
		const date = 'month' in item ? item.month : item.date;
		if (epochDay(date) !== epochDay(calendar.date)) calendar.scrolledTo(date);
	}

	async function go(day: number, cuts: boolean) {
		const row = scheduleRowFor(items, day);
		const element = elements()[row];
		if (!element) return;
		const now = top ? items.findIndex((it) => keyOf(it) === top!.key) : 0;
		const target = Math.min(element.offsetTop, scroller.scrollHeight - scroller.clientHeight);
		if (!spring.running) spring.snapTo(scroller.scrollTop);
		// A flick still running on would win.
		scroller.style.overflowY = 'hidden';
		void scroller.offsetHeight;
		scroller.style.overflowY = '';
		going = target;
		if (cuts || Math.abs(row - now) > far) return settle();
		if (await spring.animateTo(target, slide)) settle();
	}

	onMount(() => {
		live = true;
		void tick().then(() => {
			void go(epochDay(calendar.date), true);
			reads();
		});
		return () => spring.stop();
	});

	// Months come and go above as it reaches another, and what is at the top stays there.
	$effect(() => {
		void items;
		untrack(() => {
			if (!top || going !== undefined) return;
			const at = items.findIndex((it) => keyOf(it) === top!.key);
			const element = elements()[at];
			if (element && Math.abs(element.offsetTop + top.by - scroller.scrollTop) > 0.5) scroller.scrollTop = element.offsetTop + top.by;
		});
	});
	$effect(() => {
		const { date } = calendar;
		untrack(() => {
			if (!live || !top || date === calendar.scrolledDate) return;
			void go(epochDay(date), scope.motion.reduceMotion);
		});
	});
</script>

<!-- What is on, under its days and their months. -->
<div class="room">
	<!-- svelte-ignore a11y_no_static_element_interactions -->
	<div bind:this={scroller} class="scroller" tabindex="-1" data-off={given.disabled ? '' : undefined} onscroll={scrolled} onwheel={settle} ontouchstart={settle}>
		<div class="list">
			{#each listed as item (keyOf(item))}
				{#if 'month' in item}
					<h2>{given.formats.monthAndYear(item.month)}</h2>
				{:else}
					<div class="day">
						<button
							type="button"
							class="date k-press k-focus-ring"
							disabled={given.disabled}
							aria-label={given.formats.date(item.date, 'full')}
							title={given.strings.showDay}
							onclick={() => scope.openDay(item.date)}
							{@attach press}
						>
							<span class="weekday" aria-hidden="true">{given.formats.weekdayName(dayOfWeek(item.date), 'abbreviated')}</span>
							<span class="k-event-number number" aria-hidden="true" data-today={item.day === today ? '' : undefined} data-flash={item.day === today && scope.flash ? '' : undefined}>
								{given.formats.digits(item.date.day)}
							</span>
						</button>
						<div class="events">
							{#each item.events as at (at.event.id)}
								<ScheduleRow {at} day={item.day} />
							{:else}
								<p>{given.strings.nothingPlanned}</p>
							{/each}
						</div>
					</div>
				{/if}
			{/each}
		</div>
	</div>
</div>

<style>
	.room {
		position: relative;
		flex: 1 1 40rem;
		min-height: 0;
	}
	.scroller {
		position: absolute;
		inset: 0;
		overflow: hidden auto;
		overflow-anchor: none;
		overscroll-behavior: contain;
		scrollbar-width: none;
		outline: 0;
	}
	.scroller::-webkit-scrollbar {
		display: none;
	}
	.scroller[data-off] {
		overflow-y: hidden;
	}
	.list {
		position: relative;
	}
	h2 {
		margin: 0;
		padding: var(--k-spacing-md) var(--k-spacing-xs) var(--k-spacing-xs);
		font: var(--k-type-title-small-weight) var(--k-type-title-small-size) / var(--k-type-title-small-line-height) var(--k-type-title-small-family);
		letter-spacing: var(--k-type-title-small-tracking);
	}
	.day {
		display: flex;
		align-items: start;
		gap: var(--k-spacing-sm);
		padding-block: var(--k-spacing-xxs);
	}
	.date {
		flex: none;
		box-sizing: border-box;
		min-width: 48px;
		display: grid;
		justify-items: center;
		margin: 0;
		border: 0;
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape);
		padding: var(--k-spacing-xxs) 0;
		background: none;
		color: inherit;
		cursor: pointer;
	}
	.date:disabled {
		cursor: default;
	}
	.weekday {
		color: var(--_quiet);
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
	}
	.number {
		--_circle: max(32px, calc(var(--k-type-title-medium-size) * var(--k-type-title-medium-line-height) + var(--k-spacing-xs)));
		z-index: 0;
		width: var(--_circle);
		height: var(--_circle);
		font: var(--k-type-title-medium-weight) var(--k-type-title-medium-size) / 1 var(--k-type-title-medium-family);
	}
	.events {
		flex: 1;
		min-width: 0;
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-xxs);
		padding-top: var(--k-spacing-xxs);
	}
	p {
		margin: 0;
		padding: var(--k-spacing-xs);
		color: var(--_quiet);
		font: var(--k-type-body-medium-weight) var(--k-type-body-medium-size) / var(--k-type-body-medium-line-height) var(--k-type-body-medium-family);
	}
</style>
