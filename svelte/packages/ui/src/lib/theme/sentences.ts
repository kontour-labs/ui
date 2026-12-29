/** What a sentence can already end with, in any of the scripts an app may be in. */
const ends = /[.!?\u2026\u3002\uFF61\uFF01\uFF1F\u061F\u06D4\u0964\u0589]$/;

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
 */
export function joinSentences(parts: readonly string[], separator: string): string {
	const space = separator.slice(separator.trimEnd().length);
	return parts
		.map((part, index) => {
			if (index === parts.length - 1) return part;
			const ended = part.trimEnd();
			return ends.test(ended) ? ended + space : part + separator;
		})
		.join('');
}
