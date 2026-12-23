import { firstOfMonth, sameDate } from '../../locale/date-maths.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import type { Counted } from './calendar-event.ts';
import { dateOfDay, minutesPerDay } from './wall-time.ts';

/** A month's heading. */
export interface ScheduleMonth {
	readonly month: LocalDate;
}
/** A day and what is on it: nothing, for today with nothing planned. */
export interface ScheduleDay {
	readonly day: number;
	readonly date: LocalDate;
	readonly events: readonly Counted[];
}
export type ScheduleItem = ScheduleMonth | ScheduleDay;

/**
 * A schedule's rows from one day to another: each with anything on, and today
 * whether or not, under a heading for each month. An event over several days is on
 * each of them. What takes the whole day is first, and then the rest by their time.
 */
export function scheduleItems(events: readonly Counted[], from: number, to: number, today: number | undefined): ScheduleItem[] {
	const byDay = new Map<number, Counted[]>();
	const on = (day: number) => {
		let list = byDay.get(day);
		if (!list) byDay.set(day, (list = []));
		return list;
	};
	for (const at of events) for (let day = Math.max(at.first, from); day <= Math.min(at.last, to); day++) on(day).push(at);
	if (today !== undefined && today >= from && today <= to) on(today);

	const items: ScheduleItem[] = [];
	let month: LocalDate | undefined;
	for (const day of [...byDay.keys()].sort((a, b) => a - b)) {
		const date = dateOfDay(day);
		const first = firstOfMonth(date);
		if (!sameDate(first, month)) items.push({ month: (month = first) });
		const sorted = byDay.get(day)!.sort((a, b) => Number(a.timed) - Number(b.timed) || a.from - b.from || (a.event.title < b.event.title ? -1 : a.event.title > b.event.title ? 1 : 0));
		items.push({ day, date, events: sorted });
	}
	return items;
}

/** The row to scroll to for a day: its month's heading for the first of one, or else the first from it on. */
export function scheduleRowFor(items: readonly ScheduleItem[], day: number): number {
	const date = dateOfDay(day);
	const at = items.findIndex((it) => ('month' in it ? date.day === 1 && sameDate(it.month, date) : it.day >= day));
	return at >= 0 ? at : Math.max(items.length - 1, 0);
}

/** What a schedule says of when an event is, on one of its days: its times, that it has all of the day, or when it ends. */
export function scheduledOn(at: Counted, day: number): 'allDay' | 'times' | 'until' {
	if (at.event.allDay) return 'allDay';
	if (day <= at.first) return 'times';
	return day >= at.last && at.to !== (day + 1) * minutesPerDay ? 'until' : 'allDay';
}
