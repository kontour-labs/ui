import { daysInMonth, dayOfWeek, plusDays, plusMonths } from '../../locale/date-maths.ts';
import { days as weekdays } from '../../locale/locale-tag.ts';
import type { DayOfWeek, LocalDate } from '../../locale/date-time.ts';
import { dateOfDay, daysPerWeek, epochDay } from './wall-time.ts';

/**
 * What an `EventCalendar` shows at once. `day`, `threeDays` and `week` are hours,
 * side by side. `month` is boxes, a week to a row. `year` is small months with the
 * busy days marked. `schedule` is the days with something on, one under another.
 */
export type CalendarView = 'day' | 'week' | 'month' | 'year' | 'threeDays' | 'schedule';

/**
 * How the three-day and week views lay their days out. `hours` has each event as
 * tall as its time, with the all-day ones above. `condensed` has no hours, and
 * stacks each day's events in a list that scrolls. A day alone keeps its hours.
 */
export type CalendarDaysStyle = 'hours' | 'condensed';

/** How the header offers the views: side by side, or in a menu from a button that says which is on show. */
export type CalendarSwitcher = 'segmented' | 'dropdown';

/** Days, from one to another, both of them in it. */
export interface DateRange {
	/** The first day, which is in it. */
	readonly start: LocalDate;
	/** The last day, which is in it too. */
	readonly end: LocalDate;
}

export const allViews: readonly CalendarView[] = ['day', 'threeDays', 'week', 'month', 'year', 'schedule'];
/** The most weeks a week view has side by side. */
export const mostWeeks = 6;

/** What to show a view as where it isn't offered, nearest first. */
const near: Record<CalendarView, readonly CalendarView[]> = {
	day: ['threeDays', 'week', 'schedule', 'month'],
	threeDays: ['day', 'week', 'schedule'],
	week: ['threeDays', 'day', 'month', 'schedule'],
	month: ['week', 'schedule', 'year'],
	year: ['month', 'schedule'],
	schedule: ['month', 'week'],
};
export const offered = (view: CalendarView, views: readonly CalendarView[]): CalendarView | undefined =>
	views.includes(view) ? view : near[view].find((it) => views.includes(it));

/** Whether a view's periods are paged sideways through days. */
export const inDays = (view: CalendarView): view is 'day' | 'threeDays' | 'week' => view === 'day' || view === 'threeDays' || view === 'week';

const monthIndex = ({ year, month }: LocalDate) => year * 12 + month - 1;

/**
 * Each view's periods, counted by a number, so that one pager pages them all. A
 * week's pages of more than one week, and three days', are counted from the day the
 * view was shown on, `anchor`, so that a page starts there.
 */
export class CalendarPeriods {
	readonly firstDayOfWeek: DayOfWeek;
	readonly weekCount: number;
	/** In days since 1970. */
	readonly anchor: number;
	/** The first day after the start of 1970 that starts a week. */
	readonly #weekZero: number;
	readonly #anchorWeek: number;

	constructor(firstDayOfWeek: DayOfWeek, weekCount = 1, anchor = 0) {
		this.firstDayOfWeek = firstDayOfWeek;
		this.weekCount = weekCount;
		this.anchor = anchor;
		this.#weekZero = (weekdays.indexOf(firstDayOfWeek) - weekdays.indexOf(dayOfWeek(dateOfDay(0))) + daysPerWeek) % daysPerWeek;
		this.#anchorWeek = weekCount === 1 ? 0 : this.weekOf(anchor);
	}

	/** Which week a day is in, one week at a time. */
	weekOf(day: number): number {
		return Math.floor((day - this.#weekZero) / daysPerWeek);
	}
	/** The first day of one. */
	startOfWeek(week: number): number {
		return this.#weekZero + week * daysPerWeek;
	}
	weekStart(day: number): number {
		return this.startOfWeek(this.weekOf(day));
	}

	/** Which of a view's periods a date is in. */
	indexOf(date: LocalDate, view: CalendarView): number {
		switch (view) {
			case 'day':
				return epochDay(date);
			case 'week':
				return Math.floor((this.weekOf(epochDay(date)) - this.#anchorWeek) / this.weekCount);
			case 'threeDays':
				return Math.floor((epochDay(date) - this.anchor) / 3);
			case 'year':
				return date.year;
			default:
				return monthIndex(date);
		}
	}

	/** The first day of one. */
	startOf(index: number, view: CalendarView): LocalDate {
		switch (view) {
			case 'day':
				return dateOfDay(index);
			case 'week':
				return dateOfDay(this.startOfWeek(this.#anchorWeek + index * this.weekCount));
			case 'threeDays':
				return dateOfDay(this.anchor + index * 3);
			case 'year':
				return { year: index, month: 1, day: 1 };
			default:
				return { year: Math.floor(index / 12), month: (((index % 12) + 12) % 12) + 1, day: 1 };
		}
	}

	/** How many days a view has side by side. */
	daysIn(view: CalendarView): number {
		return view === 'day' ? 1 : view === 'threeDays' ? 3 : daysPerWeek * this.weekCount;
	}

	/** Every date a period shows. A month's are whole weeks, with the days either side of it that are drawn. */
	datesOf(index: number, view: CalendarView): DateRange {
		const start = this.startOf(index, view);
		switch (view) {
			case 'day':
			case 'week':
			case 'threeDays':
				return { start, end: plusDays(start, this.daysIn(view) - 1) };
			case 'month': {
				const last = epochDay({ ...start, day: daysInMonth(start) });
				return { start: dateOfDay(this.weekStart(epochDay(start))), end: dateOfDay(this.weekStart(last) + daysPerWeek - 1) };
			}
			case 'year':
				return { start, end: { year: start.year, month: 12, day: 31 } };
			case 'schedule':
				// The month before, to scroll back into, and the two after.
				return { start: plusMonths(start, -1), end: plusDays(plusMonths(start, 3), -1) };
		}
	}
}
