import { quantityOf } from '../theme/quantity.ts';
import type { Strings } from '../theme/generated/strings.ts';
import type { LocaleFormats } from './locale-formats.ts';

/**
 * A language that doesn't exist, for finding what a real one would break.
 *
 * - `accented`: every letter with an accent, every string in brackets and about
 *   40% longer, as German runs. A word still in plain English was written into a
 *   component, and a bracket cut off is a label that doesn't fit.
 * - `bidi`: every string reversed, the layout right to left and the digits
 *   Arabic. What still reads left to right was laid out by hand.
 * - `tall`: marks stacked above and below every letter, as in Vietnamese and
 *   Thai. A mark cut off is a box or a line too short for half the world.
 */
export type PseudoLocale = 'accented' | 'bidi' | 'tall';

const plain = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ';
const accented = 'àƀçđéƒĝĥîĵķĺɱñöþǫŕšţûṽŵẋýžÀƁÇĐÉƑĜĤÎĴĶĹṀÑÖÞǪŔŠŢÛṼŴẊÝŽ';
const accents = new Map([...plain].map((letter, at) => [letter, accented[at]!]));

/** Two marks above a letter and one below, as Vietnamese writes `ệ`. */
const stacked = '\u0302\u0301\u0323';

/**
 * `text` in a pseudo-locale. Anything that isn't a letter is left alone.
 *
 * @param text The words to change.
 * @param mode How the words are changed: accents and extra length, right to left, or tall letters.
 */
export function pseudoLocalise(text: string, mode: PseudoLocale): string {
	if (!text) return text;
	if (mode === 'bidi') return `\u202E${text}\u202C`;
	if (mode === 'tall') return text.replace(/\p{L}/gu, (letter) => letter + stacked);
	const letters = text.match(/\p{L}/gu)?.length ?? 0;
	const longer = '·'.repeat(Math.max(1, Math.ceil(letters * 0.4)));
	return `[${[...text].map((letter) => accents.get(letter) ?? letter).join('')} ${longer}]`;
}

/**
 * Every word in these strings, and every phrase once it is filled in.
 *
 * @param strings The words to change.
 * @param mode How the words are changed: accents and extra length, right to left, or tall letters.
 */
export function pseudoLocalisedStrings(strings: Strings, mode: PseudoLocale): Strings {
	const words = Object.entries(strings).map(([name, value]: [string, string | ((...given: never[]) => string)]) => [
		name,
		typeof value === 'string' ? pseudoLocalise(value, mode) : (...given: never[]) => pseudoLocalise(value(...given), mode),
	]);
	return Object.fromEntries(words) as Strings;
}

/**
 * The words of these formats, and for `bidi` their digits as well.
 *
 * @param formats The formats whose words to change.
 * @param mode How the words are changed: accents and extra length, right to left, or tall letters.
 */
export function pseudoLocalisedFormats(formats: LocaleFormats, mode: PseudoLocale): LocaleFormats {
	const bidi = mode === 'bidi';
	const number = (text: string) => (bidi ? text.replace(/[0-9]/g, (digit) => String.fromCharCode(0x0660 + Number(digit))) : text);
	const words = (text: string) => pseudoLocalise(text, mode);
	const both = (text: string) => words(number(text));
	const integer = (value: number) => number(formats.integer(value));
	return {
		...formats,
		symbols: bidi ? { ...formats.symbols, zeroDigit: '٠' } : formats.symbols,
		integer,
		digits: (value) => number(formats.digits(value)),
		decimal: (value, fractionDigits) => number(formats.decimal(value, fractionDigits)),
		percent: (fraction, fractionDigits) => number(formats.percent(fraction, fractionDigits)),
		currency: (amount, currency) => number(formats.currency(amount, currency)),
		quantity: (count) => quantityOf(count, integer(count), formats.pluralCategory(count)),
		monthName: (month, width, standalone) => words(formats.monthName(month, width, standalone)),
		weekdayName: (day, width, standalone) => words(formats.weekdayName(day, width, standalone)),
		dayPeriod: (time) => words(formats.dayPeriod(time)),
		date: (date, style) => both(formats.date(date, style)),
		monthAndYear: (date) => both(formats.monthAndYear(date)),
		time: (time) => both(formats.time(time)),
		dateTime: (date, time) => both(formats.dateTime(date, time)),
		relativeTime: (value, unit) => both(formats.relativeTime(value, unit)),
		relativeNow: () => words(formats.relativeNow()),
		// The items are done already, and doing them again would stack a letter's
		// marks twice. Turned round, twice is harmless and the joiners need it.
		list: (items, style) => (bidi ? words(formats.list(items, style)) : formats.list(items, style)),
		withConventions: (conventions) => pseudoLocalisedFormats(formats.withConventions(conventions), mode),
	};
}
