import type { LocalDate, LocalDateTime } from '@kontour-labs/ui';
import { dayOfDate } from './days.ts';

/** A moment as a zone's clocks and calendars show it. */
export interface ClockTime extends LocalDateTime {
	readonly second: number;
}

const clocks = new Map<string | undefined, Intl.DateTimeFormat>();

/** The clock of an IANA zone, or this machine's. Kept, since making one is slow and a chart reads hundreds of times off it. */
function clockOf(timeZone: string | undefined): Intl.DateTimeFormat {
	let clock = clocks.get(timeZone);
	if (!clock) {
		const parts = { year: 'numeric', month: 'numeric', day: 'numeric', hour: 'numeric', minute: 'numeric', second: 'numeric' } as const;
		clock = new Intl.DateTimeFormat('en-u-ca-iso8601-nu-latn', { ...parts, hourCycle: 'h23', timeZone });
		clocks.set(timeZone, clock);
	}
	return clock;
}

export function localIn(milliseconds: number, timeZone: string | undefined): ClockTime {
	const read = { year: 0, month: 1, day: 1, hour: 0, minute: 0, second: 0 };
	for (const { type, value } of clockOf(timeZone).formatToParts(Math.round(milliseconds))) {
		if (type in read) read[type as keyof typeof read] = Number(value);
	}
	return read;
}

/** How far ahead of UTC the zone is at a moment, in milliseconds. */
function offsetAt(milliseconds: number, timeZone: string | undefined): number {
	const { hour, minute, second, ...date } = localIn(milliseconds, timeZone);
	const shown = dayOfDate(date) * 86_400_000 + (hour * 3600 + minute * 60 + second) * 1000;
	return shown - Math.floor(milliseconds / 1000) * 1000;
}

/** When a zone's clocks show this: the first time, where they show it twice, and as much later as they jumped, where they skip it. */
export function instantOf(date: LocalDate, secondOfDay: number, timeZone: string | undefined): number {
	const shown = dayOfDate(date) * 86_400_000 + secondOfDay * 1000;
	const before = offsetAt(shown - 86_400_000, timeZone);
	const after = offsetAt(shown + 86_400_000, timeZone);
	if (offsetAt(shown - before, timeZone) === before) return shown - before;
	return offsetAt(shown - after, timeZone) === after ? shown - after : shown - before;
}
