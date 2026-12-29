/**
 * What a sentence can already end with, in any of the scripts an app may be in. After
 * it there can be a quotation mark, a bracket, and the marks nobody sees that keep
 * words of another direction to themselves.
 */
const ends = /([.!?\u2026\u3002\uFF61\uFF01\uFF1F\u061F\u06D4\u0964\u0965\u0589\u17D4\u104B\u1362])["'\u201D\u2019\u00BB\u203A)\]}\u300D\u300F\uFF09\u3011\u300B\u3009\u200E\u200F\u202C\u2069\s]*$/;

/**
 * `parts` with `separator` between them, but for its full stop after a part that has
 * one of its own: a tooltip's title is an app's words, and "Saved.. 3 stops" is read
 * out as it is written. The space after it stays.
 *
 * What `strings.sentences` is made of, and exported for an app that translates that:
 *
 * ```ts
 * sentences: (parts) => joinSentences(parts, '。')
 * ```
 *
 * @param parts The sentences, in order, each with a full stop of its own or without.
 * @param separator What goes between two of them, `". "` in English and `"。"` in Japanese.
 */
export function joinSentences(parts: readonly string[], separator: string): string {
	const space = separator.slice(separator.trimEnd().length);
	return parts
		.map((part, index) => {
			if (index === parts.length - 1) return part;
			const ended = part.trimEnd();
			const end = ends.exec(ended)?.[1];
			if (!end) return part + separator;
			// "Saved.3" is one word where the separator has no space of its own.
			return ended + (space || ('.!?'.includes(end) ? ' ' : ''));
		})
		.join('');
}
