import { dayOfWeek, plusDays, plusMonths } from '../../locale/date-maths.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import type { DateTimeConventions } from '../../locale/conventions.ts';

/** How far a key looks past days that can't be chosen before it gives up: a little over two years. */
const furthest = 800;

/** Where a key takes the focus from `from`. */
export interface DayMove {
	/** The day it would go to, if it can be chosen. */
	to: LocalDate;
	/** Which way to look past days that can't be, a day or a week at a time. */
	step: number;
	/** The furthest day to look at, for a key that stays in its week. */
	until?: LocalDate;
	/** Whether it is a month's worth, or more. */
	month: boolean;
}

/** `undefined` for a key that isn't the grid's. */
export function dayMove(key: string, shift: boolean, from: LocalDate, conventions: DateTimeConventions, rtl: boolean): DayMove | undefined {
	const across = rtl ? -1 : 1;
	const by = (days: number): DayMove => ({ to: plusDays(from, days), step: days, month: false });
	const column = conventions.columnOf(dayOfWeek(from));
	switch (key) {
		case 'ArrowRight':
			return by(across);
		case 'ArrowLeft':
			return by(-across);
		case 'ArrowDown':
			return by(7);
		case 'ArrowUp':
			return by(-7);
		case 'Home':
			return { to: plusDays(from, -column), step: 1, until: from, month: false };
		case 'End':
			return { to: plusDays(from, 6 - column), step: -1, until: from, month: false };
		case 'PageDown':
			return { to: plusMonths(from, shift ? 12 : 1), step: 1, month: true };
		case 'PageUp':
			return { to: plusMonths(from, shift ? -12 : -1), step: -1, month: true };
		default:
			return undefined;
	}
}

/** The first day a move comes to that `allows`, past any that it doesn't. */
export function landing({ to, step, until, month }: DayMove, allows: (date: LocalDate) => boolean): LocalDate | undefined {
	for (let looked = 0, day = to; looked <= furthest; looked += Math.abs(step), day = plusDays(day, step)) {
		if (allows(day)) return day;
		if (until && day.year === until.year && day.month === until.month && day.day === until.day) return undefined;
	}
	if (!month) return undefined;
	// Nothing that way: the nearest back towards where it was.
	return landing({ to, step: -step, month: false }, allows);
}
