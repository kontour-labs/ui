import type { FillPattern } from '../../foundation/fill-pattern.ts';
import type { IconSource } from '../../icons/icon-data.ts';
import { plusDays } from '../../locale/date-maths.ts';
import type { LocalDate, LocalDateTime } from '../../locale/date-time.ts';
import type { Tone } from '../../theme/tone.ts';
import { epochDay, epochMinute, lastDayOf, minutesPerDay } from './wall-time.ts';

/**
 * One thing on an `EventCalendar`: a meeting, a trip, a holiday. A plain object, so
 * that a `load` function can return them.
 *
 * ```ts
 * const standUp: CalendarEvent = {
 * 	id: 1,
 * 	title: 'Stand-up',
 * 	start: { year: 2026, month: 10, day: 14, hour: 9, minute: 0 },
 * 	end: { year: 2026, month: 10, day: 14, hour: 9, minute: 15 },
 * };
 * ```
 *
 * `start` and `end` are times on the reader's clock, and not moments: the calendar
 * draws 24 rows a day whatever the clocks did that night. An app that keeps its
 * events as moments converts them as it hands them over.
 *
 * An event runs up to its `end` and not into it, so one that ends at ten and one
 * that starts at ten don't overlap, and one all day on the 14th ends at the 15th's
 * midnight. `allDayEvent` does that sum.
 */
export interface CalendarEvent {
	/** What it is known by when it changes. A moved event comes back with the same one, and no two have one between them. */
	id: string | number;
	/** What it is called. */
	title: string;
	/** When it starts, by the reader's own clock. It has no time zone. */
	start: LocalDateTime;
	/** Not before `start`. An event with no length, a reminder at nine, is drawn a quarter of an hour tall. */
	end: LocalDateTime;
	/** Whether it is a day or days rather than a time: drawn as a bar across them, above the hours. */
	allDay?: boolean;
	/** Its colour. `accent`, unless it is given. */
	tone?: Tone;
	/** Where it is: read out, and shown under the title where there is room. */
	location?: string;
	/** A line more about it, for an `eventContent` of your own to show. */
	supporting?: string;
	/** Whether it can be moved, made longer or deleted, where the calendar lets any be. `false` for one the app only shows, a public holiday. */
	editable?: boolean;
	/** A glyph before its title, where there is room for both. It is decoration: say what matters in the title. */
	icon?: IconSource;
	/** Hatching over its colour, as a second cue beside it: a tentative meeting among the confirmed ones. Say it in the title too. */
	pattern?: FillPattern;
}

/**
 * An all-day event from one day to another, both of them in it, as people say it:
 * "the 14th to the 16th". One day, where there is no `endDate`.
 */
export function allDayEvent({
	startDate,
	endDate = startDate,
	...rest
}: Omit<CalendarEvent, 'start' | 'end' | 'allDay'> & { /** The first day it is on. */ startDate: LocalDate; /** The last day it is on. The first, where it is left out. */ endDate?: LocalDate }): CalendarEvent {
	const midnight = (date: LocalDate): LocalDateTime => ({ ...plusDays(date, 0), hour: 0, minute: 0 });
	return { ...rest, start: midnight(startDate), end: midnight(plusDays(endDate, 1)), allDay: true };
}

/** Which of its shapes an event is drawn in: a `block` in a day's hours, a `bar` across days, or a `line` in a month's day. */
export type EventPresentation = 'block' | 'bar' | 'line';

/** An event with its times counted, once for as long as it is the same one. */
export interface Counted {
	readonly event: CalendarEvent;
	/** Minutes since the start of 1970. */
	readonly from: number;
	readonly to: number;
	/** Days since then: the first it is on, and the last. */
	readonly first: number;
	readonly last: number;
	/** Whether it goes in the hours, timed and shorter than a day, rather than across the top. */
	readonly timed: boolean;
}

const counts = new WeakMap<CalendarEvent, Counted>();

export function counted(event: CalendarEvent): Counted {
	let known = counts.get(event);
	// One changed where it stands, in a `$state` list, is counted again.
	const from = epochMinute(event.start);
	const to = epochMinute(event.end);
	const timed = !event.allDay && to - from < minutesPerDay;
	if (known && known.from === from && known.to === to && known.timed === timed) return known;
	if (to < from) {
		throw new Error(`EventCalendar: "${event.title}" ends before it starts. An event runs from its start up to its end, so give \`end\` the later of the two.`);
	}
	known = { event, from, to, first: epochDay(event.start), last: lastDayOf(from, to), timed };
	counts.set(event, known);
	return known;
}

/** Whether any of it is from one day to another, both of them in it. One with no length is on the day it is at. */
export const overlaps = ({ from, to }: Counted, firstDay: number, lastDay: number): boolean => {
	const [start, end] = [firstDay * minutesPerDay, (lastDay + 1) * minutesPerDay];
	return from === to ? from >= start && from < end : from < end && to > start;
};
