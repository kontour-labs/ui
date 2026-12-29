import type { DayOfWeek } from './date-time.ts';
import { days } from './locale-tag.ts';

/**
 * Which numbers a clock shows: `h12` is 1 to 12 with a day period, as English
 * writes it, `h11` is 0 to 11, as Japanese does, `h23` is the 24-hour clock from
 * 0, and `h24` runs from 1 to 24 and is rare.
 */
export type HourCycle = 'h11' | 'h12' | 'h23' | 'h24';

/** The order a date's day, month and year are written in. */
export type DateOrder = 'dayMonthYear' | 'monthDayYear' | 'yearMonthDay';

/** What `DateTimeConventions` is made of. */
export interface Conventions {
	/** Whether hours go to 23, or to 12 twice. */
	hourCycle?: HourCycle;
	/** Which of the day, the month and the year comes first. */
	dateOrder?: DateOrder;
	/** The day a calendar's weeks start on. */
	firstDayOfWeek?: DayOfWeek;
}

/**
 * The three conventions people most often change about dates and times.
 *
 * Read from the locale, and changed on their own with
 * `formats.withConventions({ hourCycle: 'h23' })`. `dateOrder` is the order a
 * date is *picked* in, and for the library's English the order it is written
 * in. Other languages write dates in patterns of their own, which have it
 * already.
 */
export class DateTimeConventions {
	readonly hourCycle: HourCycle;
	readonly dateOrder: DateOrder;
	readonly firstDayOfWeek: DayOfWeek;

	constructor({ hourCycle = 'h23', dateOrder = 'dayMonthYear', firstDayOfWeek = 'monday' }: Conventions = {}) {
		this.hourCycle = hourCycle;
		this.dateOrder = dateOrder;
		this.firstDayOfWeek = firstDayOfWeek;
	}

	/** Whether the clock runs to 24 rather than twice to 12, and so needs no morning or afternoon beside it. */
	get is24Hour(): boolean {
		return this.hourCycle === 'h23' || this.hourCycle === 'h24';
	}

	/** The days of the week in the order they are shown. */
	weekdays(): DayOfWeek[] {
		const start = days.indexOf(this.firstDayOfWeek);
		return [...days.slice(start), ...days.slice(0, start)];
	}

	/**
	 * How many columns from the first day of the week this one is.
	 *
	 * @param day The day to find.
	 */
	columnOf(day: DayOfWeek): number {
		return this.weekdays().indexOf(day);
	}
}
