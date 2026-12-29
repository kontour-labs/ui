<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { dayOfWeek, daysInMonth } from '../../locale/date-maths.ts';
	import type { LocalDate } from '../../locale/date-time.ts';
	import '../../interaction/press.css';
	import '../../theme/tone.css';
	import { press } from '../../interaction/press.ts';
	import type { Tone } from '../../theme/tone.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import { RowScroll } from './row-scroll.svelte.ts';
	import { dateOfDay, daysPerWeek, epochDay } from './wall-time.ts';

	/** The years there are, as many as the month has weeks of. */
	const firstYear = 1900;
	const lastYear = 2199;
	const months = 12;
	/** How many months a row may hold, for the server to leave out those above whichever the reader's screen has. */
	const widths = [1, 2, 3, 4];

	const scope = useCalendar('The year');
	const { given } = scope;
	const { state: calendar } = given;

	const weekStart = $derived(calendar.periods.weekStart(epochDay(calendar.date)));
	const weekdays = $derived(Array.from({ length: daysPerWeek }, (_, index) => dayOfWeek(dateOfDay(weekStart + index))));
	const today = $derived(given.now && epochDay(given.now));

	const yearAt = (date: LocalDate) => Math.min(Math.max(date.year, firstYear), lastYear) - firstYear;
	const rows = untrack(
		() =>
			new RowScroll({
				count: lastYear - firstYear + 1,
				opening: yearAt(calendar.date),
				inView: 2,
				beyond: 1,
				far: 2,
				seen: (place, going) => untrack(() => seen(place, going)),
			}),
	);
	let focused = $state<number>();
	const drawn = $derived(rows.drawn([focused]));
	let scroller: HTMLElement;

	/** The year most on screen is the one the calendar is about, once there is a quarter of a screen more of it. */
	function seen(place: number, going: boolean) {
		if (going) return;
		const now = yearAt(calendar.date);
		const share = (row: number) => Math.max(0, Math.min(row + 1, place + rows.inView) - Math.max(row, place));
		let best = now;
		for (let row = Math.floor(place); row < place + rows.inView; row++) if (share(row) > share(best)) best = row;
		if (best === now || share(best) - share(now) <= rows.inView / 4) return;
		const year = firstYear + best;
		const { month, day } = calendar.date;
		calendar.scrolledTo({ year, month, day: Math.min(day, daysInMonth({ year, month })) });
	}

	/** Where a month is down its year, and how tall it is, as a part of it. Every year is the same. */
	function within(month: number): readonly [number, number] {
		const element = scroller.querySelector<HTMLElement>(`[data-month="${month}"]`);
		if (!element || !rows.row) return [0, 0];
		// The first row has the year over it.
		const top = element.offsetTop === scroller.querySelector<HTMLElement>('[data-month="1"]')!.offsetTop ? 0 : element.offsetTop;
		return [top / rows.row, (element.offsetTop + element.offsetHeight - top) / rows.row];
	}

	let request = untrack(() => calendar.todayRequest);
	$effect(() => {
		const { date, todayRequest } = calendar;
		untrack(() => {
			const asked = todayRequest !== request;
			request = todayRequest;
			if ((!asked && date === calendar.scrolledDate) || !rows.row) return;
			const [top, height] = within(date.month);
			const target = yearAt(date) + top;
			const shown = target >= rows.place - 0.001 && target + height <= rows.place + rows.inView + 0.001;
			if (!shown) void rows.go(target, scope.motion.reduceMotion);
		});
	});

	const measures: Attachment<HTMLElement> = (element) =>
		untrack(() =>
			rows.attach(
				element,
				() => element.querySelector<HTMLElement>('.year')?.offsetHeight ?? 0,
				() => {
					// The row's height is being found out, and this is a part of it.
					const height = element.querySelector<HTMLElement>('.year')!.offsetHeight;
					const month = element.querySelector<HTMLElement>(`.year [data-month="${calendar.date.month}"]`)!;
					const first = element.querySelector<HTMLElement>('.year [data-month="1"]')!;
					return rows.opening + (month.offsetTop === first.offsetTop ? 0 : month.offsetTop / height);
				},
			),
		);

	/** Every busy day, in the colour of the first thing on it. */
	const busy = $derived.by(() => {
		const marks = new Map<number, Tone>();
		const { all } = scope;
		const [least, most] = [epochDay({ year: firstYear, month: 1, day: 1 }), epochDay({ year: lastYear, month: 12, day: 31 })];
		for (const { event, first, last } of [...all].sort((a, b) => a.from - b.from))
			for (let day = Math.max(first, least); day <= Math.min(last, most); day++) if (!marks.has(day)) marks.set(day, event.tone ?? 'accent');
		return marks;
	});
	function busyDays(first: number, length: number): number {
		let count = 0;
		for (let day = first; day < first + length; day++) if (busy.has(day)) count++;
		return count;
	}

	/** Which widths of row have a month above the one it opens on. */
	const above = (month: number) => widths.filter((width) => Math.floor((month - 1) / width) < Math.floor((calendar.date.month - 1) / width)).join(' ') || undefined;

	function click(event: MouseEvent) {
		const day = event.target instanceof Element ? event.target.closest<HTMLElement>('[data-day]')?.dataset['day'] : undefined;
		if (day !== undefined && !given.disabled) calendar.show(dateOfDay(Number(day)), 'day');
	}
</script>

<!--
Small months, as many to a row as fit, through three centuries of years. A month's
name opens it, for the keyboard and a screen reader too, which reach its days there.
-->
<div
	class="room"
	onfocusin={(event) => {
		const year = (event.target as HTMLElement).closest<HTMLElement>('[data-year]')?.dataset['year'];
		focused = year === undefined ? undefined : Number(year) - firstYear;
	}}
	onfocusout={(event) => {
		if (!event.currentTarget.contains(event.relatedTarget as Node | null)) focused = undefined;
	}}
>
	<!-- A month's days are for a pointer: its name is the control. -->
	<!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions -->
	<div
		bind:this={scroller}
		class="scroller"
		tabindex="-1"
		data-off={given.disabled ? '' : undefined}
		data-live={rows.live && rows.row ? '' : undefined}
		style:--_row={rows.row ? `${rows.row}px` : undefined}
		onclick={click}
		{@attach measures}
	>
		<!-- As tall as what is in it, until there is a height for a year. -->
		<div class="years" style:height="calc(var(--_row) * {rows.count})">
			{#each drawn as { at, row } (row)}
				{const year = $derived(firstYear + row)}
				{const opens = $derived(!rows.live && row === rows.opening)}
				<div class="year" data-year={year} style:top="calc(var(--_row, 0px) * {at})">
					<h2 class="name" data-above={opens ? above(1) : undefined}>{given.formats.digits(year)}</h2>
					{#each { length: months }, index (index)}
						{const month = $derived(index + 1)}
						{const date = $derived({ year, month, day: 1 })}
						{const first = $derived(epochDay(date))}
						{const length = $derived(daysInMonth(date))}
						{const count = $derived(busyDays(first, length))}
						<div class="month" data-month={month} data-above={opens ? above(month) : undefined}>
							<h3>
								<button
									type="button"
									class="title k-press k-focus-ring"
									disabled={given.disabled}
									aria-label={count ? given.formats.list([given.formats.monthAndYear(date), given.strings.eventCount(given.formats.quantity(count))], 'unit') : given.formats.monthAndYear(date)}
									onclick={() => calendar.show(date, 'month')}
									{@attach press}
								>
									{given.formats.monthName(month, 'wide')}
								</button>
							</h3>
							<div class="days" aria-hidden="true">
								{#each weekdays as weekday (weekday)}<span class="initial">{given.formats.weekdayName(weekday, 'narrow')}</span>{/each}
								{#each { length }, index (index)}
									{const day = $derived(first + index)}
									{const tone = $derived(busy.get(day))}
									<span class="day" style:grid-column-start={index ? undefined : weekdays.indexOf(dayOfWeek(date)) + 1} data-day={day}>
										<span class={['number', day === today && 'k-event-number']} data-today={day === today ? '' : undefined} data-flash={day === today && scope.flash ? '' : undefined}>
											{given.formats.integer(index + 1)}
										</span>
										{#if tone}<i data-k-tone={tone}></i>{/if}
									</span>
								{/each}
							</div>
						</div>
					{/each}
				</div>
			{/each}
		</div>
		<span class="probe" data-probe></span>
	</div>
</div>

<style>
	.room {
		position: relative;
		flex: 1 1 40rem;
		min-height: 0;
		container-type: inline-size;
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
	.years {
		position: relative;
	}
	.year {
		box-sizing: border-box;
		width: 100%;
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-md) var(--k-spacing-sm);
		padding-bottom: var(--k-spacing-md);
	}
	.scroller[data-live] .year {
		position: absolute;
		inset-inline: 0;
	}
	/* As wide as a date picker's month, or wider. */
	@container (width >= 616px) {
		.year {
			grid-template-columns: repeat(2, minmax(0, 1fr));
		}
	}
	@container (width >= 924px) {
		.year {
			grid-template-columns: repeat(3, minmax(0, 1fr));
		}
	}
	@container (width >= 1232px) {
		.year {
			grid-template-columns: repeat(4, minmax(0, 1fr));
		}
	}
	/* Before there is a script to scroll it, it starts at the month it is about. */
	@container (width < 616px) {
		[data-above~='1'] {
			display: none;
		}
	}
	@container (616px <= width < 924px) {
		[data-above~='2'] {
			display: none;
		}
	}
	@container (924px <= width < 1232px) {
		[data-above~='3'] {
			display: none;
		}
	}
	@container (width >= 1232px) {
		[data-above~='4'] {
			display: none;
		}
	}
	.probe {
		position: absolute;
		width: 1em;
		height: 1em;
		visibility: hidden;
		pointer-events: none;
	}
	.name {
		grid-column: 1 / -1;
		margin: 0;
		padding: var(--k-spacing-sm) var(--k-spacing-xs) 0;
		font: var(--k-type-title-large-weight) var(--k-type-title-large-size) / var(--k-type-title-large-line-height) var(--k-type-title-large-family);
		letter-spacing: var(--k-type-title-large-tracking);
	}
	.month {
		container-type: inline-size;
		display: flex;
		flex-direction: column;
		align-items: center;
	}
	h3 {
		margin: 0;
		font: inherit;
	}
	.title {
		margin: 0;
		border: 0;
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		padding: var(--k-spacing-xxs) var(--k-spacing-xs);
		background: none;
		color: inherit;
		font: var(--k-type-title-small-weight) var(--k-type-title-small-size) / var(--k-type-title-small-line-height) var(--k-type-title-small-family);
		letter-spacing: var(--k-type-title-small-tracking);
		cursor: pointer;
	}
	.title:disabled {
		cursor: default;
		color: var(--k-colour-content-muted);
	}
	.days {
		box-sizing: border-box;
		width: 100%;
		max-width: 308px;
		display: grid;
		grid-template-columns: repeat(7, minmax(0, 1fr));
		/* Six weeks, whether or not the month has them, so that every year is as tall as the next. */
		grid-template-rows: auto repeat(6, max(min(40px, 100cqi / 7), calc(1.4em + 10px)));
		font: var(--k-type-body-medium-weight) var(--k-type-body-medium-size) / var(--k-type-body-medium-line-height) var(--k-type-body-medium-family);
		letter-spacing: var(--k-type-body-medium-tracking);
		user-select: none;
		-webkit-user-select: none;
	}
	.initial {
		padding-block: var(--k-spacing-xxs);
		color: var(--_quiet);
		font: 400 var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		text-align: center;
	}
	.day {
		position: relative;
		display: grid;
		place-items: center;
		cursor: pointer;
	}
	.scroller[data-off] .day {
		cursor: default;
		color: var(--k-colour-content-muted);
	}
	.number[data-today] {
		box-sizing: border-box;
		height: 92%;
		aspect-ratio: 1;
		font: var(--k-type-label-medium-weight) var(--k-type-label-medium-size) / 1 var(--k-type-label-medium-family);
	}
	i {
		position: absolute;
		top: calc(50% + 0.7em + 1px);
		width: 4px;
		height: 4px;
		border-radius: var(--k-shape-pill);
		background: var(--k-tone-solid);
	}
</style>
