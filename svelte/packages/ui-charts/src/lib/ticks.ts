import { plusDays, type DayOfWeek, type LocalDate } from '@kontour-labs/ui';
import { instantOf, localIn } from './clock.ts';
import { dateOfDay, dayOfDate, weekdays } from './days.ts';

/** The calendar unit a date axis is ticked in. */
export type DateUnit = 'day' | 'week' | 'month' | 'year';

/** An axis's ticks: where each goes, in the chart's own units, and the span they cover, which is the axis's domain. */
export interface Ticks {
	values: number[];
	low: number;
	high: number;
	/** How many digits after the point a tick needs, which is also how precisely a value is written. */
	fractionDigits: number;
	unit?: DateUnit;
	/** Whether the ticks of a moment axis are within a day, and so are times. */
	clock?: boolean;
}

/** How far past a tick, in steps, an end may be and still end on it: rounding, not data. */
const slack = 1e-9;

/** The ends in order, with a span between them. One value, or none, is in the middle of a span of its own. */
function spanOf(low: number, high: number): [low: number, high: number] {
	if (!Number.isFinite(low) || !Number.isFinite(high)) return [0, 1];
	const [from, to] = low > high ? [high, low] : [low, high];
	if (to - from >= 1e-12) return [from, to];
	const pad = Math.abs(from) < 1e-12 ? 1 : Math.abs(from) * 0.5;
	return [from - pad, to + pad];
}

/** `count` steps from `first`. `-0` and `1e-17` are both zero to a reader. */
const stepsFrom = (first: number, step: number, count: number): number[] =>
	Array.from({ length: count + 1 }, (_, index) => {
		const value = first + index * step;
		return Math.abs(value) < step * 1e-9 ? 0 : value;
	});

/** How many digits after the point ticks `step` apart need. */
function digitsOf(step: number): number {
	const digits = Math.max(0, -Math.floor(Math.log10(step) + 1e-9));
	const scaled = step * 10 ** digits;
	return Math.abs(scaled - Math.round(scaled)) > 1e-6 ? digits + 1 : digits;
}

/**
 * Round ticks: a step of 1, 2, 2.5 or 5 times a power of ten, as near `count`
 * ticks as that allows, with the domain widened out to the first and the last.
 *
 * Heckbert's "nice numbers", from Graphics Gems (1990). A reader reads a value
 * off a chart by counting in round steps from the nearest labelled one.
 */
export function niceTicks(low: number, high: number, count: number): Ticks {
	const [from, to] = spanOf(low, high);
	const step = niceNumber((to - from) / (Math.max(count, 2) - 1), true);
	// With a little give, so that an end that is a tick but for floating point
	// doesn't reach out a whole step past it.
	const first = Math.floor(from / step + slack) * step;
	const last = Math.ceil(to / step - slack) * step;
	return { values: stepsFrom(first, step, Math.round((last - first) / step)), low: first, high: last, fractionDigits: digitsOf(step) };
}

/**
 * Ticks in exactly `intervals` round steps, the smallest that take in both ends:
 * for the end axis, whose labels then sit on the start axis's gridlines and not
 * between them.
 */
export function alignedTicks(low: number, high: number, intervals: number): Ticks {
	const [from, to] = spanOf(low, high);
	const count = Math.max(intervals, 1);
	let step = niceNumber((to - from) / count, false);
	let first = Math.floor(from / step + slack) * step;
	// One that starts at the tick below the data and doesn't reach past its end
	// goes up to the next round step: a handful of times at most.
	while (first + count * step < to - step * slack) {
		step = niceNumber(step * 1.01, false);
		first = Math.floor(from / step + slack) * step;
	}
	return { values: stepsFrom(first, step, count), low: first, high: first + count * step, fractionDigits: digitsOf(step) };
}

/** The round number nearest this one, or the next one up: 1, 2, 2.5, 5 or 10, times a power of ten. */
export function niceNumber(value: number, nearest: boolean): number {
	if (value <= 0) return 1;
	const power = 10 ** Math.floor(Math.log10(value));
	const fraction = value / power;
	const nice = nearest
		? fraction < 1.5 ? 1 : fraction < 2.25 ? 2 : fraction < 3.5 ? 2.5 : fraction < 7.5 ? 5 : 10
		: fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 2.5 ? 2.5 : fraction <= 5 ? 5 : 10;
	return nice * power;
}

const dateSteps: readonly [unit: DateUnit, step: number, days: number][] = [
	['day', 1, 1],
	['day', 2, 2],
	['week', 1, 7],
	['week', 2, 14],
	['month', 1, 30.44],
	['month', 2, 60.88],
	['month', 3, 91.31],
	['month', 6, 182.62],
	['year', 1, 365.25],
];

/**
 * Ticks for a span of days since 1970, in the one calendar unit that gives near
 * `count` of them: days, weeks from the reader's first day of the week, months
 * from the first, or years from the first of January. Ticks every 37 days would
 * be ones that nobody can read.
 */
export function dateTicks(low: number, high: number, count: number, firstDayOfWeek: DayOfWeek): Ticks {
	let [from, to] = [Math.floor(low), Math.ceil(high)];
	if (Number.isNaN(from) || Number.isNaN(to)) [from, to] = [0, 1];
	if (to - from < 1) [from, to] = [from - 1, to + 1];
	const wanted = (to - from) / Math.max(count - 1, 1);
	const [unit, step] = dateSteps.find(([, , days]) => days >= wanted) ?? (['year', Math.max(2, Math.round(niceNumber(wanted / 365.25, false)))] as const);

	const start = dateOfDay(from);
	let date: LocalDate = start;
	if (unit === 'week') {
		// The first of January 1970 was a Thursday.
		const weekday = (((from + 3) % 7) + 7) % 7;
		date = plusDays(start, -((weekday - weekdays.indexOf(firstDayOfWeek) + 7) % 7));
	} else if (unit === 'month') {
		date = firstOf(start.year * 12 + start.month - 1 - ((start.year * 12 + start.month - 1) % step));
	} else if (unit === 'year') {
		date = { year: start.year - (((start.year % step) + step) % step), month: 1, day: 1 };
	}
	const values: number[] = [];
	while ((dayOfDate(date) <= to || values.length < 2) && values.length <= 400) {
		values.push(dayOfDate(date));
		if (unit === 'day' || unit === 'week') date = plusDays(date, unit === 'day' ? step : step * 7);
		else if (unit === 'month') date = firstOf(date.year * 12 + date.month - 1 + step);
		else date = { ...date, year: date.year + step };
	}
	return { values, low: values[0]!, high: values.at(-1)!, fractionDigits: 0, unit };
}

/** The first of a month, counted from the year 0. */
const firstOf = (months: number): LocalDate => ({ year: Math.floor(months / 12), month: (months % 12) + 1, day: 1 });

/** In seconds. Each divides a day, so counting from midnight lands on midnight again. */
const clockSteps = [1, 5, 15, 30, 60, 300, 900, 1800, 3600, 3 * 3600, 6 * 3600, 12 * 3600];
const daySeconds = 86_400;

/**
 * Ticks for a span of moments, in milliseconds since 1970, read off the clock of
 * a time zone: every so many seconds, minutes or hours from its midnight, and for
 * steps of a day or more, `dateTicks` at the start of each of those days there.
 *
 * On the clock and not a stopwatch. Every three hours, on the day the clocks go
 * forward, is midnight, three and six, two hours apart and then three. A time
 * they skip is moved to when they show it, and one they show twice is its first.
 */
export function instantTicks(low: number, high: number, count: number, timeZone: string | undefined, firstDayOfWeek: DayOfWeek): Ticks {
	let [from, to] = Number.isNaN(low) || Number.isNaN(high) ? [0, 1000] : [low, high];
	if (to - from < 1000) [from, to] = [from - 1000, to + 1000];
	const wanted = (to - from) / 1000 / Math.max(count - 1, 1);
	const step = clockSteps.find((seconds) => seconds >= wanted);
	const first = localIn(from, timeZone);
	if (step === undefined) {
		const days = dateTicks(dayOfDate(first), dayOfDate(localIn(to, timeZone)) + 1, count, firstDayOfWeek);
		const values = days.values.map((day) => instantOf(dateOfDay(day), 0, timeZone));
		return { values, low: values[0]!, high: values.at(-1)!, fractionDigits: 0, unit: days.unit };
	}
	let date: LocalDate = { year: first.year, month: first.month, day: first.day };
	let second = Math.floor((first.hour * 3600 + first.minute * 60 + first.second) / step) * step;
	const values: number[] = [];
	while (values.length < 400) {
		const at = instantOf(date, second, timeZone);
		if (at > to && values.length >= 2) break;
		// A skipped hour can move two ticks onto one moment.
		if (!values.length || at > values.at(-1)!) values.push(at);
		second += step;
		if (second >= daySeconds) {
			second -= daySeconds;
			date = plusDays(date, 1);
		}
	}
	return { values, low: values[0]!, high: values.at(-1)!, fractionDigits: 0, clock: true };
}

/**
 * Digits enough after the point for a value: at least its ticks', and at most two
 * more. On an axis ticked in whole numbers 41.25 is said as that, and 41 as 41.
 */
export function precisionOf(value: number, least: number): number {
	let digits = least;
	while (digits < least + 2) {
		const scaled = value * 10 ** digits;
		if (Math.abs(scaled - Math.round(scaled)) < 1e-6) break;
		digits++;
	}
	return digits;
}

/** How a series went from its first value to its last, up, down or neither, by more than a tenth of its range. */
export function trendOf(values: readonly number[]): -1 | 0 | 1 {
	const present = values.filter((value) => !Number.isNaN(value));
	if (present.length < 2) return 0;
	const [low, high] = extentOf(present);
	const change = present.at(-1)! - present[0]!;
	if (high <= low) return 0;
	return change > (high - low) * 0.1 ? 1 : change < -(high - low) * 0.1 ? -1 : 0;
}

/** The least and the most, leaving out gaps, or two `NaN`s. Not `Math.min(...values)`, which has a limit to how many it takes. */
export function extentOf(values: Iterable<number>): [low: number, high: number] {
	let [low, high] = [NaN, NaN];
	for (const value of values) {
		if (!Number.isFinite(value)) continue;
		if (!(low <= value)) low = value;
		if (!(high >= value)) high = value;
	}
	return [low, high];
}
