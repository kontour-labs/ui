import { expect, test } from 'vitest';
import { nudged } from './range-input.ts';

test("a nudge of Chrome's on Android is a twentieth of the range", () => {
	expect(nudged(0.35, 1, 0, 1)).toBeCloseTo(0.4);
	expect(nudged(0.35, 0, 0, 1)).toBeCloseTo(0.3);
	expect(nudged(0.98, 1, 0, 1)).toBe(1);
	expect(nudged(40, 41, 0, 100)).toBe(45);
	expect(nudged(40, 39, 0, 100)).toBe(35);
});

test('a place it was asked for by name is where it goes', () => {
	expect(nudged(0.35, 0.8, 0, 1)).toBe(0.8);
	expect(nudged(40, 72, 0, 100)).toBe(72);
	expect(nudged(40, 40, 0, 100)).toBe(40);
});
