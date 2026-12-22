const digit = /\p{Nd}/u;
const letter = /\p{L}/u;
const rightToLeft = /[\u0590-\u08FF\uFB1D-\uFDFF\uFE70-\uFEFF]/;

/** A digit, which rolls, or the characters between two, which are kept together so that their letters join and kern. */
export interface CounterPart {
	text: string;
	digit: boolean;
	/** Where it starts in the whole. */
	at: number;
}

export function counterParts(text: string): CounterPart[] {
	const parts: CounterPart[] = [];
	let at = 0;
	for (const character of text) {
		const isDigit = digit.test(character);
		const last = parts.at(-1);
		if (!isDigit && last && !last.digit) last.text += character;
		else parts.push({ text: character, digit: isDigit, at });
		at += character.length;
	}
	return parts;
}

/** Which way the whole is read, by its first letter. A number with no letters is left to right in every language. */
export function counterDirection(text: string): 'ltr' | 'rtl' {
	for (const character of text) if (letter.test(character)) return rightToLeft.test(character) ? 'rtl' : 'ltr';
	return 'ltr';
}

/** Whether the character at `at` of `text` is about to change for `next`. The two are lined up by their ends, as numbers are. */
export function changes(text: string, next: string, at: number): boolean {
	return next[at - (text.length - next.length)] !== text[at];
}

/** How long one shake takes, there and back: about as fast as a phone's own. */
const period = 180;

/** The shake that warns of a fall, a share of its height either way. It starts and ends at rest. */
export function wiggle(milliseconds: number): number[] {
	const cycles = Math.max(1, Math.floor(milliseconds / period));
	return [0, ...Array.from({ length: cycles * 2 }, (_, leg) => (leg % 2 ? -1 : 1)), 0];
}
