import type { DateOrder } from './conventions.ts';
import { utc } from './date-time.ts';
import type { Language, TimePiece } from './english.ts';
import { days } from './locale-tag.ts';
import type { NameWidth, NumberSymbols } from './locale-formats.ts';

/** `make` once for each key: a formatter costs far more to make than to use. */
export function kept<Key extends string | number, Value>(make: (key: Key) => Value): (key: Key) => Value {
	const made = new Map<Key, Value>();
	return (key) => {
		let value = made.get(key);
		if (value === undefined) made.set(key, (value = make(key)));
		return value;
	};
}

const widths: Record<NameWidth, 'long' | 'short' | 'narrow'> = { wide: 'long', abbreviated: 'short', narrow: 'narrow' };

/**
 * A date formatter that always means the day it is given. The calendar is the
 * one the numbers are in: left to itself `Intl` turns 2026 into 2569 in Thai and
 * 1405 in Persian, beside a calendar whose cells are neither.
 */
export const dates = (tag: string, options: Intl.DateTimeFormatOptions) =>
	new Intl.DateTimeFormat(tag, { ...options, calendar: 'gregory', timeZone: 'UTC' });

type Part = { type: string; value: string };

/** The parts as text, without an era, which says nothing beside a Gregorian year, or the space it leaves. */
export const written = (parts: readonly Part[]) =>
	parts
		.map((it) => (it.type === 'era' ? '' : it.value))
		.join('')
		.replace(/[ \u00A0\u202F]{2,}/g, ' ')
		.trim();

/** The 9th of June 2026 at 09:05: a day, a month and an hour of one digit, so that padding shows. */
const example = utc({ year: 2026, month: 6, day: 9 }, { hour: 9, minute: 5 });

export function dateOrderOf(tag: string): DateOrder {
	const order = dates(tag, { dateStyle: 'short' })
		.formatToParts(example)
		.map((it) => it.type)
		.filter((it) => it === 'year' || it === 'month' || it === 'day');
	if (order[0] === 'year') return 'yearMonthDay';
	return order.indexOf('month') < order.indexOf('day') ? 'monthDayYear' : 'dayMonthYear';
}

export function symbolsOf(tag: string): NumberSymbols {
	const parts = new Intl.NumberFormat(tag, { minimumFractionDigits: 1 }).formatToParts(-1234567.5);
	const part = (type: string, otherwise: string) => parts.find((it) => it.type === type)?.value ?? otherwise;
	const groups = parts.filter((it) => it.type === 'integer').map((it) => [...it.value].length);
	const grouped = groups.length > 1;
	const percent = new Intl.NumberFormat(tag, { style: 'percent' }).formatToParts(0.5);
	return {
		zeroDigit: new Intl.NumberFormat(tag).format(0),
		decimalSeparator: part('decimal', '.'),
		groupingSeparator: part('group', ','),
		minusSign: part('minusSign', '-'),
		percentSign: percent.find((it) => it.type === 'percentSign')?.value ?? '%',
		groupingSize: grouped ? groups.at(-1)! : 3,
		secondaryGroupingSize: grouped ? groups.at(-2)! : 3,
		minimumGroupingDigits: new Intl.NumberFormat(tag).formatToParts(1000).some((it) => it.type === 'group') ? 1 : 2,
	};
}

/** Every language but English, from `Intl`. */
export function fromIntl(tag: string): Language {
	const format = kept((options: string) => dates(tag, JSON.parse(options) as Intl.DateTimeFormatOptions));
	const parts = (options: Intl.DateTimeFormatOptions, date: Date): Part[] => format(JSON.stringify(options)).formatToParts(date);

	/**
	 * A name on its own, or lifted out of a date, where languages that decline
	 * them use the other form: `июнь` heads a calendar and `5 июня` is in it.
	 * Japanese has a number there, `6`, with the `月` outside it, and Czech a
	 * `6.`, so then the name on its own is the only name there is.
	 */
	const name = (type: 'month' | 'weekday', date: Date, width: NameWidth, standalone: boolean) => {
		const alone = { [type]: widths[width] };
		const inside = () => parts({ day: 'numeric', month: 'long', ...alone }, date).find((it) => it.type === type)?.value ?? '';
		const found = standalone ? '' : inside();
		return /\p{L}/u.test(found) ? found : written(parts(alone, date));
	};

	const times = (hour: number) => parts({ hour: 'numeric', hourCycle: 'h12' }, utc({ year: 2026, month: 6, day: 9 }, { hour, minute: 0 }));
	const period = (hour: number, otherwise: string) => times(hour).find((it) => it.type === 'dayPeriod')?.value ?? otherwise;
	const [am, pm] = [period(9, 'AM'), period(15, 'PM')];

	// What stands between a date and a time, and which is first.
	const both = parts({ dateStyle: 'medium', timeStyle: 'short' }, example);
	const isTime = (it: Part) => ['hour', 'minute', 'dayPeriod'].includes(it.type);
	const isDate = (it: Part) => !isTime(it) && it.type !== 'literal';
	const dateFirst = both.findIndex(isDate) < both.findIndex(isTime);
	const [first, second] = dateFirst ? [isDate, isTime] : [isTime, isDate];
	const between = both.slice(both.findLastIndex(first) + 1, both.findIndex(second));
	const glue = between.map((it) => it.value).join('') || ' ';

	const relative = new Intl.RelativeTimeFormat(tag, { style: 'short', numeric: 'always' });
	const lists = kept((type: Intl.ListFormatType) => new Intl.ListFormat(tag, { type, style: type === 'unit' ? 'short' : 'long' }));
	const listTypes = { and: 'conjunction', or: 'disjunction', unit: 'unit' } as const;

	return {
		am,
		pm,
		monthName: (month, width, standalone) => name('month', utc({ year: 2026, month, day: 15 }), width, standalone),
		// The 1st of June 2026 is a Monday.
		weekdayName: (day, width, standalone) => name('weekday', utc({ year: 2026, month: 6, day: 1 + days.indexOf(day) }), width, standalone),
		date: (date, style) => written(parts({ dateStyle: style }, utc(date))),
		monthAndYear: (date) => written(parts({ year: 'numeric', month: 'long' }, utc(date))),
		time(time, hourCycle) {
			const hour = hourCycle === 'h11' || hourCycle === 'h12' ? 'numeric' : '2-digit';
			return parts({ hour, minute: '2-digit', hourCycle }, utc({ year: 2026, month: 6, day: 9 }, time)).map((it): TimePiece => {
				// Some languages have a word for noon or for the small hours. A picker
				// has two halves of the day to choose between, so there are two words.
				if (it.type === 'dayPeriod') return { type: 'dayPeriod', value: time.hour < 12 ? am : pm };
				return it.type === 'hour' || it.type === 'minute' ? { type: it.type, value: it.value } : { type: 'literal', value: it.value };
			});
		},
		joined: (date, time) => (dateFirst ? date + glue + time : time + glue + date),
		relativeTime: (value, unit) => relative.format(value, unit),
		relativeNow: new Intl.RelativeTimeFormat(tag, { numeric: 'auto' }).format(0, 'second'),
		list: (items, style) => lists(listTypes[style]).format(items),
	};
}
