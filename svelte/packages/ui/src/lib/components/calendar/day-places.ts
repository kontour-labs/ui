import type { Point } from '../../dragdrop/drag-maths.ts';
import { isRtl } from '../selection/track-drag.ts';

/**
 * A row of days on screen, each as wide as the next: the hours of a period, the
 * strip above them, or a week of a month. It says what it is in its markup, and is
 * measured only while something is carried over it.
 */
interface DayRow {
	readonly from: number;
	readonly count: number;
	readonly box: DOMRect;
	readonly rtl: boolean;
}

/** What a row of days has on it: `data-days`, how many, and `data-from`, its first. */
const selector = { hours: '[data-days="hours"]', days: '[data-days="days"]' } as const;
export type DayRowKind = keyof typeof selector;

function rows(root: HTMLElement, kind: DayRowKind): DayRow[] {
	const rtl = isRtl(root);
	return [...root.querySelectorAll<HTMLElement>(selector[kind])]
		.filter((it) => !it.closest('[inert]'))
		.map((it) => ({ from: Number(it.dataset['from']), count: Number(it.dataset['count']), box: it.getBoundingClientRect(), rtl }))
		.filter((it) => it.box.width > 0);
}

const off = (at: number, from: number, to: number) => (at < from ? from - at : at > to ? at - to : 0);

/** The day a pointer is over, or the nearest: past the last day of a week it is still on it. */
export function dayAt(root: HTMLElement, kind: DayRowKind, { x, y }: Point): number | undefined {
	let best: DayRow | undefined;
	let least = Infinity;
	for (const row of rows(root, kind)) {
		const away = off(y, row.box.top, row.box.bottom);
		if (away < least) [best, least] = [row, away];
	}
	if (!best) return undefined;
	const { box, count, rtl, from } = best;
	const across = ((rtl ? box.right - x : x - box.left) / box.width) * count;
	return from + Math.min(Math.max(Math.floor(across), 0), count - 1);
}

/** Where a day is, if it is on screen. */
export function placeOfDay(root: HTMLElement, kind: DayRowKind, day: number): DOMRect | undefined {
	const row = rows(root, kind).find((it) => day >= it.from && day < it.from + it.count);
	if (!row) return undefined;
	const width = row.box.width / row.count;
	const at = day - row.from;
	return new DOMRect(row.rtl ? row.box.right - width * (at + 1) : row.box.left + width * at, row.box.top, width, row.box.height);
}

/** Whether a pointer is on any of the days. */
export const onDays = (root: HTMLElement, kind: DayRowKind, { x, y }: Point): boolean =>
	rows(root, kind).some(({ box }) => off(x, box.left, box.right) + off(y, box.top, box.bottom) === 0);
