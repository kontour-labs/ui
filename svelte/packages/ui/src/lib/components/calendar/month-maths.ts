import type { LocalDate } from '../../locale/date-time.ts';
import type { CalendarPeriods } from './periods.ts';
import { dateOfDay, daysPerWeek, epochDay } from './wall-time.ts';

/** How many weeks a month shows at once: a whole one, however it falls. */
export const weeksInView = 6;
/** The fewest, zoomed all the way in. */
export const fewestWeeks = 3;
const mostLines = 3;
/** How many events a day keeps room for before they are given more lines each. */
const leastEvents = 3;
/** So that rounding doesn't lose a line that exactly fits. */
const slack = 0.001;

/** What a month's rows are measured from, in pixels. */
export interface MonthSizes {
	/** The box the weeks scroll in. */
	viewport: number;
	/** A date, with what is round it. */
	date: number;
	/** A line of an event. */
	line: number;
	/** What is above it, and below. */
	pad: number;
}

/** A date and one event: no row is shorter, however little room there is. */
export const leastRow = ({ date, line, pad }: MonthSizes): number => date + line + pad * 2;

/** The most weeks that leave each its date and an event. */
export const mostWeeksIn = (sizes: MonthSizes): number => Math.max(Math.min(weeksInView, Math.floor(sizes.viewport / leastRow(sizes))), fewestWeeks);

/** How tall a week is, in whole pixels, with this many of them. */
export const rowHeight = (sizes: MonthSizes, weeks: number): number => Math.max(Math.floor(sizes.viewport / weeks), leastRow(sizes), 1);

/** How many lines each event has in a row this tall: as many, up to three, as leave room for three events. */
export function eventLines(row: number, { date, line, pad }: MonthSizes): number {
	for (let lines = mostLines; lines > 1; lines--) if (Math.floor((row - date) / (lines * line + pad * 2)) >= leastEvents) return lines;
	return 1;
}

/**
 * How tall an event is with this many weeks: at a whole number of them, as many
 * lines as there is room for, and between two, as far from one's height to the
 * other's as the row is. So under two fingers it grows with its week, and doesn't
 * wait until they let go and jump.
 */
export function eventHeight(sizes: MonthSizes, weeks: number, most: number): number {
	const at = (whole: number) => eventLines(rowHeight(sizes, whole), sizes) * sizes.line + sizes.pad * 2;
	const held = Math.min(Math.max(weeks, fewestWeeks), Math.max(fewestWeeks, most));
	const fewer = Math.floor(held);
	const more = Math.min(fewer + 1, Math.max(fewestWeeks, most));
	if (more <= fewer) return at(fewer);
	const [tall, short] = [rowHeight(sizes, fewer), rowHeight(sizes, more)];
	const share = tall === short ? 0 : Math.min(Math.max((rowHeight(sizes, held) - short) / (tall - short), 0), 1);
	return at(more) + (at(fewer) - at(more)) * share;
}

/** How many lines of an event fit in one this tall. */
export const linesIn = (height: number, { line, pad }: MonthSizes): number =>
	line > 0 ? Math.min(Math.max(Math.floor((height - pad * 2) / line + slack), 1), mostLines) : 1;

/**
 * Where the first row goes for what was at `from` to be at `to`, as each row goes
 * from `old` tall to `next`. `top` is where it is now, in rows. The two places
 * differ when the fingers move together as well as apart.
 */
export const zoomAnchor = (top: number, from: number, to: number, old: number, next: number): number =>
	old > 0 && next > 0 ? top + from / old - to / next : top;

/**
 * The week to bring to the top for a date's month: its first, unless that leaves
 * the date's own week off the bottom, with only a few weeks on screen.
 */
export function weekForMonth(periods: CalendarPeriods, date: LocalDate, weeks: number): number {
	const first = periods.weekOf(epochDay({ ...date, year: date.year, month: date.month, day: 1 }));
	return Math.max(first, periods.weekOf(epochDay(date)) - (Math.max(weeks, 1) - 1));
}

/**
 * Which month most of the days on screen are in, as `CalendarPeriods.indexOf` has
 * it. `current` stays until another has `margin` days more, so that a scroll that
 * ends on an even split doesn't flick between the two. `place` is the week at the
 * top, and how far into it, and `weeks` how many there are on screen.
 */
export function dominantMonth(periods: CalendarPeriods, place: number, weeks: number, current: number, margin: number = daysPerWeek / 2): number {
	const shares = new Map<number, number>();
	for (let week = Math.floor(place); week < place + weeks; week++) {
		const shown = Math.min(week + 1, place + weeks) - Math.max(week, place);
		if (shown <= 0) continue;
		for (let column = 0; column < daysPerWeek; column++) {
			const month = periods.indexOf(dateOfDay(periods.startOfWeek(week) + column), 'month');
			shares.set(month, (shares.get(month) ?? 0) + shown);
		}
	}
	let [best, days] = [current, shares.get(current) ?? 0];
	const enough = days + margin;
	for (const [month, share] of shares) if (share > days && share > enough) [best, days] = [month, share];
	return best;
}
