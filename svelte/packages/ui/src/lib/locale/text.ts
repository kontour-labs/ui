/**
 * `text` as a unit of its own direction inside whatever line it lands in.
 *
 * A count like `+3` begins with a character that has no direction, which takes
 * that of the text round it: in Arabic it reads `3+`. The marks put round it
 * draw nothing. In markup `<bdi>` does the same; this is for a string, such as
 * one going into an `aria-label` or a phrase of the app's.
 *
 * @param text The text to keep in its own direction.
 */
export function bidiIsolated(text: string): string {
	return `\u2068${text}\u2069`;
}

/** The accents of Latin, Greek and Cyrillic, Hebrew's points and Arabic's vowel marks. */
const accents =
	/[\u0300-\u036F\u1AB0-\u1AFF\u1DC0-\u1DFF\u20D0-\u20FF\uFE20-\uFE2F\u0591-\u05BD\u05BF\u05C1\u05C2\u05C4\u05C5\u05C7\u064B-\u065F\u0670]/g;

const alike: Record<string, string> = { ı: 'i', ß: 'ss', ς: 'σ', ſ: 's' };

/**
 * `lowered`, already in lower case, as a search compares it. Only marks that
 * are accents go. An Indic vowel sign or a Thai tone mark is a letter of its
 * script, and without it the word is a different word.
 */
export function folded(lowered: string): string {
	return lowered
		.normalize('NFD')
		.replace(accents, '')
		.replace(/[ıßςſ]/g, (letter) => alike[letter]!);
}

let segmenter: Intl.Segmenter | undefined;

/** The first character a reader would count, which may be several code points. */
export function firstGrapheme(text: string): string {
	segmenter ??= new Intl.Segmenter(undefined, { granularity: 'grapheme' });
	for (const { segment } of segmenter.segment(text)) return segment;
	return '';
}
