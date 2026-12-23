import type { LocalDateTime } from '../../locale/date-time.ts';
import type { LocaleFormats } from '../../locale/locale-formats.ts';
import type { Strings } from '../../theme/generated/strings.ts';
import type { CalendarEvent } from './calendar-event.ts';
import type { EventCalendarState } from './event-calendar-state.svelte.ts';
import type { CalendarView } from './periods.ts';
import { dateOfDay, epochDay, epochMinute, lastDayOf, timeOfMinute } from './wall-time.ts';

/**
 * How many days after its first an event ends, for the "+1" after its end. One
 * that ends at the midnight that closes its first day has none: it is on that day,
 * and drawn there. A later midnight is its own date's.
 */
export function daysOn(start: LocalDateTime, end: LocalDateTime): number {
	const days = epochDay(end) - epochDay(start);
	return days === 1 && end.hour === 0 && end.minute === 0 ? 0 : Math.max(days, 0);
}

/** An event's times in three parts, the middle one raised: `22:30 – 06:15`, `+1`, and what a translation puts after the end. */
export function eventTimes(start: LocalDateTime, end: LocalDateTime, formats: LocaleFormats, strings: Strings): readonly [string, string, string] {
	const to = formats.time(end);
	const range = strings.timeRange(formats.time(start), to);
	const days = daysOn(start, end);
	if (!days) return [range, '', ''];
	const found = range.lastIndexOf(to);
	const at = found < 0 ? range.length : found + to.length;
	return [range.slice(0, at), strings.endDayOffset(formats.quantity(days)), range.slice(at)];
}

/** The same as a screen reader is told them, which would read a "+2" as "plus two": `09:00 – 17:00, 2 days later`. */
function spokenTimes(start: LocalDateTime, end: LocalDateTime, formats: LocaleFormats, strings: Strings): string {
	const to = formats.time(end);
	const days = daysOn(start, end);
	return strings.timeRange(formats.time(start), days ? strings.endDaysLater(to, formats.quantity(days)) : to);
}

/** Its day or its days, and its times or that it is all day: what it is called by, and what is said once it has moved. */
export function eventWhen(start: LocalDateTime, end: LocalDateTime, allDay: boolean, formats: LocaleFormats, strings: Strings): string[] {
	const last = lastDayOf(epochMinute(start), epochMinute(end));
	const from = formats.date(start, 'full');
	return [
		last === epochDay(start) ? from : strings.timeRange(from, formats.date(dateOfDay(last), 'full')),
		allDay ? strings.allDay : spokenTimes(start, end, formats, strings),
	];
}

/** An event as a screen reader says it. */
export function eventDescription(event: CalendarEvent, formats: LocaleFormats, strings: Strings): string {
	const parts = [event.title, ...eventWhen(event.start, event.end, !!event.allDay, formats, strings)];
	if (event.location) parts.push(event.location);
	return formats.list(parts, 'unit');
}

/** An hour down the side: `9 am`, or `09:00` on a clock that has no am. */
export function hourLabel(hour: number, formats: LocaleFormats): string {
	const whole = formats.time(timeOfMinute(hour * 60));
	return formats.timeLayout.parts.includes('dayPeriod') ? whole.replace(formats.timeLayout.separator + formats.digits(0).repeat(2), '') : whole;
}

export function viewName(view: CalendarView, strings: Strings): string {
	return strings[view];
}

/** The header's title: a day's date, a week's month or two, a month, or a year. */
export function periodTitle(state: EventCalendarState, formats: LocaleFormats, strings: Strings): string {
	switch (state.view) {
		// The weekday is under it, over the hours.
		case 'day':
			return formats.date(state.date, 'long');
		case 'week':
		case 'threeDays': {
			const { start, end } = state.visibleDates;
			const [first, last] = [formats.monthAndYear(start), formats.monthAndYear(end)];
			return first === last ? first : strings.timeRange(first, last);
		}
		case 'year':
			return formats.digits(state.date.year);
		default:
			return formats.monthAndYear(state.date);
	}
}

/** What the header's two arrows do. */
export function stepNames(state: EventCalendarState, strings: Strings): readonly [string, string] {
	switch (state.view) {
		case 'day':
			return [strings.previousDay, strings.nextDay];
		case 'week':
			return state.weekCount === 1 ? [strings.previousWeek, strings.nextWeek] : [strings.previousDays, strings.nextDays];
		case 'threeDays':
			return [strings.previousDays, strings.nextDays];
		case 'year':
			return [strings.previousYear, strings.nextYear];
		default:
			return [strings.previousMonth, strings.nextMonth];
	}
}
