import { expect, it } from 'vitest';
import { widestCandidates } from './stepper.ts';

it('has a number of every length the range has', () => {
	const lengths = new Set(widestCandidates([0, 1500], 1).map((each) => String(each).length));
	expect(lengths).toEqual(new Set([1, 2, 3, 4]));
});

it('has both ends, a minus and all, and nothing outside them', () => {
	const found = widestCandidates([-20, 5], 1);
	expect(found).toEqual(expect.arrayContaining([-20, 5]));
	expect(found.every((each) => each >= -20 && each <= 5)).toBe(true);
	expect(widestCandidates([3, 3], 1)).toEqual([3]);
});
