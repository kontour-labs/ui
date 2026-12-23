import type { IconEntry } from './icon-index.ts';
import { synonyms } from './synonyms.ts';

/**
 * The icons that answer `query`, closest first; every icon, in name order, for an
 * empty one.
 *
 * **Every word has to answer.** `arrow up` is the arrows that go up, not every
 * arrow and every up. Each word is scored by the best thing it matches, and an
 * icon's score is its words' sum:
 *
 * - 10, the name is the word: `home` for *home*;
 * - 9, the name starts with it: `home-2`;
 * - 8, a synonym names it or its family: `settings` for *gear*;
 * - 7, a word of the name starts with it: `user-check` for *check*;
 * - 6, it is the tag Tabler leads with: `home` for *house*;
 * - 5, it is one of Tabler's tags;
 * - 4, a word of a tag starts with it;
 * - 3, a word of the category starts with it: *build* for `Buildings`;
 * - 2, it is inside a word of the name;
 * - 1, it is one letter off a word of the name or a tag: *hosue*.
 *
 * Ties go to the plainer icon, the one with fewer words, so `home` before
 * `home-check`, and then to the name. A plural is tried singular too, so *houses*
 * finds what *house* does.
 *
 * `fold` takes the case and the accents off the query, in the reader's language.
 * Tabler's own names and tags are lower-case ASCII already.
 */
export function searchIcons(
	entries: readonly IconEntry[],
	query: string,
	fold: (text: string) => string = (text) => text.toLowerCase(),
): readonly IconEntry[] {
	const words = (fold(query).match(/[\p{L}\p{Nd}]+/gu) ?? []).map((word) => ({ word, forms: forms(word) }));
	if (!words.length) return entries;
	const scored: { entry: IconEntry; total: number }[] = [];
	for (const entry of entries) {
		let total = 0;
		for (const { word, forms } of words) {
			const score = wordScore(entry, word, forms);
			if (!score) {
				total = 0;
				break;
			}
			total += score;
		}
		if (total) scored.push({ entry, total });
	}
	return scored
		.sort((a, b) => b.total - a.total || a.entry.parts.length - b.entry.parts.length || (a.entry.name < b.entry.name ? -1 : 1))
		.map(({ entry }) => entry);
}

/** The word, and its singular if it reads as a plural: *houses*, *batteries*. */
function forms(word: string): string[] {
	if (word.length <= 3) return [word];
	const out = [word];
	if (word.endsWith('ies')) out.push(`${word.slice(0, -3)}y`);
	if (word.endsWith('es')) out.push(word.slice(0, -2));
	if (word.endsWith('s') && !word.endsWith('ss')) out.push(word.slice(0, -1));
	return out;
}

function formScore(entry: IconEntry, form: string): number {
	const starts = (word: string) => word.startsWith(form);
	if (entry.name === form) return 10;
	if (starts(entry.name)) return 9;
	if (synonyms.get(form)?.some((name) => entry.name === name || entry.name.startsWith(`${name}-`))) return 8;
	if (entry.parts.some(starts)) return 7;
	if (entry.tags[0] === form) return 6;
	if (entry.tags.includes(form)) return 5;
	if (entry.tagWords.some(starts)) return 4;
	if (entry.categoryWords.some(starts)) return 3;
	if (form.length >= 3 && entry.parts.some((part) => part.includes(form))) return 2;
	return 0;
}

function wordScore(entry: IconEntry, word: string, forms: readonly string[]): number {
	const best = Math.max(...forms.map((form) => formScore(entry, form)));
	if (best || word.length < 5) return best;
	const near = (other: string) => nearly(other, word);
	return entry.parts.some(near) || entry.tagWords.some(near) ? 1 : 0;
}

/** Whether they are one edit apart: a letter changed, added, dropped, or two swapped. */
export function nearly(a: string, b: string): boolean {
	if (a.length < 4 || Math.abs(a.length - b.length) > 1) return false;
	const [short, long] = a.length < b.length ? [a, b] : [b, a];
	let at = 0;
	while (at < short.length && short[at] === long[at]) at++;
	if (short.length < long.length) return short.slice(at) === long.slice(at + 1);
	return a.slice(at + 1) === b.slice(at + 1) || (a[at] === b[at + 1] && a[at + 1] === b[at] && a.slice(at + 2) === b.slice(at + 2));
}
