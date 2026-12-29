import { weekdayOf } from './english.ts';
import { utc, type DayOfWeek, type LocalDate, type LocalTime } from './date-time.ts';

// Compose has these from kotlinx-datetime. Both are held to
// `design/fixtures/dates.json`. Everything is counted in UTC, where every day is as
// long as the next, so a clock that goes forward in the night can't lose one.

const day = 86_400_000;
const fromUtc = (at: Date): LocalDate => ({ year: at.getUTCFullYear(), month: at.getUTCMonth() + 1, day: at.getUTCDate() });

/** The date this many days on, or back. */
export function plusDays(date: LocalDate, days: number): LocalDate {
	return fromUtc(new Date(utc(date).getTime() + days * day));
}

/** How many days its month has. */
export function daysInMonth({ year, month }: Pick<LocalDate, 'year' | 'month'>): number {
	// The day before the first of the next.
	return plusDays(month === 12 ? { year: year + 1, month: 1, day: 1 } : { year, month: month + 1, day: 1 }, -1).day;
}

/** The same day this many months on, or back, or the month's last where it is shorter. */
export function plusMonths(date: LocalDate, months: number): LocalDate {
	const at = date.year * 12 + date.month - 1 + months;
	const to = { year: Math.floor(at / 12), month: (((at % 12) + 12) % 12) + 1 };
	return { ...to, day: Math.min(date.day, daysInMonth(to)) };
}

/** How many days it is from one to the other. Less than none where the other is before. */
export const daysUntil = (from: LocalDate, to: LocalDate): number => Math.round((utc(to).getTime() - utc(from).getTime()) / day);

export const firstOfMonth = ({ year, month }: LocalDate): LocalDate => ({ year, month, day: 1 });

/** Under nothing where `a` is first, over it where `b` is, for a sort or a range. */
export const compareDates = (a: LocalDate, b: LocalDate): number => a.year - b.year || a.month - b.month || a.day - b.day;

/** Whether both are there, and are the same day. */
export const sameDate = (a: LocalDate | null | undefined, b: LocalDate | null | undefined): boolean => a != null && b != null && compareDates(a, b) === 0;

/** Whether they are in the same month of the same year. */
export const sameMonth = (a: LocalDate, b: LocalDate): boolean => a.year === b.year && a.month === b.month;

/** Which day of the week a date is. */
export const dayOfWeek = (date: LocalDate): DayOfWeek => weekdayOf(date);

const padded = (value: number, length: number) => String(value).padStart(length, '0');

/** `2026-06-05`: what a form sends, a `<time datetime>` says and a key can be. */
export const isoDate = ({ year, month, day: on }: LocalDate): string => `${padded(year, 4)}-${padded(month, 2)}-${padded(on, 2)}`;

/** `14:05`. */
export const isoTime = ({ hour, minute }: LocalTime): string => `${padded(hour, 2)}:${padded(minute, 2)}`;

/** Reads `2026-06-05`. Nothing for what isn't a date there is. */
export function parseIsoDate(text: string): LocalDate | undefined {
	const [, year, month, on] = /^(\d{4})-(\d{2})-(\d{2})$/.exec(text)?.map(Number) ?? [];
	if (!month || !on || month > 12 || on > daysInMonth({ year: year!, month })) return undefined;
	return { year: year!, month, day: on };
}

/** Reads `14:05`, and lets go of any seconds. */
export function parseIsoTime(text: string): LocalTime | undefined {
	const [, hour, minute] = /^(\d{2}):(\d{2})(?::\d{2}(?:\.\d+)?)?$/.exec(text)?.map(Number) ?? [];
	return hour === undefined || hour > 23 || minute! > 59 ? undefined : { hour, minute: minute! };
}
