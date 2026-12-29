import { describe, expect, it } from 'vitest';
import { compactSlots, paginationSlots, widestWindow, type PaginationSlot } from './pagination.ts';

/** As a reader sees it: from 1, with a gap as `…`. */
const read = (slots: PaginationSlot[]) => slots.map((slot) => (slot.type === 'gap' ? '…' : slot.index + 1)).join(' ');
const row = (page: number, pageCount: number, window?: number) => read(paginationSlots(page, pageCount, window));

// Compose's own cases, from `NavLogicTest`.
describe('paginationSlots', () => {
	it.each([
		[0, 5, undefined, '1 2 3 4 5'],
		[0, 7, undefined, '1 2 3 4 5 6 7'],
		[0, 40, undefined, '1 2 3 4 5 … 40'],
		[19, 40, undefined, '1 … 19 20 21 … 40'],
		[39, 40, undefined, '1 … 36 37 38 39 40'],
		[3, 40, undefined, '1 2 3 4 5 … 40'],
		[19, 40, 2, '1 … 18 19 20 21 22 … 40'],
		[4, 40, undefined, '1 … 4 5 6 … 40'],
		[35, 40, undefined, '1 … 35 36 37 … 40'],
		[36, 40, undefined, '1 … 36 37 38 39 40'],
		[0, 40, 0, '1 2 3 … 40'],
		[3, 40, 0, '1 … 4 … 40'],
		[0, 0, undefined, ''],
		[0, 1, undefined, '1'],
	])('page %i of %i, window %s', (page, pageCount, window, expected) => {
		expect(row(page, pageCount, window)).toBe(expected);
	});

	it('collapses as soon as that is shorter', () => {
		expect(paginationSlots(0, 8).length).toBeLessThan(8);
	});

	it('has as many places on every page of a range, and a gap for two pages or more', () => {
		for (const window of [0, 1, 2])
			for (const pageCount of [2 * window + 6, 2 * window + 7, 40])
				for (let page = 0; page < pageCount; page++) {
					const slots = paginationSlots(page, pageCount, window);
					expect(slots).toHaveLength(2 * window + 5);
					slots.forEach((slot, at) => {
						const [before, after] = [slots[at - 1], slots[at + 1]];
						if (slot.type === 'gap' && before?.type === 'page' && after?.type === 'page') expect(after.index - before.index).toBeGreaterThan(2);
					});
				}
	});

	it('is three pages at the least', () => {
		expect([0, 1, 2, 19, 37, 38, 39].map((page) => read(compactSlots(page, 40)))).toEqual([
			'1 2 … 40',
			'1 2 … 40',
			'1 … 3 … 40',
			'1 … 20 … 40',
			'1 … 38 … 40',
			'1 … 39 40',
			'1 … 39 40',
		]);
		expect(read(compactSlots(2, 4))).toBe('1 2 3 4');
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

	it('gives up numbers, and is compact where even none does not fit', () => {
		const widest = (available: number, requested = 2) => widestWindow(40, requested, { ...finger, available });
		expect(widest(1000)).toBe(2);
		// 6 buttons and 2 arrows of 44, a gap of 24 and 8 spaces of 4 are 408.
		expect(widest(408)).toBe(1);
		expect(widest(407)).toBe(0);
		// And 4 buttons with 6 spaces are 312.
		expect(widest(312)).toBe(0);
		expect(widest(311)).toBe(-1);
		// For a mouse, an arrow is a little wider than a page.
		expect(widestWindow(40, 1, { button: 36, arrow: 40, gap: 4, available: 352 })).toBe(1);
		expect(widestWindow(40, 1, { button: 36, arrow: 40, gap: 4, available: 351 })).toBe(0);
	});

	it('counts a range that is shown whole as it is', () => {
		expect(widestWindow(5, 1, { ...finger, available: 5 * 44 + 2 * 44 + 6 * 4 })).toBe(1);
		expect(widestWindow(5, 1, { ...finger, available: 5 * 44 + 2 * 44 + 6 * 4 - 1 })).toBe(-1);
	});
});
