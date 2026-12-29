import type { InputTransformation } from './transformations.ts';

const digit = /^\p{Nd}$/u;
const letterOrDigit = /^[A-Za-z0-9]$/;

/**
 * A digit of any script as the one on every keyboard: `٤` is `4`. A reader whose
 * keyboard has their own digits is still typing the code they were sent.
 */
function plainDigit(character: string): string {
	if (!digit.test(character)) return character;
	// Unicode keeps each script's ten together and in order, so its value is how many come before it.
	const at = character.charCodeAt(0);
	let before = 0;
	while (digit.test(String.fromCharCode(at - 1 - before))) before++;
	return String(before % 10);
}

/** The characters of `text` that a code may have, however it was written: `123-456` is `123456`. */
export function codeCharacters(text: string, allowLetters: boolean): string {
	return Array.from(text, plainDigit)
		.filter((it) => letterOrDigit.test(it) && (allowLetters || digit.test(it)))
		.join('');
}

/**
 * What typing and pasting do to a code. A whole code takes the place of what is
 * there, a paste too long is cut short, and a character with no box to go in is
 * refused, rather than pushing the last one out.
 */
export function codeFilter(length: number, allowLetters: boolean): InputTransformation {
	return (text, inserted) => {
		const put = codeCharacters(inserted, allowLetters);
		if (inserted && !put) return null;
		if (put.length >= length) return put.slice(0, length);
		const next = codeCharacters(text, allowLetters);
		if (next.length <= length) return next;
		return put.length === 1 ? null : next.slice(0, length);
	};
}

/** The boxes that are lit, from the first up to `to`: the one that is typed in next, or all that are selected. */
export function litBoxes(start: number, end: number, length: number): { from: number; to: number; selected: boolean } {
	if (start < end) return { from: start, to: end, selected: true };
	// Past a full code there is no box, and the last one says where the focus is.
	const at = Math.min(start, length - 1);
	return { from: at, to: at + 1, selected: false };
}
