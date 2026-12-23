import type { IconSource } from '../../icons/icon-data.ts';
import { compareDates, sameDate } from '../../locale/date-maths.ts';
import type { DayOfWeek, LocalDate } from '../../locale/date-time.ts';
import type { LocaleFormats } from '../../locale/locale-formats.ts';
import { monthBeforeDay, shortDay } from '../../locale/short-days.ts';
import type { Colour } from '../../theme/css.ts';
import type { Strings } from '../../theme/generated/strings.ts';

/** Where a day is in a chosen range, which decides the shape it is drawn in and what a screen reader says of it. */
export type RangePosition = 'none' | 'start' | 'middle' | 'end' | 'startAndEnd';

/**
 * What a calendar says about a day besides its number: dots, a few characters and
 * an icon under it, and a colour of its own.
 *
 * ```svelte
 * <DatePicker
 * 	bind:value
 * 	decorationFor={(day) => {
 * 		const fare = fares[isoDate(day)];
 * 		return fare && { text: theme.formats.currency(fare, 'AUD'), textColour: fare < 40 ? 'success.solid' : undefined };
 * 	}}
 * />
 * ```
 *
 * The text and the icon share a line a day wide: four or five characters, or an
 * icon and two or three, and anything longer is cut off. A calendar with
 * decorations keeps room for that line in every week, so that it is as tall in one
 * month as in the next. One that only draws dots can say `showDecorationLine={false}`.
 *
 * On a chosen day a decoration is in the day's own ink, so that it can be read.
 * `keepColours` keeps its colours everywhere.
 */
export interface DayDecoration {
	/** A dot under the day for each, in its colour. Three are drawn at most. */
	dots?: readonly Colour[];
	/** A few characters under the number: a fare, a count, `Full`. */
	text?: string;
	/** The day's muted ink, unless it is given. */
	textColour?: Colour;
	/** A small glyph on the same line, before `text`. */
	icon?: IconSource;
	/** The text's, unless it is given. */
	iconColour?: Colour;
	/** The day's own colour, with its number in an ink that can be read on it. A chosen day and a range are drawn over it. */
	containerColour?: Colour;
	/** Keeps every colour here whatever the day is: chosen, in a range or not allowed. */
	keepColours?: boolean;
	/** What a screen reader says for it, after the date. The `text`, unless it is given: `$42` might be `from 42 dollars`. */
	contentDescription?: string;
}

export const columns = 7;
/** The most dots under a day: as many as there is room for. */
export const maxDayDots = 3;

/** These formats with weeks that start on `first`. */
export const startingOn = (formats: LocaleFormats, first: DayOfWeek): LocaleFormats =>
	first === formats.conventions.firstDayOfWeek ? formats : formats.withConventions({ firstDayOfWeek: first });

export function rangePosition(date: LocalDate, start: LocalDate | null, end: LocalDate | null): RangePosition {
	if (!start) return 'none';
	const from = compareDates(date, start);
	if (!end) return from === 0 ? 'startAndEnd' : 'none';
	const to = compareDates(date, end);
	if (from === 0) return to === 0 ? 'startAndEnd' : 'start';
	if (to === 0) return 'end';
	return from > 0 && to < 0 ? 'middle' : 'none';
}

/** What a tap on a day makes of a range: its start, and then its end. One before the start begins again. */
export function rangeTapped(tapped: LocalDate, start: LocalDate | null, end: LocalDate | null): [LocalDate, LocalDate | null] {
	return !start || end || compareDates(tapped, start) < 0 ? [tapped, null] : [start, tapped];
}

/** These days with one more, in order, or without it if it is one of them. */
export const toggled = (days: readonly LocalDate[], day: LocalDate): LocalDate[] => {
	const without = days.filter((it) => !sameDate(it, day));
	return without.length < days.length ? without : [...days, day].sort(compareDates);
};

/** Each once, in order. */
export const sorted = (days: readonly LocalDate[]): LocalDate[] =>
	[...days].sort(compareDates).filter((day, at, all) => !sameDate(day, all[at - 1]));

/**
 * Each of these days, in order, as its weekday and its number, with the month
 * written once for each run of days in it: on the last where the day comes first,
 * `Mon 14 and Tue 15 Dec`, and on the first where the month does. The year too,
 * once a run, where the days are in more than one.
 */
export function dayNames(days: readonly LocalDate[], formats: LocaleFormats): string[] {
	const monthFirst = monthBeforeDay(formats);
	const years = new Set(days.map((it) => it.year)).size > 1;
	const together = (a: LocalDate | undefined, b: LocalDate) => a?.month === b.month && a.year === b.year;
	return days.map((day, at) => {
		const month = !together(days[monthFirst ? at - 1 : at + 1], day);
		return shortDay(formats, day, { month, year: month && years });
	});
}

/** As a list: `Mon 14 and Tue 15 Dec`. */
export const writeDays = (days: readonly LocalDate[], formats: LocaleFormats): string =>
	days.length ? formats.list(dayNames(days, formats)) : '';

/**
 * As a list, and then each one day shorter with the rest counted: `Mon 14, Tue 15
 * and Wed 16 Dec`, `Mon 14, Tue 15 Dec and 1 more`, `Mon 14 Dec and 2 more`.
 */
export const shortenedDays = (days: readonly LocalDate[], formats: LocaleFormats, strings: Strings): string[] =>
	days.map((_, dropped) => {
		const names = dayNames(days.slice(0, days.length - dropped), formats);
		return formats.list(dropped ? [...names, strings.countMore(formats.quantity(dropped))] : names);
	});

/** What a screen reader says of a day: the whole date, where it is in the range, and what is under it. */
export function dayLabel(date: LocalDate, position: RangePosition, decoration: DayDecoration | null | undefined, formats: LocaleFormats, strings: Strings): string {
	const place = { none: undefined, start: strings.rangeStart, startAndEnd: strings.rangeStart, middle: strings.inRange, end: strings.rangeEnd }[position];
	const parts = [formats.date(date, 'full'), place, decoration?.contentDescription ?? decoration?.text].filter((it) => it !== undefined);
	return parts.length === 1 ? parts[0]! : formats.list(parts, 'unit');
}
