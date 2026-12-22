import { expect, test } from 'vitest';
import { pageForKey, pillEnds } from './page-indicator.ts';

test('at rest the pill is the current dot', () => {
	expect(pillEnds([0, 0, 1, 0], 2)).toEqual({ start: { steps: 2, widths: 0 }, end: { steps: 2, widths: 1 } });
	expect(pillEnds([1, 0, 0, 0], 0)).toEqual({ start: { steps: 0, widths: 0 }, end: { steps: 0, widths: 1 } });
	expect(pillEnds([0, 0, 0, 1], 3)).toEqual({ start: { steps: 3, widths: 0 }, end: { steps: 3, widths: 1 } });
});

test('half way it reaches over both, and its back follows its front', () => {
	const even = [0, 0, 0];
	expect(pillEnds(even, 0.25)).toEqual({ start: { steps: 0, widths: 0 }, end: { steps: 0.5, widths: 0 } });
	expect(pillEnds(even, 0.5)).toEqual({ start: { steps: 0, widths: 0 }, end: { steps: 1, widths: 0 } });
	expect(pillEnds(even, 0.75)).toEqual({ start: { steps: 0.5, widths: 0 }, end: { steps: 1, widths: 0 } });
});

test('it stays in the row', () => {
	expect(pillEnds([0, 0], 9)).toEqual(pillEnds([0, 0], 1));
	expect(pillEnds([0, 0], -9)).toEqual(pillEnds([0, 0], 0));
});

test('an arrow goes along the row, the way it reads', () => {
	expect(pageForKey('ArrowRight', 1, 5, false, false)).toBe(2);
	expect(pageForKey('ArrowRight', 1, 5, false, true)).toBe(0);
	expect(pageForKey('ArrowLeft', 0, 5, false, false)).toBe(0);
	expect(pageForKey('ArrowDown', 1, 5, false, false)).toBeUndefined();
	expect(pageForKey('ArrowDown', 1, 5, true, true)).toBe(2);
	expect(pageForKey('ArrowRight', 1, 5, true, false)).toBeUndefined();
	expect(pageForKey('Home', 3, 5, true, false)).toBe(0);
	expect(pageForKey('End', 3, 5, false, true)).toBe(4);
	expect(pageForKey('a', 3, 5, false, false)).toBeUndefined();
});
