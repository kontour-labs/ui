import { expect, test } from 'vitest';
import { motion } from '../../theme/generated/tokens.ts';
import { fillTime, stepShares, stepsAt } from './progress.ts';

test('steps are even, unless every one of them has a weight that means something', () => {
	const even = [0.25, 0.25, 0.25, 0.25];
	expect(stepShares(4)).toEqual(even);
	expect(stepShares(4, [1, 2, 3, 4])).toEqual([0.1, 0.2, 0.3, 0.4]);
	for (const bad of [[], [1, 2, 3], [1, 2, 3, 0], [1, 2, 3, -1], [1, 2, 3, NaN], [1, 2, 3, Infinity]]) {
		expect(stepShares(4, bad)).toEqual(even);
	}
});

test('a step under way is not yet filled', () => {
	expect(stepsAt(3, 5, false, undefined)).toEqual({ busy: undefined, filled: 3, value: 3 });
	expect(stepsAt(3, 5, true, undefined)).toEqual({ busy: 2, filled: 2, value: 3 });
});

test('a measured step is filled as far as it has got, and is not also said to be under way', () => {
	expect(stepsAt(2, 5, true, 0.4)).toEqual({ busy: undefined, filled: 1.4, value: 1.4 });
	expect(stepsAt(2, 5, false, 7)).toEqual({ busy: undefined, filled: 2, value: 2 });
});

test('a step past either end is that end', () => {
	expect(stepsAt(9, 5, false, undefined)).toMatchObject({ filled: 5, value: 5 });
	expect(stepsAt(-1, 5, false, undefined)).toMatchObject({ filled: 0, value: 0 });
	expect(stepsAt(0, 5, false, 0.5)).toMatchObject({ filled: 0, value: 0 });
	expect(stepsAt(9, 5, false, 0.5)).toMatchObject({ filled: 5, value: 5 });
});

test('no step at all has no value', () => {
	expect(stepsAt(null, 5, true, 0.5)).toEqual({ busy: undefined, filled: 0, value: undefined });
});

test('the bars wait for a fill that has somewhere to go', () => {
	const spring = motion.springDefault;
	expect(fillTime(spring, 0)).toBe(0);
	expect(fillTime(spring, 1)).toBeGreaterThan(100);
	expect(fillTime(spring, 3)).toBeGreaterThan(fillTime(spring, 1));
});
