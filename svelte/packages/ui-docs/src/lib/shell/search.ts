import type { SearchEntry } from '#content/types.ts';

export interface Result {
	entry: SearchEntry;
	/** Some of the words round what was found, where it was in the words. */
	excerpt: string;
}

const fold = (text: string) => text.toLowerCase();

/** Around the first of [words], cut at spaces. */
function excerpt(text: string, words: readonly string[], room = 110): string {
	const low = fold(text);
	const at = Math.max(0, Math.min(...words.map((word) => low.indexOf(word)).filter((found) => found >= 0), text.length));
	const from = at < 40 ? 0 : text.indexOf(' ', at - 40) + 1;
	const cut = text.slice(from, from + room);
	const whole = from + room >= text.length ? cut : `${cut.slice(0, cut.lastIndexOf(' '))}…`;
	return from ? `…${whole}` : whole;
}

/**
 * The pages and headings that have every word of [query], best first: a page
 * called that, then one whose name starts with it, then a heading, and then the
 * words in between. A page is there once, by the best of it, with one heading
 * besides.
 */
export function search(entries: readonly SearchEntry[], query: string, limit = 24): Result[] {
	const words = fold(query).split(/[\s./]+/).filter(Boolean);
	if (!words.length) return [];
	const whole = words.join('');
	const scored: { score: number; at: number; entry: SearchEntry }[] = [];
	entries.forEach((entry, at) => {
		const title = fold(entry.title);
		const names = fold(entry.names ?? '');
		const text = fold(entry.text);
		let score = 0;
		for (const word of words) {
			const inTitle = title.indexOf(word);
			if (inTitle === 0 || (inTitle > 0 && /[^\p{L}\p{N}]/u.test(title[inTitle - 1]!))) score += 60;
			else if (inTitle > 0) score += 35;
			else if (names.includes(word)) score += 25;
			else if (text.includes(word)) score += 8;
			else return;
		}
		// `bottom sheet` is `BottomSheet`.
		const called = title.split(' / ').map((name) => name.replace(/[^\p{L}\p{N}]/gu, ''));
		if (called.includes(whole)) score += 200;
		else if (called.some((name) => name.startsWith(whole))) score += 80 - Math.min(40, title.length);
		if (!entry.at) score += 30;
		// What changed about a thing comes after the thing.
		if (entry.path === 'changelog' || entry.path === 'migrating') score -= 50;
		scored.push({ score, at, entry });
	});
	// Names that are one word in the title and two in the question.
	if (words.length > 1) {
		entries.forEach((entry, at) => {
			if (scored.some((each) => each.at === at)) return;
			if (fold(entry.title).replace(/[^\p{L}\p{N}]/gu, '').includes(whole)) scored.push({ score: entry.at ? 100 : 180, at, entry });
		});
	}
	scored.sort((a, b) => b.score - a.score || a.at - b.at);
	const seen = new Map<string, number>();
	return scored
		.filter(({ entry }) => {
			const times = seen.get(entry.path) ?? 0;
			seen.set(entry.path, times + 1);
			return times < 2;
		})
		.slice(0, limit)
		.map(({ entry }) => ({ entry, excerpt: excerpt(entry.text, words) }));
}
