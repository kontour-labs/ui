import { describe, expect, it } from 'vitest';
import { paginationSlots, widestWindow } from './pagination.ts';

/** As a reader sees it: from 1, with a gap as `…`. */
const row = (page: number, pageCount: number, window?: number) =>
	paginationSlots(page, pageCount, window)
		.map((slot) => (slot.type === 'gap' ? '…' : slot.index + 1))
		.join(' ');

// Compose's own cases, from `NavLogicTest`.
describe('paginationSlots', () => {
	it.each([
		[0, 5, undefined, '1 2 3 4 5'],
		[0, 7, undefined, '1 2 3 4 5 6 7'],
		[0, 40, undefined, '1 2 … 40'],
		[19, 40, undefined, '1 … 19 20 21 … 40'],
		[39, 40, undefined, '1 … 39 40'],
		[3, 40, undefined, '1 2 3 4 5 … 40'],
		[19, 40, 2, '1 … 18 19 20 21 22 … 40'],
		[0, 0, undefined, ''],
		[0, 1, undefined, '1'],
	])('page %i of %i, window %s', (page, pageCount, window, expected) => {
		expect(row(page, pageCount, window)).toBe(expected);
	});

	it('collapses as soon as that is shorter', () => {
		expect(paginationSlots(0, 8).length).toBeLessThan(8);
	});

	it('always has both ends and the page itself, each once and in order', () => {
		for (const pageCount of [1, 6, 8, 9, 40])
			for (let page = 0; page < pageCount; page++) {
				const pages = paginationSlots(page, pageCount).flatMap((slot) => (slot.type === 'page' ? [slot.index] : []));
				expect(pages).toEqual([...new Set(pages)].sort((one, other) => one - other));
				expect(pages).toEqual(expect.arrayContaining([0, page, pageCount - 1]));
			}
	});
});

describe('widestWindow', () => {
	const finger = { button: 44, arrow: 44, gap: 4 };

	it('gives up numbers, and never goes past none', () => {
		expect(widestWindow(19, 40, 2, { ...finger, available: 1000 })).toBe(2);
		// 7 buttons of 44, 2 gaps of 24 and 8 spaces of 4 are 388.
		expect(widestWindow(19, 40, 2, { ...finger, available: 388 })).toBe(1);
		expect(widestWindow(19, 40, 2, { ...finger, available: 387 })).toBe(0);
		expect(widestWindow(19, 40, 2, { ...finger, available: 10 })).toBe(0);
		// For a mouse, an arrow is a little wider than a page.
		expect(widestWindow(19, 40, 1, { button: 36, arrow: 40, gap: 4, available: 340 })).toBe(1);
		expect(widestWindow(19, 40, 1, { button: 36, arrow: 40, gap: 4, available: 339 })).toBe(0);
	});
});
