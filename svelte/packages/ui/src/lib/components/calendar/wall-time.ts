import { daysUntil, plusDays } from '../../locale/date-maths.ts';
import type { LocalDate, LocalDateTime, LocalTime } from '../../locale/date-time.ts';

// The calendar's arithmetic, in whole minutes on the reader's clock.
//
// A day is 24 rows whatever the clocks did that night, so every place, step and
// snap is a count of minutes on that clock from the start of 1970, and back. There
// is no time zone in it anywhere: an hour that a clock skipped is still a row, and
// a meeting moved to ten o'clock is at ten o'clock. Compose does the same sums, and
// `design/fixtures/event-layout.json` holds the two to each other.

export const minutesPerDay = 1440;
export const daysPerWeek = 7;

const epoch: LocalDate = { year: 1970, month: 1, day: 1 };

/** A day as days since the first of 1970. */
export const epochDay = (date: LocalDate): number => daysUntil(epoch, date);
export const dateOfDay = (day: number): LocalDate => plusDays(epoch, day);

export const minuteOfDay = ({ hour, minute }: LocalTime): number => hour * 60 + minute;
export const timeOfMinute = (minute: number): LocalTime => ({ hour: Math.floor(minute / 60) % 24, minute: minute % 60 });

/** A moment as minutes since the start of 1970, on the same clock. */
export const epochMinute = (at: LocalDateTime): number => epochDay(at) * minutesPerDay + minuteOfDay(at);

export function momentOf(minutes: number): LocalDateTime {
	const day = Math.floor(minutes / minutesPerDay);
	return { ...dateOfDay(day), ...timeOfMinute(minutes - day * minutesPerDay) };
}

/** Down to the step at or before it. */
export const floorTo = (minutes: number, step: number): number => Math.floor(minutes / step) * step;
/** To the nearest step, halves up. */
export const roundTo = (minutes: number, step: number): number => floorTo(minutes + Math.floor(step / 2), step);

const between = (value: number, low: number, high: number) => Math.min(Math.max(value, low), high);

/**
 * Where an event's end can be dragged to: within the day its last minute is on,
 * from a step after its start, or after that day's midnight, to the day's own. A
 * resize changes how long it is on its day. Carrying it onto the next is a move.
 */
export function resizedEnd(start: number, end: number, proposed: number, step: number): number {
	const day = floorTo(end > start ? end - 1 : start, minutesPerDay);
	const lower = Math.max(start, day) + step;
	return between(proposed, lower, Math.max(day + minutesPerDay, lower));
}

/** Where its start can be dragged to: within the day it starts on, a step before its end at the latest. */
export function resizedStart(start: number, end: number, proposed: number, step: number): number {
	const day = floorTo(start, minutesPerDay);
	const upper = Math.min(end, day + minutesPerDay) - step;
	return between(proposed, Math.min(day, upper), upper);
}

/** A bar's end moved by whole days, and no nearer than a step to its start. */
export const barEnd = (start: number, end: number, by: number, step: number): number => Math.max(end + by, start + step);

/**
 * Where a carried event can start, on the day whose midnight is `day`. One that
 * fits in a day keeps all of it there. One that runs past midnight already, or is
 * longer than a day, keeps its start there.
 */
export function movedStart(proposed: number, length: number, day: number, oneDay: boolean, step: number): number {
	// A step from midnight at least, or one with no length would go on to the next day.
	const latest = oneDay && length <= minutesPerDay ? day + minutesPerDay - Math.max(length, step) : day + minutesPerDay - step;
	return between(proposed, day, Math.max(day, latest));
}

/** The day its last minute is on: one that ends at midnight ends the day before. */
export const lastDayOf = (start: number, end: number): number => Math.floor((end > start ? end - 1 : start) / minutesPerDay);

/** Whether all of it is on one day. */
export const onOneDay = (start: number, end: number): boolean => lastDayOf(start, end) === Math.floor(start / minutesPerDay);

/** Whether it is midnight to midnight, a day or more of it. */
export const wholeDays = (start: number, end: number): boolean => end > start && start % minutesPerDay === 0 && end % minutesPerDay === 0;
