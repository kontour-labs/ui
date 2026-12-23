const rightToLeft = /[\u0590-\u08FF\uFB1D-\uFDFF\uFE70-\uFEFC\u{10800}-\u{10FFF}\u{1E800}-\u{1EFFF}]/u;

/**
 * Which way some words are read: what `dir="auto"` would make of them, by their
 * first letter. It is worked out here for what a stylesheet has to know as well,
 * the end that they fade at. Only `:dir()` could ask an element that has `auto`,
 * and an app's build turns that into a list of languages.
 */
export function directionOf(words: string): 'ltr' | 'rtl' {
	const letter = /\p{L}/u.exec(words)?.[0];
	return letter !== undefined && rightToLeft.test(letter) ? 'rtl' : 'ltr';
}
