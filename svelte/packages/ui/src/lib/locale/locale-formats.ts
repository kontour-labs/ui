import { quantityOf, type PluralCategory, type Quantity } from '../theme/quantity.ts';
import { DateTimeConventions, type Conventions } from './conventions.ts';
import type { DayOfWeek, LocalDate, LocalTime } from './date-time.ts';
import { english, type Language } from './english.ts';
import { dateOrderOf, fromIntl, kept, symbolsOf, written } from './intl.ts';
import { defaultLocale, firstDayOf, usableTag } from './locale-tag.ts';
import { parseNumber } from './parse-number.ts';
import { firstGrapheme, folded } from './text.ts';

/** How much of a name to write: `Wednesday`, `Wed`, `W`. */
export type NameWidth = 'wide' | 'abbreviated' | 'narrow';

/** The four lengths a date comes in: `5/6/26`, `5 Jun 2026`, `5 June 2026`, `Friday, 5 June 2026`. */
export type DateStyle = 'short' | 'medium' | 'long' | 'full';

/** `a, b and c`, `a, b or c`, and `a, b, c` for units, as in `3 ft, 7 in`. */
export type ListStyle = 'and' | 'or' | 'unit';

/** The unit `relativeTime` counts in. */
export type RelativeUnit = 'second' | 'minute' | 'hour' | 'day' | 'week' | 'month' | 'year';

/** One of the parts a time is written in. */
export type TimePart = 'hour' | 'minute' | 'dayPeriod';

/** How `time` lays a time out, for a component that builds one from fields. */
export interface TimeLayout {
	/** The parts in reading order. Korean and Japanese put the day period first. */
	readonly parts: readonly TimePart[];
	/** What goes between the hour and the minute: `:` nearly everywhere, `.` in Finnish and Danish. */
	readonly separator: string;
	/** Whether the hour is two digits: `09:05` or `9:05`. */
	readonly hourPadded: boolean;
}

/** The characters numbers are written with. */
export interface NumberSymbols {
	/** The locale's zero. The other nine follow it in Unicode. */
	readonly zeroDigit: string;
	/** What is between a number and its fraction: the point of 1.5. */
	readonly decimalSeparator: string;
	/** What is between the thousands: the comma of 1,000. */
	readonly groupingSeparator: string;
	/** What goes before a number under zero. */
	readonly minusSign: string;
	/** What a percentage is written with. */
	readonly percentSign: string;
	/** How many digits are in the group next to the separator. */
	readonly groupingSize: number;
	/** How many are in every group after it: 2 in India, so `1,23,45,678`. */
	readonly secondaryGroupingSize: number;
	/** How many digits come before the first separator for there to be one: 2 in Spanish, which writes `1000` and `10.000`. */
	readonly minimumGroupingDigits: number;
}

/**
 * Everything about how this reader writes things that is not words: numbers,
 * dates, times, lists and plurals, and the few operations on text that depend on
 * the language it is in.
 *
 * ```ts
 * const theme = useTheme();
 * theme.formats.integer(12345); // 12,345   12.345   ١٢٬٣٤٥
 * theme.formats.date({ year: 2026, month: 6, day: 5 }); // 5 Jun 2026   Jun 5, 2026
 * ```
 *
 * `KontourTheme` makes them for its `locale`, and everything in the library that
 * puts a number, a date or a list on screen goes through them. **Read them where
 * they are used**, `theme.formats.integer(n)`, and not once into a `const`: they
 * change when the locale does.
 *
 * Three ways to change one thing, cheapest first: a tag that says it,
 * `en-AU-u-hc-h23` for a 24-hour clock or `-u-fw-mon` for weeks from Monday;
 * `withConventions`; or an object of your own, `{ ...formats, time: mine }`.
 *
 * English is the library's own, so that it is the same in every browser and on
 * the server. Every other language is `Intl`'s.
 */
export interface LocaleFormats {
	/** The locale these are for, as a language tag. */
	readonly locale: string;
	/** The clock, the order of a date and the first day of the week that it writes by. */
	readonly conventions: DateTimeConventions;
	/** The digits and separators numbers are written with. */
	readonly symbols: NumberSymbols;
	/** Which parts a time has and in what order, for a picker to build its fields from. */
	readonly timeLayout: TimeLayout;

	/** A whole number, grouped: `12,345`, `12.345`, `1,23,456`. */
	integer(value: number): string;
	/** A number in this locale's digits with no grouping: a year, a day of the month, a code. */
	digits(value: number): string;
	/** A number with exactly this many digits after the separator, one by default, and a half rounded away from zero. */
	decimal(value: number, fractionDigits?: number): string;
	/** A share of a whole: `0.42` is `42%`, `42 %` or `%42`. */
	percent(fraction: number, fractionDigits?: number): string;
	/**
	 * An amount of money, in an ISO 4217 currency: `3.2` in `'EUR'` is `€3.20` to
	 * an American and `3,20 €` to a German. Keep money in whole cents and divide
	 * only here, since a sum of fractions drifts.
	 */
	currency(amount: number, currency: string): string;
	/** Reads a number a reader typed, in this locale's separators or Western ones. `null` if it isn't one. */
	parseDecimal(text: string): number | null;

	/** Which plural form a count takes in this language. */
	pluralCategory(count: number): PluralCategory;
	/** A count, written out and with its plural form, ready for a phrase in `Strings`. */
	quantity(count: number): Quantity;

	/** A month's name, from 1 for January: as a heading, or with `standalone` false as it is inside a date. */
	monthName(month: number, width?: NameWidth, standalone?: boolean): string;
	/** A day's name, on its own or inside a date. */
	weekdayName(day: DayOfWeek, width?: NameWidth, standalone?: boolean): string;
	/** Morning or afternoon, in this language's words. */
	dayPeriod(time: LocalTime): string;

	/** A date, `medium` where no style is given. */
	date(date: LocalDate, style?: DateStyle): string;
	/** A month with its year, as a calendar heads its page. */
	monthAndYear(date: LocalDate): string;
	/** A time of day, on this reader's clock. */
	time(time: LocalTime): string;
	/** A date and a time together. */
	dateTime(date: LocalDate, time: LocalTime): string;

	/** An amount of time from now, where a negative one is past: `in 5 min`, `vor 5 Min.`. */
	relativeTime(value: number, unit: RelativeUnit): string;
	/** The word for this moment. */
	relativeNow(): string;

	/** Items joined the way this language joins them. */
	list(items: readonly string[], style?: ListStyle): string;

	/** Text as a search compares it, without its case or its accents, so that `zurich` finds `Zürich`. */
	foldForSearch(text: string): string;
	/** The first character a reader would count: an accented letter, a flag, a Hindi syllable. */
	firstGrapheme(text: string): string;
	/** Capitals, as this language writes them: `i` is `İ` in Turkish. */
	uppercase(text: string): string;
	/** In small letters, as this language writes them. */
	lowercase(text: string): string;

	/** These formats with some conventions changed. Any left out stay as they are. */
	withConventions(conventions: Conventions): LocaleFormats;
}

/** What a locale is, before any conventions are chosen. */
interface Locale {
	tag: string;
	symbols: NumberSymbols;
	language: Language;
	numbers: (options: Intl.NumberFormatOptions) => Intl.NumberFormat;
	plurals: Intl.PluralRules | undefined;
	/** The library's own English, whose money is its own as well. */
	pinned: boolean;
}

/** The part of a formatter's options that differ, as a key to keep it by. */
function numbersIn(tag: string): Locale['numbers'] {
	const made = kept((options: string) => new Intl.NumberFormat(tag, JSON.parse(options) as Intl.NumberFormatOptions));
	// Nothing is written `-0`: a thing that rounds to nothing isn't less than it.
	return (options) => made(JSON.stringify({ signDisplay: 'negative', ...options }));
}

const localeOf = (tag: string, pinned = false): Locale => {
	// Asked for a language it hasn't got, `Intl` answers in whichever the machine
	// it is on is set to, so a server and a browser would answer differently.
	const known = Intl.NumberFormat.supportedLocalesOf(tag).length > 0;
	const source = known ? tag : 'en';
	const { language, region = '' } = new Intl.Locale(source);
	const symbols = symbolsOf(source);
	const numbers = numbersIn(source);
	const zero = symbols.zeroDigit.codePointAt(0)!;
	const local = (text: string) => text.replace(/\d/g, (digit) => String.fromCodePoint(zero + Number(digit)));
	const integer = (value: number) => numbers({ maximumFractionDigits: 0 }).format(value);
	return {
		tag,
		symbols,
		numbers,
		language: language === 'en' ? english(region, local, integer) : fromIntl(source),
		plurals: known ? new Intl.PluralRules(source) : undefined,
		pinned,
	};
};

const fraction = (digits: number) => {
	const places = Math.min(Math.max(Math.trunc(digits), 0), 15);
	return { minimumFractionDigits: places, maximumFractionDigits: places };
};

function formatsOf(locale: Locale, conventions: DateTimeConventions): LocaleFormats {
	const { tag, symbols, language, numbers, plurals } = locale;

	const integer = (value: number) => numbers({ maximumFractionDigits: 0 }).format(value);
	const decimal = (value: number, fractionDigits = 1) => numbers(fraction(fractionDigits)).format(value);
	const date = (it: LocalDate, style: DateStyle = 'medium') => language.date(it, style, conventions.dateOrder);
	const time = (it: LocalTime) => written(language.time(it, conventions.hourCycle));
	const pluralCategory = (count: number) => plurals?.select(count) ?? 'other';
	const lowercase = (text: string) => text.toLocaleLowerCase(tag);

	const example = language.time({ hour: 9, minute: 5 }, conventions.hourCycle);
	const at = (type: TimePart) => example.findIndex((it) => it.type === type);
	const timeLayout: TimeLayout = {
		parts: example.flatMap((it) => (it.type === 'literal' ? [] : [it.type])),
		separator: example.slice(at('hour') + 1, at('minute')).map((it) => it.value).join('') || ':',
		hourPadded: [...(example[at('hour')]?.value ?? '')].length > 1,
	};

	return {
		locale: tag,
		conventions,
		symbols,
		timeLayout,
		integer,
		digits: (value) => numbers({ maximumFractionDigits: 0, useGrouping: false }).format(value),
		decimal,
		percent: (it, fractionDigits = 0) => numbers({ style: 'percent', ...fraction(fractionDigits) }).format(it),
		currency(amount, currency) {
			const code = currency.trim().toUpperCase();
			// The library's own English knows one dollar, and calls the rest by their codes.
			const currencyDisplay = locale.pinned && code !== 'AUD' ? 'code' : 'symbol';
			try {
				return numbers({ style: 'currency', currency: code, currencyDisplay }).format(amount);
			} catch {
				// Not three letters, so not a currency. What was given is still the best thing to show.
				return `${code}\u00A0${decimal(amount, 2)}`;
			}
		},
		parseDecimal: (text) => parseNumber(text, symbols),
		pluralCategory,
		quantity: (count) => quantityOf(count, integer(count), pluralCategory(count)),
		monthName: (month, width = 'wide', standalone = true) => language.monthName(month, width, standalone),
		weekdayName: (day, width = 'wide', standalone = true) => language.weekdayName(day, width, standalone),
		dayPeriod: ({ hour }) => (hour < 12 ? language.am : language.pm),
		date,
		monthAndYear: (it) => language.monthAndYear(it),
		time,
		dateTime: (day, it) => language.joined(date(day), time(it)),
		// Adding nothing turns -0, which `Intl` reads as the past, into 0.
		relativeTime: (value, unit) => language.relativeTime(value + 0, unit),
		relativeNow: () => language.relativeNow,
		list: (items, style = 'and') => language.list(items, style),
		foldForSearch: (text) => folded(lowercase(text)),
		firstGrapheme,
		uppercase: (text) => text.toLocaleUpperCase(tag),
		lowercase,
		withConventions: ({ hourCycle, dateOrder, firstDayOfWeek }) =>
			formatsOf(
				locale,
				new DateTimeConventions({
					hourCycle: hourCycle ?? conventions.hourCycle,
					dateOrder: dateOrder ?? conventions.dateOrder,
					firstDayOfWeek: firstDayOfWeek ?? conventions.firstDayOfWeek,
				}),
			),
	};
}

function conventionsOf(tag: string): DateTimeConventions {
	const firstDayOfWeek = firstDayOf(tag);
	// One of a tag's own comes back from `Intl` too.
	const { hourCycle } = new Intl.DateTimeFormat(tag, { hour: 'numeric' }).resolvedOptions() as { hourCycle?: DateTimeConventions['hourCycle'] };
	return new DateTimeConventions({ hourCycle, dateOrder: dateOrderOf(tag), firstDayOfWeek });
}

/** How many locales are kept. A server may be sent any number of them, and shouldn't hold them all. */
const most = 64;
const made = new Map<string, LocaleFormats>();

/**
 * The formats for a locale, by its language tag: `'de-DE'`, `'en-AU-u-hc-h23'`.
 * What `KontourTheme` makes for its own, and the same object each time. A tag
 * that can't be read gets the library's own locale, `en-AU`.
 *
 * @param locale The language and region to write for.
 */
export function localeFormats(locale: string): LocaleFormats {
	const tag = usableTag(locale) ?? defaultLocale;
	let formats = made.get(tag);
	if (!formats) {
		const known = Intl.DateTimeFormat.supportedLocalesOf(tag).length > 0;
		formats = formatsOf(localeOf(tag), known ? conventionsOf(tag) : new DateTimeConventions({ firstDayOfWeek: firstDayOf(tag) }));
		if (made.size >= most) made.clear();
		made.set(tag, formats);
	}
	return formats;
}

let pinned: Locale | undefined;

/**
 * The library's own English, whatever machine it is on: a 24-hour clock, the day
 * first and weeks from Monday, unless told otherwise. What a test or a picture
 * should pin itself to.
 *
 * @param conventions What to change of the clock, the order of a date and the first day of the week. The rest stays the library's own.
 */
export function englishFormats(conventions: Conventions = {}): LocaleFormats {
	pinned ??= localeOf(defaultLocale, true);
	return formatsOf(pinned, new DateTimeConventions(conventions));
}
