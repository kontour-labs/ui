import { expect, it } from 'vitest';
import type { SearchEntry } from '#content/types.ts';
import { search } from './search.ts';

const entry = (path: string, title: string, more: Partial<SearchEntry> = {}) => ({ path, title, text: '', ...more }) as SearchEntry;
const entries = [
	entry('changelog', 'Changelog'),
	entry('changelog', '0.5.0', { at: '050', text: 'Button is faster.' }),
	entry('components/button', 'Button', { names: 'Button TextButton' }),
	entry('components/button', 'Sizes', { at: 'sizes', text: 'A button is one of five sizes, and each reads its height from the theme.' }),
	entry('components/icon-button', 'IconButton'),
	entry('components/bottom-sheet', 'BottomSheet'),
];
const found = (query: string) => search(entries, query).map(({ entry }) => entry.at ? `${entry.path}#${entry.at}` : entry.path);

it('puts the page of that name first, and what changed about it last', () => {
	expect(found('button')[0]).toBe('components/button');
	expect(found('button').at(-1)).toBe('changelog#050');
});
it('finds a name written as words', () => expect(found('bottom sheet')).toEqual(['components/bottom-sheet']));
it('finds a page by the other names on it', () => expect(found('textbutton')).toEqual(['components/button']));
it('needs every word', () => {
	expect(found('five sizes')).toEqual(['components/button#sizes']);
	expect(found('five carrots')).toEqual([]);
	expect(found('  ')).toEqual([]);
});
it('shows the words round what it found', () => expect(search(entries, 'height')[0]!.excerpt).toContain('its height from'));
