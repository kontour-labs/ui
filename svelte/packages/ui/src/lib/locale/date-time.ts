// Dates and times as the library takes them.
//
// A date here is three numbers, and not JavaScript's `Date`, which is a moment:
// the same `Date` is Friday in Perth and Thursday in London, so a page drawn on
// a server and again in a browser can disagree about what day it is. What is
// wanted for this is `Temporal.PlainDate`, which isn't in every browser yet.
// These are the part of it that is needed, by the same names, so a `PlainDate`
// is a `LocalDate` already and can be passed as one, as can what most date
// libraries make. A plain object also goes through JSON and a `load` function
// as it is, which neither a class nor a `Date` does.

/** A day of the calendar, with no time and no time zone: `{ year: 2026, month: 6, day: 5 }`. A `Temporal.PlainDate` is one. */
export interface LocalDate {
	/** The year in full, 2026. */
	readonly year: number;
	/** From 1, as people count them, and not from 0 as `Date` does. */
	readonly month: number;
	/** The day of the month, from 1. */
	readonly day: number;
}

/** A time of day, with no date and no time zone: `{ hour: 14, minute: 5 }`. A `Temporal.PlainTime` is one. */
export interface LocalTime {
	/** From 0 to 23, whatever clock it is shown on. */
	readonly hour: number;
	/** From 0 to 59. */
	readonly minute: number;
}

/** A day and a time of it, with no time zone: `{ year: 2026, month: 6, day: 5, hour: 14, minute: 5 }`. A `Temporal.PlainDateTime` is one, and it is a `LocalDate` and a `LocalTime` both. */
export interface LocalDateTime extends LocalDate, LocalTime {}

/** A day of the week. By name, since `Date` counts them from Sunday and nearly everything else from Monday. */
export type DayOfWeek = 'monday' | 'tuesday' | 'wednesday' | 'thursday' | 'friday' | 'saturday' | 'sunday';

/** For `Intl`, which only takes a `Date`: noon of the day in UTC, always formatted in UTC. */
export function utc({ year, month, day }: LocalDate, { hour, minute }: LocalTime = { hour: 12, minute: 0 }): Date {
	const date = new Date(0);
	// `Date.UTC` reads the year 26 as 1926.
	date.setUTCFullYear(year, month - 1, day);
	date.setUTCHours(hour, minute);
	return date;
}
