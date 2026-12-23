import { DateTimeConventions } from '../../locale/conventions.ts';
import { compareDates, dayOfWeek, daysUntil, plusDays } from '../../locale/date-maths.ts';
import type { DayOfWeek, LocalDate } from '../../locale/date-time.ts';

// The arithmetic of an activity calendar, held with Compose's to
// `design/fixtures/activity-grid.json`.

/**
 * The days an activity calendar shows: `weeks` columns of seven, the last of
 * them holding `end` and stopping at it, and nothing before `start`.
 */
export class ActivityGrid {
	readonly end: LocalDate;
	readonly weeks: number;
	readonly firstShown: LocalDate;
	readonly #first: LocalDate;
	readonly #week: DateTimeConventions;

	constructor(end: LocalDate, weeks: number, start: LocalDate | undefined, firstDayOfWeek: DayOfWeek) {
		this.end = end;
		this.weeks = weeks;
		this.#week = new DateTimeConventions({ firstDayOfWeek });
		this.#first = plusDays(end, -(this.#week.columnOf(dayOfWeek(end)) + (weeks - 1) * 7));
		this.firstShown = start && compareDates(start, this.#first) > 0 ? start : this.#first;
	}

	/** The day in a cell, or nothing for one outside the range. */
	dateAt(column: number, row: number): LocalDate | undefined {
		if (column < 0 || column >= this.weeks || row < 0 || row > 6) return undefined;
		const date = plusDays(this.#first, column * 7 + row);
		return this.contains(date) ? date : undefined;
	}

	cellOf(date: LocalDate): [column: number, row: number] | undefined {
		if (!this.contains(date)) return undefined;
		const days = daysUntil(this.#first, date);
		return [Math.floor(days / 7), days % 7];
	}

	contains(date: LocalDate): boolean {
		return compareDates(date, this.firstShown) >= 0 && compareDates(date, this.end) <= 0;
	}

	/** The nearest day to this that is shown. */
	nearest(date: LocalDate): LocalDate {
		if (compareDates(date, this.firstShown) < 0) return this.firstShown;
		return compareDates(date, this.end) > 0 ? this.end : date;
	}

	rowOf(day: DayOfWeek): number {
		return this.#week.columnOf(day);
	}

	/**
	 * Where the months' names go: over the first column whose first day is in a
	 * new month. A name is `columnsFor` columns wide. One that would run into the
	 * next is dropped, or the first column's where that is the one in the way,
	 * since only the tail of that month is shown. So is one that would run off the end.
	 */
	monthLabels(columnsFor: (month: number) => number): [column: number, month: number][] {
		const kept: [number, number][] = [];
		for (let column = 0; column < this.weeks; column++) {
			const { month } = plusDays(this.#first, column * 7);
			if (column > 0 && month === plusDays(this.#first, (column - 1) * 7).month) continue;
			const last = kept.at(-1);
			if (!last || column - last[0] >= columnsFor(last[1])) kept.push([column, month]);
			else if (last[0] === 0) kept[kept.length - 1] = [column, month];
		}
		return kept.filter(([column, month]) => column + columnsFor(month) <= this.weeks);
	}
}

/**
 * Where each level starts, for counts spread as these are: those over nought in
 * groups of one size, so that a busy year and a quiet one both use every shade.
 * Each starts above the one before, so a year of ones is all the first.
 */
export function quantileBounds(counts: Iterable<number>, levels: number): number[] {
	const sorted = [...counts].filter((count) => count > 0).sort((a, b) => a - b);
	const bounds = [1];
	for (let level = 1; level < levels; level++) {
		const at = sorted[Math.min(Math.floor((level * sorted.length) / levels), sorted.length - 1)] ?? 0;
		bounds.push(Math.max(at, bounds[level - 1]! + 1));
	}
	return bounds;
}

/** The level a count is in, where level k starts at `bounds[k - 1]`. Nought is for nothing. */
export function levelOf(count: number, bounds: readonly number[]): number {
	return count <= 0 ? 0 : bounds.findLastIndex((bound) => count >= bound) + 1;
}
