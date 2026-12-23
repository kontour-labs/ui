import type { Counted } from './calendar-event.ts';
import { daysPerWeek } from './wall-time.ts';

/** One event in one row of days: a bar across those it is on, or a line in the one. */
export interface WeekItem {
	readonly at: Counted;
	/** The first and the last of its days in the row, from 0. */
	readonly from: number;
	readonly to: number;
	/** Whether it is a bar, all day or more than one day, rather than a line with its time. */
	readonly bar: boolean;
	/** Whether it goes on past either end of the row. It is square there. */
	readonly continuesBefore: boolean;
	readonly continuesAfter: boolean;
}

export interface WeekPlacement {
	readonly item: WeekItem;
	/** Which line of the row, from the top. */
	readonly row: number;
}

export interface WeekPack {
	readonly placed: readonly WeekPlacement[];
	/** How many of each day's events aren't shown: its "+N". */
	readonly more: readonly number[];
	/** How many lines each day's events may use. The "+N", where there is one, is on the next. */
	readonly shownRows: readonly number[];
}

/**
 * The events in a row of days. With `lines`, a month's week: all of them, those on
 * one day as lines. Without, the strip above the hours: only what isn't in the
 * hours.
 */
export function weekItems(firstDay: number, events: readonly Counted[], lines: boolean, days: number = daysPerWeek): WeekItem[] {
	const lastDay = firstDay + days - 1;
	return events
		.filter((at) => at.last >= firstDay && at.first <= lastDay && (lines || !at.timed))
		.map((at) => ({
			at,
			from: Math.max(at.first, firstDay) - firstDay,
			to: Math.min(at.last, lastDay) - firstDay,
			bar: !at.timed || at.last > at.first,
			continuesBefore: at.first < firstDay,
			continuesAfter: at.last > lastDay,
		}));
}

/**
 * A line for each bar, the same on every page and in every week it is in, so that
 * one running on into the next is level with itself there and the two pieces meet.
 *
 * The whole calendar's packed as one: earliest first, then longest, each on the
 * lowest line free on its first day. What that costs is a line left empty now and
 * then, above one that ran on under another that has ended.
 */
export function barRows(events: readonly Counted[], lines: boolean): Map<Counted, number> {
	const bars = events
		.map((at, index) => ({ at, index }))
		.filter(({ at }) => !at.timed || (lines && at.last > at.first))
		.sort((a, b) => a.at.first - b.at.first || b.at.last - b.at.first - (a.at.last - a.at.first) || a.index - b.index);
	/** The last day taken on each line so far. */
	const taken: number[] = [];
	const rows = new Map<Counted, number>();
	for (const { at } of bars) {
		let row = taken.findIndex((last) => last < at.first);
		if (row < 0) row = taken.length;
		taken[row] = at.last;
		rows.set(at, row);
	}
	return rows;
}

const range = (length: number) => Array.from({ length }, (_, index) => index);

/**
 * Items on lines, `most` of them a day at the most. Bars first, earliest and then
 * longest, and then lines by their time, each on the lowest free across all its
 * days, so that a bar is one straight bar. With `rows`, a bar is on the line it is
 * given there, where that is one of those shown.
 *
 * A day with more than fits shows one fewer, and a "+N" on the last. A bar that
 * would cross a day's "+N" isn't shown at all, rather than broken, and counts on
 * every day it would have crossed. Where there is no room for even one, nothing is
 * shown and each day counts all of its own.
 */
export function packWeek(items: readonly WeekItem[], most: number, days: number = daysPerWeek, rows?: ReadonlyMap<Counted, number>): WeekPack {
	const ordered = items
		.map((item, index) => ({ item, index }))
		.sort(
			({ item: a, index: i }, { item: b, index: j }) =>
				Number(b.bar) - Number(a.bar) || a.from - b.from || b.to - b.from - (a.to - a.from) || (a.bar ? 0 : a.at.from - b.at.from) || i - j,
		)
		.map(({ item }) => item);

	const taken: boolean[][] = [];
	const rowOf = new Map<WeekItem, number>();
	const each = (item: WeekItem) => range(item.to - item.from + 1).map((it) => it + item.from);
	const free = (item: WeekItem, row: number) => !taken[row] || each(item).every((day) => !taken[row]![day]);
	const put = (item: WeekItem, row: number) => {
		while (taken.length <= row) taken.push([]);
		for (const day of each(item)) taken[row]![day] = true;
		rowOf.set(item, row);
	};

	for (const item of ordered) {
		const row = item.bar ? rows?.get(item.at) : undefined;
		// One whose line is past the limit goes where there is room, and is seen.
		if (row !== undefined && row < most && free(item, row)) put(item, row);
	}
	for (const item of ordered) {
		if (rowOf.has(item)) continue;
		let row = 0;
		while (!free(item, row)) row++;
		put(item, row);
	}

	// A day keeps every line while all of it fits, and one fewer once anything on it
	// is hidden. Hiding a bar can put a "+N" on a day that fitted, which can hide
	// another bar, so round again until nothing changes.
	const shownRows = range(days).map(() => most);
	for (;;) {
		const more = range(days).map(() => 0);
		const shown = (item: WeekItem) => each(item).every((day) => rowOf.get(item)! < shownRows[day]!);
		for (const item of ordered) if (!shown(item)) for (const day of each(item)) more[day]!++;
		let changed = false;
		for (const day of range(days)) {
			if (!more[day] || shownRows[day] !== most || most === 0) continue;
			shownRows[day] = most - 1;
			changed = true;
		}
		if (!changed) return { placed: ordered.filter(shown).map((item) => ({ item, row: rowOf.get(item)! })), more, shownRows };
	}
}
