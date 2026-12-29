/**
 * Decides what may be typed: given the text an edit would leave, answers with
 * the text to keep, or `null` to refuse the edit. `inserted` is what the edit
 * put in, and empty where it only took something out.
 *
 * It is asked as the edit arrives, so what is refused never reaches the field,
 * and the best error message is the one that never has to appear. Judge kindly:
 * whoever types `-0.5` passes through `-`, `-0` and `-0.`.
 *
 * ```svelte
 * <TextField label="Stop code" inputTransformation={[InputTransformation.digitsOnly(), InputTransformation.limit(5)]} />
 * ```
 */
export type InputTransformation = (text: string, inserted: string) => string | null;

/**
 * Shows a field's text with more in it than the field holds: the spaces of a
 * phone number, the colon of a time. `bind:value` and a form have the text as it
 * was typed, without them.
 *
 * It can only put things in. What is typed is always shown.
 */
export interface OutputTransformation {
	/** What to show, and before which character of `text`, in order. */
	separators(text: string): readonly { at: number; text: string }[];
}

const digit = /^\p{Nd}*$/u;

/** Whether `text` is a number, or on its way to being one, under these rules. */
export function admitsNumber(text: string, allowDecimal: boolean, allowNegative: boolean, maxLength?: number, point = '.'): boolean {
	if (maxLength !== undefined && text.length > maxLength) return false;
	const body = allowNegative && text.startsWith('-') ? text.slice(1) : text;
	if (!allowDecimal) return digit.test(body);
	const parts = body.split(point).flatMap((it) => it.split('.'));
	return parts.length <= 2 && parts.every((it) => digit.test(it));
}

const kept = (admitted: (text: string) => boolean): InputTransformation => (text) => (admitted(text) ? text : null);

/** The library's filters, for a field's `inputTransformation`. Give it several in a list, and each has to agree. */
export const InputTransformation = {
	/** Digits and nothing else. */
	digitsOnly: (): InputTransformation => kept((text) => digit.test(text)),
	/**
	 * Digits, with one decimal point, and one minus at the front if it is allowed.
	 *
	 * `decimalSeparator` is the reader's own, `,` in German, and is taken as well
	 * as `.`, which a pasted number may have. `theme.formats.parseDecimal` reads
	 * either.
	 */
	decimal: (allowNegative = false, decimalSeparator = '.'): InputTransformation =>
		kept((text) => admitsNumber(text, true, allowNegative, undefined, decimalSeparator)),
	/** A whole number, with one minus at the front if it is allowed. */
	integer: (allowNegative = false): InputTransformation => kept((text) => admitsNumber(text, false, allowNegative)),
	/**
	 * At most `max` characters. An edit past them is refused whole, and a paste
	 * isn't cut short as HTML's `maxlength` would: a card number that doesn't fit
	 * is the wrong thing, and keeping its start would hide that.
	 */
	limit: (max: number): InputTransformation => kept((text) => text.length <= max),
};

/** Several filters as one, each given what the last one kept. */
export function together(filters: InputTransformation | readonly InputTransformation[] | undefined): InputTransformation | undefined {
	if (filters === undefined || typeof filters === 'function') return filters;
	return (text, inserted) => filters.reduce<string | null>((now, filter) => (now === null ? null : filter(now, inserted)), text);
}

/**
 * Shows characters in groups, without changing what is held.
 *
 * ```ts
 * // Held: '0412345678'   Shown: '0412 345 678'
 * new MaskTransformation([4, 3, 3], ' ');
 * ```
 *
 * Any past the last group make one of their own, however many there are. To
 * refuse them is an `inputTransformation`'s work.
 */
export class MaskTransformation implements OutputTransformation {
	readonly #groups: readonly number[];
	readonly #separator: string;

	/**
	 * @param groups How many characters are in each group, in order.
	 * @param separator What is drawn between groups.
	 */
	constructor(groups: readonly number[], separator = ' ') {
		this.#groups = groups;
		this.#separator = separator;
	}

	separators(text: string) {
		let end = 0;
		return this.#groups
			.map((size) => ({ at: (end += size), text: this.#separator }))
			.filter(({ at }) => at > 0 && at < text.length);
	}
}

/**
 * How a `PhoneField` groups the digits it is given, and how many it takes.
 *
 * Numbers are written differently in every country and often within one, so the
 * field doesn't guess. An app that knows its readers' country says how.
 */
export class PhoneFormat {
	/** Up to fifteen digits, the most a number has anywhere, as they are typed. */
	static readonly none = new PhoneFormat([], 15);
	/** `0412 345 678`. */
	static readonly australianMobile = new PhoneFormat([4, 3, 3]);

	/** The size of each group, in order. Empty for none. */
	readonly groups: readonly number[];
	/** The most digits the field takes. */
	readonly maxDigits: number;

	/**
	 * @param groups How many digits are in each group, in order. Empty for none.
	 * @param maxDigits The most digits the field takes. As many as the groups hold, where it is left out.
	 */
	constructor(groups: readonly number[], maxDigits: number = groups.reduce((sum, it) => sum + it, 0)) {
		this.groups = groups;
		this.maxDigits = maxDigits;
	}
}

/**
 * A phone number in `format`'s groups. There is no default, because a mask for
 * the wrong country is worse than none.
 *
 * @param format How the number's digits are grouped.
 */
export function phoneMask(format: PhoneFormat): OutputTransformation {
	return new MaskTransformation(format.groups);
}

/**
 * A payment card's number: `1234 5678 9012 3456`, or `[4, 6, 5]` for an American Express card's.
 *
 * @param groups How many digits are in each group, in order.
 */
export function cardMask(groups: readonly number[] = [4, 4, 4, 4]): OutputTransformation {
	return new MaskTransformation(groups);
}

/** `12:34`: a 24-hour time typed as four digits. */
export function timeMask(): OutputTransformation {
	return new MaskTransformation([2, 2], ':');
}
