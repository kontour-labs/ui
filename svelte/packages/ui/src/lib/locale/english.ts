import type { DateOrder, HourCycle } from './conventions.ts';
import type { DayOfWeek, LocalDate, LocalTime } from './date-time.ts';
import type { DateStyle, ListStyle, NameWidth, RelativeUnit } from './locale-formats.ts';
import { days } from './locale-tag.ts';

/** One piece of a written time. */
export interface TimePiece {
	type: 'hour' | 'minute' | 'dayPeriod' | 'literal';
	value: string;
}

/** What differs from one language to the next: the words, and what order they come in. */
export interface Language {
	am: string;
	pm: string;
	monthName(month: number, width: NameWidth, standalone: boolean): string;
	weekdayName(day: DayOfWeek, width: NameWidth, standalone: boolean): string;
	date(date: LocalDate, style: DateStyle, order: DateOrder): string;
	monthAndYear(date: LocalDate): string;
	time(time: LocalTime, cycle: HourCycle): TimePiece[];
	/** A written date and a written time, together. */
	joined(date: string, time: string): string;
	relativeTime(value: number, unit: RelativeUnit): string;
	relativeNow: string;
	list(items: readonly string[], style: ListStyle): string;
}

const months = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];

/** Three letters, `Sep` included: Australian English in `Intl` has `Sept`, in some browsers and not others. */
const cut = (name: string, width: NameWidth) => (width === 'wide' ? name : name.slice(0, width === 'narrow' ? 1 : 3));

const units: Record<RelativeUnit, string> = { second: 'sec', minute: 'min', hour: 'hr', day: 'd', week: 'wk', month: 'mo', year: 'yr' };

/** Where English is written the American way: `AM`, and a comma before the last `and`. */
const american = new Set(['US', 'CA', 'PH', 'PR', 'AS', 'GU', 'MP', 'UM', 'VI']);

/** The weekday of a date, without a formatter. */
export function weekdayOf({ year, month, day }: LocalDate): DayOfWeek {
	const date = new Date(0);
	date.setUTCFullYear(year, month - 1, day);
	return days[(date.getUTCDay() + 6) % 7]!;
}

/**
 * The library's own English, the same as the Compose library's.
 *
 * `Intl` has English too, but not one English: `Sep` or `Sept`, `9 June 2026 at
 * 14:05` or with a comma, by the release of CLDR a browser came with. A server
 * and a browser that differ redraw the page as it loads, and a picture taken
 * last year stops matching. The region still decides the clock and the order of
 * a date, and money and the digits are `Intl`'s.
 */
export function english(region: string, local: (digits: string) => string, integer: (value: number) => string): Language {
	const isAmerican = american.has(region);
	const am = isAmerican ? 'AM' : 'am';
	const pm = isAmerican ? 'PM' : 'pm';
	const number = (value: number, width = 1) => local(String(value).padStart(width, '0'));
	const monthName: Language['monthName'] = (month, width) => cut(months[month - 1] ?? '', width);
	const weekdayName: Language['weekdayName'] = (day, width) => cut(day[0]!.toUpperCase() + day.slice(1), width);

	return {
		am,
		pm,
		monthName,
		weekdayName,
		date(date, style, order) {
			const [year, day] = [number(date.year), number(date.day)];
			if (style === 'short') {
				const short = number(((date.year % 100) + 100) % 100, 2);
				if (order === 'yearMonthDay') return `${year}-${number(date.month, 2)}-${number(date.day, 2)}`;
				return order === 'monthDayYear' ? `${number(date.month)}/${day}/${short}` : `${day}/${number(date.month)}/${short}`;
			}
			const month = monthName(date.month, style === 'medium' ? 'abbreviated' : 'wide', false);
			const written =
				order === 'yearMonthDay' ? `${year} ${month} ${day}` : order === 'monthDayYear' ? `${month} ${day}, ${year}` : `${day} ${month} ${year}`;
			return style === 'full' ? `${weekdayName(weekdayOf(date), 'wide', false)}, ${written}` : written;
		},
		monthAndYear: (date) => `${monthName(date.month, 'wide', true)} ${number(date.year)}`,
		time({ hour, minute }, cycle) {
			const twelve = cycle === 'h11' || cycle === 'h12';
			const shown = { h11: hour % 12, h12: hour % 12 || 12, h23: hour, h24: hour || 24 }[cycle];
			const pieces: TimePiece[] = [
				{ type: 'hour', value: number(shown, twelve ? 1 : 2) },
				{ type: 'literal', value: ':' },
				{ type: 'minute', value: number(minute, 2) },
			];
			if (twelve) pieces.push({ type: 'literal', value: ' ' }, { type: 'dayPeriod', value: hour < 12 ? am : pm });
			return pieces;
		},
		joined: (date, time) => `${date}, ${time}`,
		// Short enough to sit beside a stop's name on a departure board.
		relativeTime: (value, unit) => (value < 0 ? `${integer(-value)} ${units[unit]} ago` : `in ${integer(value)} ${units[unit]}`),
		relativeNow: 'now',
		list(items, style) {
			if (style === 'unit' || items.length < 2) return items.join(', ');
			const comma = isAmerican && items.length > 2 ? ',' : '';
			return `${items.slice(0, -1).join(', ')}${comma} ${style} ${items.at(-1)}`;
		},
	};
}
