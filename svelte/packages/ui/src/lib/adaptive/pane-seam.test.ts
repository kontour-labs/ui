import { describe, expect, it } from 'vitest';
import { paneRange, seamKeyTarget } from './pane-seam.ts';

describe('the seam between two panes', () => {
	it('stops where either pane would go under its least', () => {
		expect(paneRange(2000)).toEqual([0.14, 0.86]);
		expect(paneRange(0)).toEqual([0, 1]);
	});
	it('is pinned to the middle where neither can have it', () => {
		expect(paneRange(400)).toEqual([0.5, 0.5]);
	});
	it('moves the way an arrow points, and by more for a page', () => {
		const range = paneRange(1200);
		const press = (key: string, rtl = false) => seamKeyTarget(key, 0.4, range, rtl);
		expect(press('ArrowRight')).toBeCloseTo(0.42);
		expect(press('ArrowLeft')).toBeCloseTo(0.38);
		expect(press('ArrowLeft', true)).toBeCloseTo(0.42);
		expect(press('PageUp')).toBeCloseTo(0.5);
		expect(press('PageDown')).toBeCloseTo(0.3);
		expect(press('Home')).toBe(range[0]);
		expect(press('End')).toBe(range[1]);
		expect(press('ArrowUp')).toBeUndefined();
	});
	it('goes no further than its range', () => {
		expect(seamKeyTarget('PageUp', 0.75, paneRange(1200), false)).toBe(paneRange(1200)[1]);
	});
});
