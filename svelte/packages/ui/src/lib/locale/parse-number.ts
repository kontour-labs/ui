import type { NumberSymbols } from './locale-formats.ts';

const spaces = /[ \u00A0\u202F\u2009]/g;

/** The zeros of the digits a reader may type whatever the page is in: Arabic's and Persian's. */
const typedZeros = [0x0660, 0x06f0];

/** ASCII digits and an ASCII minus, whichever were typed, with the direction marks gone. */
function plain(text: string, zeroDigit: string): string {
	const zeros = [zeroDigit.codePointAt(0)!, ...typedZeros];
	let out = '';
	for (const letter of text.trim().replace(/[\u200E\u200F\u061C]/g, '').replace(/[\u2212\u2012\u2013]/g, '-')) {
		const code = letter.codePointAt(0)!;
		const zero = zeros.find((it) => code >= it && code <= it + 9);
		out += zero === undefined ? letter : String(code - zero);
	}
	return out;
}

/**
 * Reads a number a reader typed, in the locale's separators or in Western ones.
 *
 * The locale's decimal separator, where the text has one, is the point. Without
 * one, its grouping separator counts as grouping only with whole groups after
 * it: `1.234` is over a thousand to a German, and `4.5` is four and a half,
 * because nobody groups a single digit. Anything else is read as Western.
 */
export function parseNumber(text: string, symbols: NumberSymbols): number | null {
	const { decimalSeparator: point, groupingSeparator: group, minusSign } = symbols;
	let typed = plain(text, symbols.zeroDigit);
	if (minusSign && minusSign !== '-') typed = typed.replaceAll(minusSign, '-');

	const ungrouped = (value: string) => (group && !group.replace(spaces, '') ? value.replace(spaces, '') : value.replaceAll(group, ''));
	const isGrouped = (value: string, separator: string) => {
		if (!separator || !value.includes(separator)) return false;
		const [first, ...rest] = value.replace(/^-/, '').split(separator);
		return first !== '' && rest.every((it) => it.length === 3 || it.length === symbols.secondaryGroupingSize);
	};

	let western: string;
	if (point !== '.' && point && typed.includes(point)) {
		const at = typed.lastIndexOf(point);
		western = `${ungrouped(typed.slice(0, at))}.${typed.slice(at + point.length)}`;
	} else if (point === '.' && typed.includes('.')) western = ungrouped(typed);
	else if (isGrouped(typed, group)) western = ungrouped(typed);
	else if (isGrouped(typed, ',') && !typed.slice(0, typed.indexOf(',')).includes('.')) western = typed.replaceAll(',', '');
	else western = typed.replaceAll(',', '.');

	// `Number` alone would take `1e5`, `0x10` and an empty string.
	return /^-?(\d+\.?\d*|\.\d+)$/.test(western) ? Number(western) : null;
}
