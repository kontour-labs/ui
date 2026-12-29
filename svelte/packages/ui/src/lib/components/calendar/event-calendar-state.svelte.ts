import type { DayOfWeek, LocalDate, LocalTime } from '../../locale/date-time.ts';
import { InnerCalendar } from './inner-calendar.svelte.ts';
import type { CalendarView, DateRange } from './periods.ts';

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

let inside: (state: EventCalendarState) => InnerCalendar;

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
	readonly #inner: InnerCalendar;

	static {
		inside = (state) => state.#inner;
	}

	constructor({ initialDate, initialView = 'month', initialScrollTime, firstDayOfWeek, initialWeekCount = 1 }: EventCalendarOptions = {}) {
		this.#inner = new InnerCalendar({ initialDate, initialView, initialScrollTime, firstDayOfWeek, initialWeekCount });
	}

	/** The day the calendar is about: its period is the one on screen. */
	get date(): LocalDate {
		return this.#inner.date;
	}
	get view(): CalendarView {
		return this.#inner.view;
	}
	/** How many weeks the week view has side by side. */
	get weekCount(): number {
		return this.#inner.weekCount;
	}
	/**
	 * Every date on screen, first to last: load the events of these. A month's are
	 * whole weeks, with the days of the months either side, and wherever it has been
	 * scrolled to.
	 */
	get visibleDates(): DateRange {
		return this.#inner.visibleDates;
	}

	/**
	 * Shows a view, about the same day. Three days, or several weeks, start at the day, or its week.
	 *
	 * @param view The view to change to.
	 */
	show(view: CalendarView): void;
	/**
	 * Shows a date, in a view or in the one there is. A view the calendar doesn't
	 * offer is shown as the nearest it does: a day as three days or a week, a month
	 * as a week.
	 *
	 * @param date The day to go to: the period on screen becomes the one it is in.
	 * @param view The view to show it in, which stays as it is unless given.
	 */
	show(date: LocalDate, view?: CalendarView): void;
	show(date: LocalDate | CalendarView, view?: CalendarView): void {
		if (typeof date === 'string') this.#inner.show(date);
		else this.#inner.show(date, view);
	}
	/** Shows today, in the same view, and points it out. Nothing, while the calendar hasn't been told what today is. */
	showToday(): void {
		this.#inner.showToday();
	}
	/**
	 * Shows this many weeks side by side in the week view, from 1 to 6, starting with the one `date` is in.
	 *
	 * @param count How many weeks, from 1 to 6. Anything else throws.
	 */
	showWeeks(count: number): void {
		this.#inner.showWeeks(count);
	}
	/**
	 * Goes on by so many days, weeks, months or years, whichever the view shows, or back. A month keeps the day where it has it.
	 *
	 * @param periods How many days, weeks, months or years to move by. Negative goes back.
	 */
	step(periods: number): void {
		this.#inner.step(periods);
	}
}

/** The rest of a state, for the calendar and its parts. */
export const insideCalendar = (state: EventCalendarState): InnerCalendar => inside(state);
