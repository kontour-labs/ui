import type { LocalDate } from './date-time.ts';
import { utc } from './date-time.ts';
import { weekdayOf } from './english.ts';
import { dates, kept, written } from './intl.ts';
import type { LocaleFormats } from './locale-formats.ts';

// A day written short, with its weekday, for a list of days in which a run in one
// month writes the month once: `Mon 14 and Tue 15 Dec`, `12月14日(月)、15日(火)`.
// Which order the parts come in is the language's.

export interface ShortDay {
	/** Its month too. Yes, unless it is said. */
	month?: boolean;
	/** Its month and its year too. */
	year?: boolean;
}

const usable = kept((tag: string) => Intl.DateTimeFormat.supportedLocalesOf(tag).length > 0 && new Intl.Locale(tag).language !== 'en');

const formatter = kept((key: string) => {
	const [tag, options] = JSON.parse(key) as [string, Intl.DateTimeFormatOptions];
	return dates(tag, options);
});

const partsOf = (tag: string, date: LocalDate, { month = true, year = false }: ShortDay) =>
	formatter(
		JSON.stringify([
			tag,
			{ weekday: 'short', day: 'numeric', month: month || year ? 'short' : undefined, year: year ? 'numeric' : undefined },
		] satisfies [string, Intl.DateTimeFormatOptions]),
	).formatToParts(utc(date));

/** `Mon 14 Dec`, `Mon, Dec 14`, `12月14日(月)`. */
export function shortDay(formats: LocaleFormats, date: LocalDate, options: ShortDay = {}): string {
	if (usable(formats.locale)) return written(partsOf(formats.locale, date, options));
	// The library's own English, in whatever words and digits these formats have.
	const { month = true, year = false } = options;
	const weekday = formats.weekdayName(weekdayOf(date), 'abbreviated', false);
	const day = formats.digits(date.day);
	const order = formats.conventions.dateOrder;
	if (!month && !year) return order === 'dayMonthYear' ? `${weekday} ${day}` : `${weekday}, ${day}`;
	const name = formats.monthName(date.month, 'abbreviated', false);
	const on = year ? formats.digits(date.year) : '';
	if (order === 'monthDayYear') return `${weekday}, ${name} ${day}${on && `, ${on}`}`;
	if (order === 'yearMonthDay') return `${weekday}, ${on && `${on} `}${name} ${day}`;
	return `${weekday} ${day} ${name}${on && ` ${on}`}`;
}

/** Whether the month is written before the day, so that a run of days has it on its first and not on its last. */
export function monthBeforeDay(formats: LocaleFormats): boolean {
	if (!usable(formats.locale)) return formats.conventions.dateOrder !== 'dayMonthYear';
	const types = partsOf(formats.locale, { year: 2026, month: 6, day: 9 }, {}).map((it) => it.type);
	return types.indexOf('month') < types.indexOf('day');
}
