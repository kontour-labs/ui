import { untrack } from 'svelte';
import { compareDates, daysInMonth, plusDays } from '../../locale/date-maths.ts';
import type { DayOfWeek, LocalDate, LocalTime } from '../../locale/date-time.ts';
import type { LocaleFormats } from '../../locale/locale-formats.ts';
import { enclosingTheme } from '../../theme/context.svelte.ts';
import { currentDate } from '../datetime/current-date.ts';
import { fewestWeeks, weeksInView } from './month-maths.ts';
import { allViews, CalendarPeriods, mostWeeks, offered, type CalendarView, type DateRange } from './periods.ts';
import { dateOfDay, epochDay } from './wall-time.ts';

export interface EventCalendarOptions {
	/**
	 * The day it opens on. Today where it is left out, which on a server is the
	 * server's day and may not be the reader's: see `currentDate`.
	 */
	initialDate?: LocalDate;
	/** The view it opens in. `month`, unless it is given. */
	initialView?: CalendarView;
	/** Where the hours open. Eight in the morning, the start of a working day. */
	initialScrollTime?: LocalTime;
	/** Which day a week starts on. The reader's own, from the theme, where it is left out. */
	firstDayOfWeek?: DayOfWeek;
	/** How many weeks the week view has side by side, from 1 to 6. */
	initialWeekCount?: number;
}

/** What the calendar that has the state tells it. */
export interface CalendarTold {
	readonly views: readonly CalendarView[];
	readonly today: LocalDate | undefined;
	readonly formats: LocaleFormats;
}

/** One press of Today: `paged` is whether it was off in another period. */
export interface TodayRequest {
	readonly paged: boolean;
}

function themeFormats(): (() => LocaleFormats) | undefined {
	try {
		const theme = enclosingTheme();
		return theme && (() => theme.formats);
	} catch {
		// Made outside a component, which has no theme round it.
		return undefined;
	}
}

/**
 * What an `EventCalendar` is showing: the day it is about, the view, and every
 * date in sight, for loading the events of.
 *
 * ```ts
 * const calendar = new EventCalendarState({ initialView: 'week' });
 * const events = $derived(eventsBetween(calendar.visibleDates));
 * ```
 *
 * Make it while a component is being set up. It takes the theme's first day of
 * the week, which `visibleDates` depends on.
 */
export class EventCalendarState {
	#date = $state.raw<LocalDate>()!;
	#view = $state<CalendarView>('month');
	#weekCount = $state(1);
	/** The day that three days, or several weeks, are counted from. */
	#anchor = $state(0);
	#recounts = $state(0);
	#told = $state.raw<CalendarTold>();
	#today = $state.raw<TodayRequest>();
	/** The weeks a scrolled month has on screen, first and last day. */
	#onScreen = $state.raw<readonly [number, number]>();
	readonly #first: DayOfWeek | undefined;
	readonly #formats: (() => LocaleFormats) | undefined;

	/** Where the hours open, and where they were last left, in minutes, so that a change of view keeps the time in sight. @internal */
	minuteAtTop: number | undefined;
	/** @internal */
	readonly initialScrollTime: LocalTime;
	/** How many weeks the month has on screen. Pinching changes it. @internal */
	monthRows = $state(weeksInView);
	/** The keyboard's place in the hours, in minutes after midnight. Its day is `date`. @internal */
	cursorMinute = $state<number>();
	/** The date a scroll last moved it to, which needn't be scrolled to. @internal */
	scrolledDate: LocalDate | undefined;

	constructor({ initialDate, initialView = 'month', initialScrollTime = { hour: 8, minute: 0 }, firstDayOfWeek, initialWeekCount = 1 }: EventCalendarOptions = {}) {
		requireWeeks(initialWeekCount);
		this.#date = initialDate ?? currentDate();
		this.#view = initialView;
		this.#weekCount = initialWeekCount;
		this.#first = firstDayOfWeek;
		this.#formats = themeFormats();
		this.#anchor = epochDay(this.#date);
		this.initialScrollTime = initialScrollTime;
	}

	/** The day the calendar is about: its period is the one on screen. */
	get date(): LocalDate {
		return this.#date;
	}
	get view(): CalendarView {
		return this.#view;
	}
	/** How many weeks the week view has side by side. */
	get weekCount(): number {
		return this.#weekCount;
	}
	/**
	 * Every date on screen, first to last: load the events of these. A month's are
	 * whole weeks, with the days of the months either side, and wherever it has been
	 * scrolled to.
	 */
	get visibleDates(): DateRange {
		const dates = this.#visible;
		const seen = this.#view === 'month' ? this.#onScreen : undefined;
		if (!seen) return dates;
		const [from, to] = [Math.min(seen[0], epochDay(dates.start)), Math.max(seen[1], epochDay(dates.end))];
		return { start: dateOfDay(from), end: dateOfDay(to) };
	}

	/** Shows a view, about the same day. Three days, or several weeks, start at the day, or its week. */
	show(view: CalendarView): void;
	/**
	 * Shows a date, in a view or in the one there is. A view the calendar doesn't
	 * offer is shown as the nearest it does: a day as three days or a week, a month
	 * as a week.
	 */
	show(date: LocalDate, view?: CalendarView): void;
	show(what: LocalDate | CalendarView, as?: CalendarView): void {
		const [date, asked] = typeof what === 'string' ? [this.#date, what] : [what, as ?? this.#view];
		const view = offered(asked, this.views) ?? this.#view;
		// Counted again only where the view changes. Within it, a move is a page turned.
		const anew = view !== this.#view;
		this.#date = date;
		this.#view = view;
		if (anew) this.#onScreen = undefined;
		if (anew && (view === 'threeDays' || (view === 'week' && this.#weekCount > 1))) this.#recount();
	}

	/** Shows today, in the same view, and points it out. Nothing, while the calendar hasn't been told what today is. */
	showToday(): void {
		const today = this.today;
		if (!today) return;
		const paged = this.periods.indexOf(today, this.#view) !== this.period;
		this.#date = today;
		this.#today = { paged };
	}

	/** Shows this many weeks side by side in the week view, from 1 to 6, starting with the one `date` is in. */
	showWeeks(count: number): void {
		requireWeeks(count);
		this.#weekCount = count;
		this.#recount();
	}

	/** Goes on by so many days, weeks, months or years, whichever the view shows, or back. A month keeps the day where it has it. */
	step(periods: number): void {
		const target = this.periods.startOf(this.period + periods, this.#view);
		const sameDay = (year: number, month: number) => ({ year, month, day: Math.min(this.#date.day, daysInMonth({ year, month })) });
		switch (this.#view) {
			case 'month':
				this.#date = sameDay(target.year, target.month);
				break;
			case 'year':
				this.#date = sameDay(target.year, this.#date.month);
				break;
			case 'schedule':
				// Its first day with anything on comes to the top.
				this.#date = target;
				break;
			default:
				this.#date = dateOfDay(epochDay(target) + epochDay(this.#date) - epochDay(this.periods.startOf(this.period, this.#view)));
		}
	}

	#recount(): void {
		this.#anchor = epochDay(this.#date);
		this.#recounts++;
	}

	// What follows is the calendar's own.

	/** @internal */
	readonly periods: CalendarPeriods = $derived.by(() => new CalendarPeriods(this.#first ?? (this.#told?.formats ?? this.#formats?.())?.conventions.firstDayOfWeek ?? 'monday', this.#weekCount, this.#anchor));
	/** Which of the view's periods it is on. @internal */
	readonly period: number = $derived(this.periods.indexOf(this.#date, this.#view));
	readonly #visible: DateRange = $derived(this.periods.datesOf(this.period, this.#view));

	/** Changes when the periods are counted from another day, which is a cut. @internal */
	get recounts(): number {
		return this.#recounts;
	}
	/** @internal */
	get views(): readonly CalendarView[] {
		return this.#told?.views ?? allViews;
	}
	/** @internal */
	get today(): LocalDate | undefined {
		return this.#told?.today;
	}
	/** @internal */
	get todayRequest(): TodayRequest | undefined {
		return this.#today;
	}
	/** @internal */
	hearsFrom(calendar: CalendarTold): void {
		untrack(() => (this.#told = calendar));
	}

	/**
	 * Three days moved on by some of them, by a swipe that came to rest on a day of
	 * its own. They are counted from a day that much later, so nothing pages.
	 * @internal
	 */
	slideDays(days: number): void {
		if (!days) return;
		this.#date = plusDays(this.#date, days);
		this.#anchor += days;
	}
	/** @internal */
	scrolledTo(date: LocalDate): void {
		this.#date = this.scrolledDate = date;
	}
	/** @internal */
	showsWeeks(first: number, last: number): void {
		const now = this.#onScreen;
		if (!now || now[0] !== first || now[1] !== last) this.#onScreen = [first, last];
	}
	/** @internal */
	zoomTo(rows: number, most: number): void {
		this.monthRows = Math.min(Math.max(rows, fewestWeeks), most);
	}
}

function requireWeeks(count: number): void {
	if (!Number.isInteger(count) || count < 1 || count > mostWeeks) throw new Error(`A week view shows from 1 to ${mostWeeks} weeks, not ${count}.`);
}

/** The same range, whichever objects it is. */
export const sameRange = (a: DateRange, b: DateRange): boolean => compareDates(a.start, b.start) === 0 && compareDates(a.end, b.end) === 0;
