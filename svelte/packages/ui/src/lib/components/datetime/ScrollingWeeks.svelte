<script lang="ts" module>
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { DayDecoration, RangePosition } from './calendar-days.ts';
	import type { CalendarNavigationState } from './calendar-navigation.svelte.ts';

	export interface WeeksProps {
		navigation: CalendarNavigationState;
		/** With the week starting where the picker says. */
		formats: LocaleFormats;
		disabled: boolean;
		isDateSelectable: (date: LocalDate) => boolean;
		today: LocalDate | null;
		decorationFor?: (date: LocalDate) => DayDecoration | null | undefined;
		lined: boolean;
		isSelected: (date: LocalDate) => boolean;
		onTap: (date: LocalDate) => void;
		/** Whether more than one day can be chosen. */
		several?: boolean;
		/** The range, where it is one that is being picked, and what a drag over the days makes of it. */
		range?: readonly [LocalDate | null, LocalDate | null];
		onDrag?: (start: LocalDate, end: LocalDate | null) => void;
	}

	interface Props extends WeeksProps {
		/** Whether months are jumped to and not scrolled to: while the wheels that choose one are turning. */
		cuts: boolean;
		/** Whether today is being pointed out. */
		flash: boolean;
	}
</script>

<script lang="ts">
	import { tick, untrack } from 'svelte';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { isoDate, parseIsoDate, sameDate, sameMonth } from '../../locale/date-maths.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { isRtl } from '../selection/track-drag.ts';
	import { rangePosition } from './calendar-days.ts';
	import DayCell from './DayCell.svelte';
	import { dayMove, landing } from './day-keys.ts';
	import { RangeDrag } from './range-drag.svelte.ts';
	import WeekdayInitials from './WeekdayInitials.svelte';
	import { WeekScroll, weeksInView } from './week-scroll.svelte.ts';

	let { navigation, formats, disabled, isDateSelectable, today, decorationFor, lined, isSelected, onTap, several = false, range, onDrag, cuts, flash }: Props = $props();

	const motion = useMotion();
	const feedback = useFeedback();

	const weeks = untrack(() => new WeekScroll(formats.conventions, () => navigation));
	const selectable = (date: LocalDate) => !disabled && weeks.has(date) && isDateSelectable(date);
	const drag = untrack(
		() =>
			range &&
			new RangeDrag({
				weeks,
				feedback,
				disabled: () => disabled,
				range: () => range!,
				selectable,
				select: (start, end) => onDrag?.(start, end),
			}),
	);

	let grid = $state<HTMLElement>();
	/** The day with the focus. */
	let focused = $state.raw<LocalDate>();

	const drawn = $derived(weeks.drawn(focused));
	const base = $derived(weeks.live ? 0 : weeks.opening);
	const atOnce = $derived(cuts || motion.reduceMotion);

	const position = (date: LocalDate): RangePosition => (range ? rangePosition(date, range[0], range[1]) : 'none');

	/**
	 * Whether a screen reader is told of a week: one on screen, or with the focus in it.
	 * The rest are drawn for the scrolling alone. TalkBack counted them all, and went from
	 * the weekdays to the furthest one above, taking the calendar back with it.
	 */
	const told = (at: number, days: readonly LocalDate[]) => (at >= weeks.first && at < weeks.first + weeksInView) || days.some((it) => sameDate(it, focused));

	/** The one day Tab stops at: the one it was on, or what someone would be looking for, or the first there is. */
	const stop = $derived.by(() => {
		if (focused) return focused;
		const days = weeks.inView.filter(selectable);
		return (
			days.find((it) => isSelected(it) || !['none', 'middle'].includes(position(it))) ??
			days.find((it) => sameDate(it, today)) ??
			days.find((it) => sameMonth(it, navigation.visibleMonth)) ??
			days[0]
		);
	});

	$effect(() => {
		const month = navigation.visibleMonth;
		untrack(() => weeks.follow(month, atOnce));
	});

	const dayOf = (target: EventTarget | null): LocalDate | undefined => {
		const date = target instanceof Element && target.closest<HTMLElement>('[data-date]')?.dataset['date'];
		return date ? parseIsoDate(date) : undefined;
	};

	function click(event: MouseEvent) {
		const date = dayOf(event.target);
		if (!date) return;
		// One already chosen, pressed again, is nothing to report.
		if (!isSelected(date)) feedback.tap();
		onTap(date);
	}

	async function keydown(event: KeyboardEvent) {
		const from = dayOf(event.target);
		if (!from || !grid || event.ctrlKey || event.metaKey || event.altKey) return;
		const move = dayMove(event.key, event.shiftKey, from, formats.conventions, isRtl(grid));
		if (!move) return;
		event.preventDefault();
		const to = landing(move, selectable);
		if (!to || sameDate(to, from)) return;
		if (move.month && !sameMonth(to, navigation.visibleMonth)) navigation.jumpTo(to);
		else weeks.reveal(to, atOnce);
		focused = to;
		// Drawn, wherever it is, before it is given the focus.
		await tick();
		grid.querySelector<HTMLElement>(`[data-date="${isoDate(to)}"]`)?.focus({ preventScroll: true });
	}

	/** Safari leaves a button that is pressed without the focus, and arrows would then go on from somewhere else. */
	function pointerdown(event: PointerEvent) {
		const cell = (event.target as Element).closest<HTMLElement>('[data-date]');
		if (cell && event.pointerType === 'mouse' && event.button === 0) focusFromPress(cell);
	}

	/**
	 * Somewhere to settle for each week for five years either way, where a finger
	 * scrolls. A fling is sent to one of them as it is let go, so rows that aren't
	 * drawn yet have to have theirs already.
	 */
	const stops = 260;
	let settles = $state(false);
	let middle = $state(untrack(() => weeks.opening));
	let resting: ReturnType<typeof setTimeout> | undefined;
	function scrolled() {
		if (!settles) return;
		clearTimeout(resting);
		// Not while it moves: the browser is on its way to one of them.
		resting = setTimeout(() => {
			if (Math.abs(weeks.first - middle) > stops / 2) middle = weeks.first;
		}, 200);
	}
	$effect(() => {
		const coarse = matchMedia('(pointer: coarse)');
		const change = () => {
			middle = weeks.first;
			settles = coarse.matches;
		};
		change();
		coarse.addEventListener('change', change);
		return () => {
			coarse.removeEventListener('change', change);
			clearTimeout(resting);
		};
	});
</script>

<!--
The weeks of a picker, one under another, scrolling for three centuries: every row
as tall as the next, and a day under its weekday all the way down. The month that
most of the days on screen are in is the one the picker is about, and the rest are
quieter. Not exported.
-->
<!-- svelte-ignore a11y_interactive_supports_focus, a11y_click_events_have_key_events -->
<div
	bind:this={grid}
	class="k-calendar-weeks"
	role="grid"
	tabindex="-1"
	data-lined={lined ? '' : undefined}
	aria-label={formats.monthAndYear(navigation.visibleMonth)}
	aria-multiselectable={range || several ? true : undefined}
	aria-disabled={disabled || undefined}
	onclick={click}
	onkeydown={keydown}
	onpointerdown={pointerdown}
	onfocusin={(event) => (focused = dayOf(event.target))}
	onfocusout={(event) => {
		if (!grid?.contains(event.relatedTarget as Node | null)) focused = undefined;
	}}
>
	<WeekdayInitials {formats} {disabled} />
	<!-- With no day to stop at, Tab stops at the weeks themselves, which can still be scrolled. -->
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div
		class="scroller"
		role="rowgroup"
		tabindex={stop ? -1 : 0}
		data-settles={settles ? '' : undefined}
		data-draws={drag ? '' : undefined}
		data-drawing={drag?.live ? '' : undefined}
		onscroll={scrolled}
		{@attach (element) => untrack(() => weeks.attach(element))}
		{@attach drag?.attach}
	>
		{#each drawn as { at, week, days } (week)}
			<div class="week" role="row" aria-hidden={told(at, days) ? undefined : true} style:top="calc(var(--_row) * {at - base})">
				{#each days as date, column (column)}
					{const selected = $derived(isSelected(date))}
					<DayCell
						{date}
						{formats}
						{selected}
						position={position(date)}
						disabled={!selectable(date)}
						calendarDisabled={disabled}
						today={sameDate(date, today)}
						decoration={decorationFor?.(date)}
						{lined}
						roundStart={column === 0}
						roundEnd={column === 6}
						quiet={!sameMonth(date, navigation.visibleMonth)}
						stop={sameDate(date, stop)}
						{flash}
					/>
				{/each}
			</div>
		{/each}
		<div class="length" role="presentation" style:height="calc(var(--_row) * {weeks.live ? weeks.count : weeksInView})">
			{#if settles}
				{#key middle}
					{#each { length: stops * 2 + 1 }, at (at)}
						{const week = $derived(middle - stops + at)}
						{#if week >= 0 && week <= weeks.count - weeksInView}<i style:top="calc(var(--_row) * {week})"></i>{/if}
					{/each}
				{/key}
			{/if}
		</div>
	</div>
</div>

<style>
	[role='grid'] {
		outline: 0;
	}
	.scroller {
		position: relative;
		height: calc(var(--_row) * 6);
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
	.scroller:focus-visible {
		border-radius: var(--k-shape-extra-small);
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}
	.scroller[data-settles] {
		scroll-snap-type: y mandatory;
	}
	.week {
		position: absolute;
		inset-inline: 0;
		display: flex;
	}
	.length > i {
		position: absolute;
		inset-inline-start: 0;
		width: 1px;
		height: 1px;
		scroll-snap-align: start;
	}
</style>
