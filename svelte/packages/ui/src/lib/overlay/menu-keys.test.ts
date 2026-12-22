import { describe, expect, it } from 'vitest';
import { letterOf, namedStop, nearestStop, nextStop, pageStop, type MenuStop } from './menu-keys.ts';

/** Rows by their names. One in brackets can't be chosen. */
const rows = (...names: string[]): MenuStop[] =>
	names.map((name) => ({ name: name.replace(/[()]/g, ''), enabled: !name.startsWith('(') }));
const fold = (text: string) => text.toLowerCase();

describe('the keys of a menu', () => {
	it('go to the next row that can be chosen, and round the ends', () => {
		const stops = rows('Copy', '(Cut)', 'Email', 'Message');
		expect(nextStop(stops, 0, 1)).toBe(2);
		expect(nextStop(stops, 2, -1)).toBe(0);
		expect(nextStop(stops, 3, 1)).toBe(0);
		expect(nextStop(stops, 0, -1)).toBe(3);
	});

	it('begin at the end the arrow comes from, or at what is chosen', () => {
		const stops = rows('(Undo)', 'Copy', 'Paste', '(Report)');
		expect(nextStop(stops, -1, 1)).toBe(1);
		expect(nextStop(stops, -1, -1)).toBe(2);
		expect(nextStop(stops, -1, 1, 2)).toBe(2);
		expect(nextStop(stops, -1, -1, 0)).toBe(2);
	});

	it('go nowhere where nothing can be chosen', () => {
		expect(nextStop([], -1, 1)).toBe(-1);
		expect(nextStop(rows('(Copy)', '(Cut)'), -1, 1)).toBe(-1);
		expect(nextStop(rows('(Copy)', '(Cut)'), 0, 1)).toBe(-1);
		expect(nearestStop(rows('(Copy)'), 0, 1)).toBe(-1);
	});

	it('go a page at a time, and stop at the ends', () => {
		const stops = rows('1', '2', '3', '(4)', '5', '(6)');
		expect(pageStop(stops, 0, 1, 2)).toBe(2);
		expect(pageStop(stops, 0, 1, 3)).toBe(4);
		expect(pageStop(stops, 4, 1, 3)).toBe(4);
		expect(pageStop(stops, 4, -1, 10)).toBe(0);
	});

	it('find a row by how it begins', () => {
		const stops = rows('Copy', 'Cut', '(Paste special)', 'Paste', 'Paste and match style', 'Delete');
		expect(namedStop(stops, 0, 'd', fold)).toBe(5);
		// The same letter again is the next that begins with it, and round.
		expect(namedStop(stops, 0, 'c', fold)).toBe(1);
		expect(namedStop(stops, 1, 'cc', fold)).toBe(0);
		// And a word may be of the row it is on.
		expect(namedStop(stops, 3, 'pa', fold)).toBe(3);
		expect(namedStop(stops, 3, 'PASTE A', fold)).toBe(4);
		expect(namedStop(stops, 0, 'x', fold)).toBe(-1);
	});

	it('know a letter from a key that does something', () => {
		expect(letterOf({ key: 'é' })).toBe('é');
		expect(letterOf({ key: '😀' })).toBe('😀');
		expect(letterOf({ key: ' ' })).toBe(' ');
		expect(letterOf({ key: 'Enter' })).toBeUndefined();
	});
});
