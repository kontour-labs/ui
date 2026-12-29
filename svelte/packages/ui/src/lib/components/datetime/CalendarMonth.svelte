<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { DayOfWeek, LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { DayDecoration, RangePosition } from './calendar-days.ts';

	export interface CalendarMonthProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** Any day of the month to show. */
		month: LocalDate;
		/** Which days are chosen. A question and not a value, since one calendar shows a day and another a dozen. */
		isSelected: (date: LocalDate) => boolean;
		/** Called with the day that was pressed. */
		onSelectedChange: (date: LocalDate) => void;
		/** No day can be chosen. */
		disabled?: boolean;
		/** Whether a day can be chosen. One that can't stays where it is, greyed. */
		isDateSelectable?: (date: LocalDate) => boolean;
		/** Hears a drag from one day to another, each day that it crosses. `from` is where it began, which may be the later. */
		onDragSelect?: (from: LocalDate, to: LocalDate) => void;
		/** Ringed. */
		today?: LocalDate | null;
		/** What to draw on a day besides its number: a fare, a dot, a colour of its own. */
		decorationFor?: (date: LocalDate) => DayDecoration | null | undefined;
		/** Room in every week for a decoration's line. Yes, where there is a `decorationFor`; turn it off for one that only draws dots. */
		showDecorationLine?: boolean;
		/** Where each day is in a range, which joins them in a band. */
		rangePositionOf?: (date: LocalDate) => RangePosition;
		/** How dates are written. The theme's. */
		formats?: LocaleFormats;
		/** The first column. The formats' own, which is the reader's. */
		firstDayOfWeek?: DayOfWeek;
	}
</script>

<script lang="ts">
	import './calendar.css';
	import { untrack } from 'svelte';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { dayOfWeek, daysInMonth, firstOfMonth, isoDate, parseIsoDate, plusDays, sameDate, sameMonth } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { isRtl } from '../selection/track-drag.ts';
	import { columns, startingOn } from './calendar-days.ts';
	import DayCell from './DayCell.svelte';
	import { dayMove, landing } from './day-keys.ts';
	import { MonthDrag } from './month-drag.svelte.ts';
	import WeekdayInitials from './WeekdayInitials.svelte';

	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();

	let {
		month,
		isSelected,
		onSelectedChange,
		disabled = false,
		isDateSelectable = () => true,
		onDragSelect,
		today = null,
		decorationFor,
		showDecorationLine = decorationFor !== undefined,
		rangePositionOf,
		formats = theme.formats,
		firstDayOfWeek = formats.conventions.firstDayOfWeek,
		class: className,
		...rest
	}: CalendarMonthProps = $props();

	const weekFormats = $derived(startingOn(formats, firstDayOfWeek));
	const shape = $derived.by(() => {
		const first = firstOfMonth(month);
		const blanks = weekFormats.conventions.columnOf(dayOfWeek(first));
		const days = daysInMonth(first);
		return { first, blanks, days, rows: Math.ceil((blanks + days) / columns) };
	});
	const cells = $derived(Array.from({ length: shape.days }, (_, at) => plusDays(shape.first, at)));
	const selectable = (date: LocalDate) => !disabled && sameMonth(date, shape.first) && isDateSelectable(date);

	const drag = untrack(
		() =>
			new MonthDrag({
				motion,
				feedback,
				month: () => shape,
				allowed: () => !disabled,
				selectable,
				select: (from, to) => onDragSelect?.(from, to),
			}),
	);

	let weeks = $state<HTMLElement>();
	let focused = $state.raw<LocalDate>();
	const position = (date: LocalDate): RangePosition => rangePositionOf?.(date) ?? 'none';
	const stop = $derived.by(() => {
		if (focused && selectable(focused)) return focused;
		const days = cells.filter(selectable);
		return days.find((it) => isSelected(it) || !['none', 'middle'].includes(position(it))) ?? days.find((it) => sameDate(it, today)) ?? days[0];
	});

	const cellOf = (target: EventTarget | null) => (target instanceof Element ? target.closest<HTMLElement>('[data-date]') : null);
	const dayOf = (target: EventTarget | null) => parseIsoDate(cellOf(target)?.dataset['date'] ?? '');

	function click(event: MouseEvent) {
		const date = dayOf(event.target);
		if (!date) return;
		if (!isSelected(date)) feedback.tap();
		onSelectedChange(date);
	}
	function keydown(event: KeyboardEvent) {
		const from = dayOf(event.target);
		if (!from || !weeks || event.ctrlKey || event.metaKey || event.altKey) return;
		const move = dayMove(event.key, event.shiftKey, from, weekFormats.conventions, isRtl(weeks));
		// Another month is the caller's to show.
		if (!move || move.month) return;
		event.preventDefault();
		const to = landing(move, selectable);
		if (to) weeks.querySelector<HTMLElement>(`[data-date="${isoDate(to)}"]`)?.focus();
	}
	function pointerdown(event: PointerEvent) {
		// Safari leaves a button that is pressed without the focus.
		if (event.pointerType === 'mouse' && event.button === 0) focusFromPress(cellOf(event.target));
	}
</script>

<!--
@component
One month's days, with no header and no way to another month: for a page that
shows three at once, or has its own way of going between them. A `DatePicker` is
what most forms want.

```svelte
<CalendarMonth month={june} isSelected={(date) => sameDate(date, picked)} onSelectedChange={(date) => (picked = date)} {today} />
```

It is as many weeks tall as its month. With the keyboard it is one stop, and the
arrows, Home and End go from day to day.
-->
<!-- svelte-ignore a11y_interactive_supports_focus, a11y_click_events_have_key_events -->
<div
	aria-label={formats.monthAndYear(shape.first)}
	{...rest}
	role="grid"
	tabindex="-1"
	class={['k-calendar', 'month', className]}
	aria-multiselectable={rangePositionOf || onDragSelect ? true : undefined}
	aria-disabled={disabled || undefined}
	onclick={(event) => {
		rest.onclick?.(event);
		click(event);
	}}
	onkeydown={(event) => {
		rest.onkeydown?.(event);
		keydown(event);
	}}
	onpointerdown={(event) => {
		rest.onpointerdown?.(event);
		pointerdown(event);
	}}
	onfocusin={(event) => {
		rest.onfocusin?.(event);
		focused = dayOf(event.target);
	}}
	onfocusout={(event) => {
		rest.onfocusout?.(event);
		if (!weeks?.contains(event.relatedTarget as Node | null)) focused = undefined;
	}}
>
	<div class="k-calendar-room" role="presentation">
		<WeekdayInitials formats={weekFormats} {disabled} />
		<div
			bind:this={weeks}
			class="k-calendar-weeks"
			role="rowgroup"
			data-lined={showDecorationLine ? '' : undefined}
			data-draws={onDragSelect ? '' : undefined}
			{@attach onDragSelect && drag.attach}
		>
			{#each { length: shape.rows }, row (row)}
				{const band = $derived(drag.band(row))}
				<div class="week" role="row">
					{#if band}<span class="band" role="presentation" style:inset-inline="{(band[0] / columns) * 100}% {(1 - band[1] / columns) * 100}%"></span>{/if}
					{#each { length: columns }, column (column)}
						{const date = $derived(cells[row * columns + column - shape.blanks])}
						{#if date}
							<DayCell
								{date}
								{formats}
								selected={isSelected(date)}
								position={position(date)}
								disabled={!selectable(date)}
								calendarDisabled={disabled}
								today={sameDate(date, today)}
								decoration={decorationFor?.(date)}
								lined={showDecorationLine}
								roundStart={column === 0 || date.day === 1}
								roundEnd={column === 6 || date.day === shape.days}
								stop={sameDate(date, stop)}
								drawn={drag.live}
								travel={sameDate(date, drag.leaning) ? drag.cap : undefined}
							/>
						{:else}
							<span class="blank" role="gridcell"></span>
						{/if}
					{/each}
				</div>
			{/each}
		</div>
	</div>
</div>

<style>
	.month {
		outline: 0;
	}
	[data-draws] {
		touch-action: pan-y;
	}
	.week {
		position: relative;
		display: flex;
		height: var(--_row);
	}
	.blank {
		flex: 1 1 0;
	}
	.band {
		position: absolute;
		inset-block: 1px;
		background-color: var(--k-colour-accent-container);
	}
</style>
