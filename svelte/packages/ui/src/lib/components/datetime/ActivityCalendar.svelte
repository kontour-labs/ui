<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { DayOfWeek, LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { Length, Shape } from '../../theme/css.ts';
	import type { ActivityCalendarColours, ActivityLegend, ActivityLevels, ActivityMark } from './activity-marks.ts';

	export interface ActivityCalendarProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** How much happened each day, by its date: `{ '2026-06-05': 4 }`. A day left out had nothing. */
		activity: Readonly<Record<string, number>>;
		/** The last day shown, today usually. */
		end: LocalDate;
		/** What a screen reader calls it. */
		'aria-label'?: string;
		/** Whether the days can't be picked. It is drawn the same. */
		disabled?: boolean;
		/** How many columns. */
		weeks?: number;
		/** The first day shown, where that is partway through the first column. */
		start?: LocalDate;
		/** The day picked, which has a ring round it. */
		selected?: LocalDate | null;
		/** Hears the day pressed. Without it the calendar is a picture, with tooltips. */
		onDayClick?: (date: LocalDate) => void;
		/** Has a ring inside it. */
		today?: LocalDate;
		/** What to draw on a day besides its shade: nothing, one mark or several. */
		marksFor?: (date: LocalDate, count: number) => readonly ActivityMark[] | undefined;
		/** How the counts become shades: by groups of one size, or from the numbers given. */
		levels?: ActivityLevels;
		/** Its shades and its words. Any left out is the theme's. */
		colours?: Partial<ActivityCalendarColours>;
		/** How large a day is. As the width allows, between 20 and 28 pixels, where it is left out. */
		cellSize?: Length;
		/** The room between one day and the next. */
		cellGap?: Length;
		/** A day's corners. Slightly rounded where it is left out. */
		cellShape?: Shape;
		/** The names of the months, along the top. */
		showMonthLabels?: boolean;
		/** Monday, Wednesday and Friday, down the side. */
		showWeekdayLabels?: boolean;
		/** How it says what the shades mean: a square of each, a blended bar, or nothing. */
		legend?: ActivityLegend;
		/** Writes the dates and the names. The theme's, where it is left out. */
		formats?: LocaleFormats;
		/** The day each column starts on. The formats' own, where it is left out. */
		firstDayOfWeek?: DayOfWeek;
		/** What a day says in its tooltip and to a screen reader: "4 activities on Friday, 5 June 2026", where it is left out. */
		describe?: (date: LocalDate, count: number) => string;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import Text from '../../foundation/Text.svelte';
	import { byKeyboard, hearInput } from '../../input/input-kind.ts';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { holdSlop, longPress } from '../../interaction/pressable.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { isoDate, parseIsoDate, plusDays, sameDate } from '../../locale/date-maths.ts';
	import { bidiIsolated } from '../../locale/text.ts';
	import { fadesEdges } from '../list/fading-edges.ts';
	import { hoverDelay } from '../../overlay/tooltip-parts.ts';
	import TooltipOverlay from '../../overlay/TooltipOverlay.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, cornerValue, lengthValue, radiusValue, styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { ActivityGrid, levelOf, quantileBounds } from './activity-grid.ts';
	import { combineMarks, levelRamp, type DayMarks } from './activity-marks.ts';
	import ActivityMarks from './ActivityMarks.svelte';

	let {
		activity,
		end,
		'aria-label': label,
		disabled = false,
		weeks = 53,
		start,
		selected,
		onDayClick,
		today,
		marksFor,
		levels = 'quantiles',
		colours,
		cellSize,
		cellGap = 3,
		cellShape,
		showMonthLabels = true,
		showWeekdayLabels = true,
		legend = 'steps',
		formats: ownFormats,
		firstDayOfWeek,
		describe,
		class: className,
		style,
		...rest
	}: ActivityCalendarProps = $props();

	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();
	const ticker = new DetentTicker();

	const formats = $derived(ownFormats ?? theme.formats);
	const columns = $derived(Math.max(1, Math.floor(weeks)));
	const grid = $derived(new ActivityGrid(end, columns, start, firstDayOfWeek ?? formats.conventions.firstDayOfWeek));
	const pickable = $derived(onDayClick !== undefined);
	const interactive = $derived(pickable && !disabled);

	const shades = $derived.by(() => {
		const { levels: given = 4, empty = 'surfaceSunken', full = 'primary' } = colours ?? {};
		return typeof given === 'number' ? levelRamp(given, colourValue(empty)!, colourValue(full)!) : given.map((shade) => colourValue(shade)!);
	});

	const countOn = (date: LocalDate) => activity[isoDate(date)] ?? 0;

	interface Day {
		date: LocalDate;
		iso: string;
		count: number;
		marks: DayMarks | undefined;
		says: string;
	}
	/** Each column's seven cells, with nothing in one outside the range. */
	const days = $derived.by((): (Day | undefined)[][] => {
		const { strings } = theme;
		const said = describe ?? ((date: LocalDate, count: number) => strings.activityOnDay(formats.quantity(count), formats.date(date, 'full')));
		return Array.from({ length: columns }, (_, column) =>
			Array.from({ length: 7 }, (_, row) => {
				const date = grid.dateAt(column, row);
				if (!date) return undefined;
				const count = countOn(date);
				const marks = combineMarks(
					marksFor?.(date, count) ?? [],
					(items) => formats.list(items),
					(more) => bidiIsolated(strings.moreCount(formats.quantity(more))),
				);
				const words = said(date, count);
				return { date, iso: isoDate(date), count, marks, says: marks?.description ? strings.sentences([words, marks.description]) : words };
			}),
		);
	});
	const bounds = $derived.by(() => {
		const most = Math.max(1, shades.length - 1);
		if (levels !== 'quantiles') return levels.slice(0, most);
		return quantileBounds(days.flat().map((day) => day?.count ?? 0), most);
	});

	/** A week in one breath, for a calendar that is only looked at: a year is a year's weeks, and not its days. */
	function weekSays(week: (Day | undefined)[]): string {
		const shown = week.filter((day) => day !== undefined);
		const busy = shown.filter((day) => day.count > 0 || day.marks?.description);
		return theme.strings.sentences([weekOf(week), ...(busy.length ? busy : shown.slice(0, 1)).map((day) => day.says)]);
	}
	const weekOf = (week: (Day | undefined)[]) => theme.strings.weekOf(formats.date(week.find((day) => day !== undefined)!.date, 'medium'));

	// The months' names.

	const monthNames = $derived(Array.from({ length: 12 }, (_, at) => formats.monthName(at + 1, 'abbreviated')));
	/** How wide each is and how far apart the columns are, once they can be measured. The server goes by what they usually come to. */
	let measured = $state.raw<{ names: string[]; widths: number[]; pitch: number }>();
	const months = $derived.by(() => {
		if (!showMonthLabels) return [];
		const known = measured?.names === monthNames ? measured : undefined;
		const pitch = known?.pitch ?? (typeof cellSize === 'number' ? cellSize : 20) + (typeof cellGap === 'number' ? cellGap : 3);
		const widthOf = (month: number) => known?.widths[month - 1] ?? [...monthNames[month - 1]!].length * 7;
		return grid.monthLabels((month) => Math.ceil((widthOf(month) + 8) / pitch));
	});
	const measures: Attachment<HTMLElement> = (row) => {
		const names = monthNames;
		const measure = () => {
			const probe = document.createElement('span');
			probe.style.cssText = 'position:absolute;width:max-content;visibility:hidden';
			row.append(probe);
			const widths = names.map((name) => {
				probe.textContent = name;
				return probe.getBoundingClientRect().width;
			});
			probe.remove();
			const gap = parseFloat(getComputedStyle(row).columnGap) || 0;
			measured = { names, widths, pitch: (row.getBoundingClientRect().width + gap) / columns };
		};
		const watching = new ResizeObserver(measure);
		watching.observe(row);
		let here = true;
		void document.fonts.ready.then(() => here && measure());
		return () => {
			here = false;
			watching.disconnect();
		};
	};

	// Which day a key, a pointer or a finger is on.

	let content = $state<HTMLElement>();
	/** The day the keys have reached. */
	let cursor = $state.raw<LocalDate>();
	const reached = $derived(grid.nearest(cursor ?? selected ?? end));
	let focused = $state(false);
	let hovered = $state<string>();
	let rested = $state(false);
	let held = $state<string>();
	let scrolling = $state(false);
	/** The tooltip that was sent away, which stays away until there is another to show. */
	let dismissed = $state<string>();

	const about = $derived(scrolling ? undefined : (held ?? (rested ? hovered : undefined) ?? (focused ? isoDate(reached) : undefined)));
	const tip = $derived(about === dismissed ? undefined : about);
	/** What it said last, which it goes on saying on its way out. */
	let lastTip = $state<string>();
	$effect.pre(() => {
		if (tip !== undefined) lastTip = tip;
	});
	$effect(() => {
		if (about !== dismissed) dismissed = undefined;
	});
	const tipDay = $derived(days.flat().find((day) => day?.iso === (tip ?? lastTip)));
	const elementOf = (iso: string | undefined) => (iso ? (content?.querySelector<HTMLElement>(`[data-day="${iso}"]`) ?? undefined) : undefined);
	const dayUnder = (target: EventTarget | null) => (target instanceof Element ? target.closest<HTMLElement>('[data-day]')?.dataset['day'] : undefined);

	$effect(hearInput);

	// A pointer has to rest before the first tooltip, which then goes with it from day to day.
	const over = $derived(hovered !== undefined);
	$effect(() => {
		if (!over) {
			rested = false;
			return;
		}
		const resting = setTimeout(() => (rested = true), hoverDelay);
		return () => clearTimeout(resting);
	});

	let settling: ReturnType<typeof setTimeout> | undefined;
	function onscroll() {
		scrolling = true;
		clearTimeout(settling);
		settling = setTimeout(() => (scrolling = false), 100);
	}
	$effect(() => () => clearTimeout(settling));

	function pick(iso: string | undefined, felt = false) {
		const date = iso && parseIsoDate(iso);
		if (!date || !interactive) return;
		if (felt && !sameDate(date, selected)) feedback.tap();
		cursor = date;
		onDayClick?.(date);
	}

	function onkeydown(event: KeyboardEvent) {
		if (!interactive || event.altKey || event.ctrlKey || event.metaKey || !dayUnder(event.target)) return;
		const across = getComputedStyle(content!).direction === 'rtl' ? -7 : 7;
		const steps: Record<string, () => LocalDate> = {
			ArrowRight: () => plusDays(reached, across),
			ArrowLeft: () => plusDays(reached, -across),
			ArrowDown: () => plusDays(reached, 1),
			ArrowUp: () => plusDays(reached, -1),
			Home: () => grid.firstShown,
			End: () => end,
		};
		const to = steps[event.key]?.();
		if (to) {
			event.preventDefault();
			cursor = grid.nearest(to);
			// The pointer may still be resting where it was, and it is the keys that are asking.
			held = hovered = undefined;
			const day = elementOf(isoDate(cursor));
			day?.focus({ preventScroll: true });
			day?.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: motion.reduceMotion ? 'instant' : 'smooth' });
		} else if (event.key === 'Enter' || event.key === ' ') {
			event.preventDefault();
			if (!event.repeat) pick(isoDate(reached));
		}
	}

	/**
	 * Holding a finger on a day says what it had, and sliding then goes from day to
	 * day. Lifting picks the one under it, which is a way onto the right day without
	 * having to hit it. Off the grid there is none, and none is picked.
	 */
	const scrubs: Attachment<HTMLElement> = (element) => {
		let waiting: ReturnType<typeof setTimeout> | undefined;
		let from: PointerEvent | undefined;
		let scrubbing = false;
		let spent = false;

		const scrubTo = (event: PointerEvent) => {
			const root = element.getRootNode() as Document | ShadowRoot;
			const under = root.elementFromPoint(event.clientX, event.clientY);
			held = under && element.contains(under) ? dayUnder(under) : undefined;
			const cell = held && grid.cellOf(parseIsoDate(held)!);
			if (cell) ticker.at(cell[0] * 7 + cell[1]);
		};
		const finish = () => {
			clearTimeout(waiting);
			from = undefined;
			scrubbing = false;
			ticker.reset();
		};
		const heard: { [Name in keyof HTMLElementEventMap]?: (event: HTMLElementEventMap[Name]) => void } = {
			pointerdown(event) {
				spent = false;
				held = undefined;
				if (event.button !== 0 || !event.isPrimary || !dayUnder(event.target)) return;
				from = event;
				waiting = setTimeout(() => {
					scrubbing = spent = true;
					// A mouse isn't kept to what it was pressed on unless it is asked to be.
					element.setPointerCapture(event.pointerId);
					feedback.perform('longPress');
					ticker.reset();
					scrubTo(event);
				}, longPress);
			},
			pointermove(event) {
				if (event.pointerType === 'mouse') hovered = scrubbing ? undefined : (dayUnder(event.target) ?? hovered);
				if (!from || event.pointerId !== from.pointerId) return;
				if (scrubbing) scrubTo(event);
				else if (Math.hypot(event.clientX - from.clientX, event.clientY - from.clientY) > holdSlop) finish();
			},
			pointerup(event) {
				if (event.pointerId !== from?.pointerId) return;
				if (scrubbing) pick(held);
				finish();
			},
			pointercancel(event) {
				if (event.pointerId !== from?.pointerId) return;
				if (scrubbing) held = undefined;
				finish();
			},
			pointerleave() {
				hovered = undefined;
			},
			// The scroll that would begin as the finger slides, which is ours by then.
			touchmove(event) {
				if (scrubbing && event.cancelable) event.preventDefault();
			},
			contextmenu(event) {
				if (from && from.pointerType !== 'mouse') event.preventDefault();
			},
			click(event) {
				// Lifting after a hold isn't a press as well.
				if (!(spent && event.detail > 0)) pick(dayUnder(event.target), event.detail > 0);
				spent = false;
			},
		};
		const all = Object.entries(heard) as [string, EventListener][];
		for (const [name, listener] of all) element.addEventListener(name, listener, { passive: false });
		return () => {
			finish();
			for (const [name, listener] of all) element.removeEventListener(name, listener);
		};
	};

	let scrolls = $state(false);
	const labelled = ['monday', 'wednesday', 'friday'] as const;
</script>

<!--
@component
A year of something at a glance: a day to a cell, a week to a column, and each
cell shaded by how much happened that day.

```svelte
<ActivityCalendar
	aria-label="Trips"
	activity={{ '2026-06-04': 2, '2026-06-05': 4 }}
	end={today}
	{today}
	selected={picked}
	onDayClick={(day) => (picked = day)}
/>
```

The days fit the width, between 20 and 28 pixels each. A width that would need
them smaller scrolls sideways, and opens at the latest week. `cellSize` is for an
overview that has to show a whole year, and isn't for picking from.

A quiet strip of cells has `showMonthLabels={false}`, `showWeekdayLabels={false}`
and `legend="none"`.

A press picks a day. Resting a pointer on one says what it had, and so does
holding a finger, which can then slide from day to day and picks the one it is
lifted from. The keyboard stops at it once, and then the arrow keys go by a day
and a week, and Home and End to either end.
-->
<div
	{...rest}
	class={['activity', className]}
	style={styles(
		{
			'--_weeks': columns,
			'--_cell': lengthValue(cellSize) ?? 'minmax(20px, 28px)',
			'--_gap': lengthValue(cellGap),
			'--_shape': radiusValue(cellShape),
			'--_corner': cornerValue(cellShape),
			'--_label': colourValue(colours?.label),
			'--_selection': colourValue(colours?.selection),
			'--_today': colourValue(colours?.today),
			...Object.fromEntries(shades.map((shade, level) => [`--_level-${level}`, shade])),
		},
		style,
	)}
>
	{#if showWeekdayLabels}
		<div class="weekdays" aria-hidden="true">
			{#if showMonthLabels}<Text class="band" textStyle="labelSmall">{monthNames[4]}</Text>{/if}
			{#each labelled as day (day)}
				<Text textStyle="labelSmall" style="grid-row: {grid.rowOf(day) + 2}">{formats.weekdayName(day, 'abbreviated')}</Text>
			{/each}
		</div>
	{/if}
	<!-- svelte-ignore a11y_no_noninteractive_tabindex (what scrolls has to be reachable, and a calendar that can be picked from has a day that is) -->
	<div class="viewport" role="presentation" tabindex={scrolls ? (interactive ? -1 : 0) : undefined} {onscroll} {@attach fadesEdges({ orientation: 'horizontal', fadeLength: 24 }, (now) => (scrolls = now))}>
		<div class="content" bind:this={content}>
			{#if showMonthLabels}
				<div class="months k-type-label-small" aria-hidden="true" {@attach measures}>
					{#each months as [column, month] (column)}
						<Text style="grid-column: {column + 1}">{monthNames[month - 1]}</Text>
					{/each}
				</div>
			{/if}
			<!-- svelte-ignore a11y_no_noninteractive_element_interactions, a11y_interactive_supports_focus (the days have the focus, one at a time) -->
			<div
				class="weeks"
				role={pickable ? 'grid' : 'list'}
				aria-label={label}
				aria-disabled={pickable && disabled ? 'true' : undefined}
				data-interactive={interactive ? '' : undefined}
				{onkeydown}
				onfocusin={() => (focused = byKeyboard())}
				onfocusout={() => (focused = false)}
				{@attach scrubs}
			>
				{#each days as week, column (column)}
					<div class="week" role={pickable ? 'row' : 'listitem'} aria-label={pickable ? weekOf(week) : undefined}>
						{#if !pickable}<span class="said">{weekSays(week)}</span>{/if}
						{#each week as day, row (row)}
							{#if day}
								<div
									class="day"
									data-day={day.iso}
									style:--_ground={colourValue(day.marks?.fill) ?? `var(--_level-${Math.min(levelOf(day.count, bounds), shades.length - 1)})`}
									role={pickable ? 'gridcell' : undefined}
									aria-label={pickable ? day.says : undefined}
									aria-selected={pickable ? sameDate(day.date, selected) : undefined}
									aria-current={pickable && sameDate(day.date, today) ? 'date' : undefined}
									data-selected={sameDate(day.date, selected) ? '' : undefined}
									data-today={sameDate(day.date, today) ? '' : undefined}
									tabindex={interactive ? (sameDate(day.date, reached) ? 0 : -1) : undefined}
								>
									{#if day.marks}<ActivityMarks marks={day.marks} />{/if}
								</div>
							{:else}
								<div class="outside"></div>
							{/if}
						{/each}
					</div>
				{/each}
			</div>
		</div>
	</div>
	{#if legend !== 'none'}
		<div class="legend" aria-hidden="true">
			<!-- Where the key doesn't fit beside this it goes to a second line, and there is only room for one. -->
			<span></span>
			<div class="key">
				<Text textStyle="labelSmall">{theme.strings.activityLess}</Text>
				{#if legend === 'gradient'}
					<span class="bar" style="--_shades: {shades.length}; background: linear-gradient(calc(90deg * var(--k-direction, 1)), {shades.map((_, level) => `var(--_level-${level})`).join(', ')})"></span>
				{:else}
					<span class="swatches">
						{#each shades as _, level (level)}<span style="background-color: var(--_level-{level})"></span>{/each}
					</span>
				{/if}
				<Text textStyle="labelSmall">{theme.strings.activityMore}</Text>
			</div>
		</div>
	{/if}
</div>

<TooltipOverlay
	visible={tip !== undefined}
	content={tipDay?.says ?? ''}
	anchor={() => elementOf(tip ?? lastTip)}
	describes={() => undefined}
	side="top"
	alignment="centre"
	onDismiss={() => {
		dismissed = about;
		held = undefined;
	}}
/>

<style>
	:where(.activity) {
		/* What it isn't told is its own to say, and not what it is in. */
		--_shape: initial;
		--_corner: initial;
		--_label: initial;
		--_selection: initial;
		--_rounded: var(--_shape, min(20%, var(--k-shape-extra-small)));
		--_smoothed: var(--_corner, var(--k-corner-shape));
		/* The least it can be is a scroller with nothing in view, and the most its days at their largest. */
		display: grid;
		grid-template-columns: auto minmax(0, max-content);
		justify-content: start;
		box-sizing: border-box;
		max-width: 100%;
		min-width: 0;
		color: var(--_label, var(--k-colour-content-muted));
	}

	.weekdays {
		display: grid;
		grid-column: 1;
		grid-template-rows: auto repeat(7, minmax(0, 1fr));
		align-items: center;
		row-gap: var(--_gap);
		padding-inline-end: var(--k-spacing-xs);
		white-space: nowrap;
	}
	/* As tall as the months are, so that the rows line up. The gap under it is the one the months don't have. */
	.weekdays :global(.band) {
		width: 0;
		margin-bottom: calc(var(--k-spacing-xs) - var(--_gap));
		visibility: hidden;
	}
	/* Of no height as far as the rows go. In a calendar of 8px days they made the rows taller, and the days then overlapped. */
	.weekdays > :global(:not(.band)) {
		margin-block: -1em;
	}
	.weekdays:not(:has(:global(.band))) {
		margin-top: calc(var(--_gap) * -1);
	}

	/*
	 * Backwards, so that the end is where it opens, with no script to scroll it
	 * there, and where it stays as it is resized. The room is for the rings of the
	 * days at its edges, which it would cut off.
	 */
	.viewport {
		--_room: 4px;
		display: flex;
		grid-column: 2;
		flex-direction: row-reverse;
		margin: calc(var(--_room) * -1);
		padding: var(--_room);
		overflow: auto hidden;
		scroll-padding-inline: 24px;
		scrollbar-width: none;
	}
	.viewport:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
	}
	.content {
		display: grid;
		grid-template-columns: repeat(var(--_weeks), var(--_cell));
		column-gap: var(--_gap);
		margin-inline-end: auto;
	}
	.months,
	.weeks {
		display: grid;
		grid-column: 1 / -1;
		grid-template-columns: subgrid;
	}
	.months {
		padding-bottom: var(--k-spacing-xs);
		white-space: nowrap;
	}
	/* A name is wider than its column, which isn't to grow for it. */
	.months > :global(*) {
		grid-row: 1;
		width: 0;
	}
	.weeks[data-interactive] {
		cursor: pointer;
		-webkit-tap-highlight-color: transparent;
	}
	.weeks {
		user-select: none;
		-webkit-user-select: none;
		-webkit-touch-callout: none;
	}
	.week {
		position: relative;
		display: grid;
		row-gap: var(--_gap);
	}
	.outside {
		aspect-ratio: 1;
	}

	.day {
		/* At high contrast each has an edge, centred on its own. */
		--_edge: calc(var(--k-high-contrast) * var(--k-sizing-border-width) / 2);
		--_edges: 0 0 0 var(--_edge) var(--k-colour-outline), inset 0 0 0 var(--_edge) var(--k-colour-outline);
		position: relative;
		aspect-ratio: 1;
		border-radius: var(--_rounded);
		corner-shape: var(--_smoothed);
		background-color: var(--_ground);
		box-shadow: var(--_edges);
		/* White or near enough black, whichever reads on it, as the library's contrast rule has it. */
		--_light: clamp(0.006, (0.1926 - 0.2126 * r - 0.7152 * g - 0.0722 * b) * 10000, 1);
		color: color(from var(--_ground) srgb-linear var(--_light) var(--_light) var(--_light));
	}
	/* The gap after a day is that day's, so that there is nowhere between two to press. */
	.day::before {
		content: '';
		position: absolute;
		inset-block: 0 calc(var(--_gap) * -1);
		inset-inline: 0 calc(var(--_gap) * -1);
	}
	.day[data-today]::after {
		content: '';
		position: absolute;
		inset: calc(1.5px - var(--k-sizing-border-width) / 2);
		border: var(--k-sizing-border-width) solid var(--_today, var(--k-colour-outline-strong));
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
	.day[data-selected] {
		z-index: 1;
		outline: var(--k-sizing-border-width-strong) solid var(--_selection, var(--k-colour-content));
		outline-offset: 1px;
	}
	.day:focus {
		outline-offset: 1px;
	}
	.day:focus:not(:focus-visible, [data-selected]) {
		outline: none;
	}
	.day:focus-visible {
		z-index: 2;
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
	}
	@media (hover: hover) {
		.day:hover {
			box-shadow:
				0 0 0 var(--k-sizing-border-width) var(--k-colour-outline-strong),
				var(--_edges);
		}
	}

	.legend {
		display: flex;
		grid-column: 1 / -1;
		flex-wrap: wrap;
		align-items: center;
		justify-content: end;
		justify-self: stretch;
		contain: inline-size;
		height: max(10px, calc(var(--k-type-label-small-size) * var(--k-type-label-small-line-height)));
		margin-top: var(--k-spacing-xs);
		overflow: clip;
	}
	.legend > span {
		height: 100%;
	}
	.key,
	.swatches {
		display: flex;
		align-items: center;
	}
	.key {
		gap: var(--k-spacing-xs);
		white-space: nowrap;
	}
	.swatches {
		gap: var(--_gap);
	}
	/* Of a size whatever the days are, since as large as them they looked like more days. */
	.swatches > span,
	.bar {
		--_edge: calc(var(--k-high-contrast) * var(--k-sizing-border-width) / 2);
		width: 10px;
		height: 10px;
		border-radius: var(--_rounded);
		corner-shape: var(--_smoothed);
		box-shadow:
			0 0 0 var(--_edge) var(--k-colour-outline),
			inset 0 0 0 var(--_edge) var(--k-colour-outline);
	}
	.bar {
		width: calc(var(--_shades) * 10px + (var(--_shades) - 1) * var(--_gap));
		/* A share of its height, as a square's is, where 20% would be of its width as well. */
		border-radius: var(--_shape, min(2px, var(--k-shape-extra-small)));
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
