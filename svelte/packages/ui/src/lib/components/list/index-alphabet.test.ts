import { readFileSync } from 'node:fs';
import { expect, test } from 'vitest';
import { localeFormats } from '../../locale/locale-formats.ts';
import { IndexAlphabet, indexedBy } from './index-alphabet.ts';
import { indexSlots, labelAt, landingSections } from './index-rail.ts';

const englishFormats = localeFormats('en');

interface Cases {
	files: [string, string, string][];
	locales: [string, string][];
	slots: [number, number, (number | [number, number])[]][];
	landing: [string, string[], number[]][];
}
const fixture = JSON.parse(readFileSync(new URL('../../../../../../../design/fixtures/index-alphabet.json', import.meta.url), 'utf8')) as Cases;
type Name = 'latin' | 'cyrillic' | 'greek' | 'hebrew' | 'arabic' | 'kana' | 'hangul';
const named = (names: string) =>
	names
		.split('+')
		.map((name) => IndexAlphabet[name as Name])
		.reduce((all, more) => all.plus(more));

test.each(fixture.files)('%s files %s under %s', (names, text, label) => expect(named(names).labelFor(text, englishFormats)).toBe(label));
test.each(fixture.locales)('the alphabet of %s', (locale, labels) => expect(IndexAlphabet.forLocale(locale).labels.join('')).toBe(labels));
test.each(fixture.slots)('%i labels in %i places', (count, fits, slots) =>
	expect(indexSlots(count, fits).map(({ first, last, dot }) => (dot ? [first, last] : first))).toEqual(slots),
);
test.each(fixture.landing)('a press on each of %s, with sections for %s', (labels, sections, wanted) =>
	expect(landingSections([...labels], sections.map((label, itemIndex) => ({ label, itemIndex })))).toEqual(wanted),
);

test('an alphabet of your own wins over the fold', () => {
	const swedish = IndexAlphabet.latin.plus(new IndexAlphabet(['Å', 'Ä', 'Ö']));
	expect(['Ödla', 'Åre', 'Oslo'].map((it) => swedish.labelFor(it, englishFormats))).toEqual(['Ö', 'Å', 'O']);
	expect(swedish.labels).toHaveLength(29);
});

test('a list is grouped in the order of the alphabet, and its headers are counted', () => {
	const names = ['banana', 'apple', '42nd', 'avocado'];
	const { groups, sections } = indexedBy(names, IndexAlphabet.latin, englishFormats, (it) => it);
	expect(groups).toEqual([
		{ label: 'A', items: ['apple', 'avocado'] },
		{ label: 'B', items: ['banana'] },
		{ label: '#', items: ['42nd'] },
	]);
	expect(sections.map((it) => it.itemIndex)).toEqual([0, 3, 5]);
	const bare = indexedBy(names, IndexAlphabet.latin, englishFormats, (it) => it, { leadingItems: 1, headers: false });
	expect(bare.sections.map((it) => it.itemIndex)).toEqual([1, 3, 4]);
});

test('a short rail has every label once, as itself or under a dot', () => {
	for (let count = 4; count <= 40; count++) {
		for (let fits = 1; fits < count; fits++) {
			const slots = indexSlots(count, fits);
			expect(slots.length).toBeLessThanOrEqual(Math.max(fits, 3));
			const covered = slots.flatMap(({ first, last }) => Array.from({ length: last - first + 1 }, (_, at) => first + at));
			expect(covered).toEqual(Array.from({ length: count }, (_, at) => at));
			expect(slots.some((slot, at) => slot.dot && slots[at + 1]?.dot)).toBe(false);
			expect([slots[0]!.dot, slots.at(-1)!.dot]).toEqual([false, false]);
		}
	}
});

test('a finger on a dot goes through each letter it stands for', () => {
	const slots = indexSlots(5, 3);
	expect([-5, 5, 10, 15, 19.9, 25, 100].map((y) => labelAt(y, slots, 0, 10))).toEqual([0, 0, 1, 2, 3, 4, 4]);
	expect(labelAt(5, [], 0, 10)).toBe(-1);
});
