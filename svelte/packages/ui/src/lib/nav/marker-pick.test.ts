import { describe, expect, it } from 'vitest';
import { pickTarget } from './marker-pick.ts';

describe('pickTarget', () => {
	const middles = [50, 150, 250];
	it('is the nearest', () => {
		expect([0, 99, 101, 400].map((at) => pickTarget(middles, at, -1, 8))).toEqual([0, 0, 1, 2]);
	});
	it('keeps the one it is over a little past halfway, either way', () => {
		expect(pickTarget(middles, 103, 0, 8)).toBe(0);
		expect(pickTarget(middles, 105, 0, 8)).toBe(1);
		expect(pickTarget(middles, 97, 1, 8)).toBe(1);
		expect(pickTarget(middles, 95, 1, 8)).toBe(0);
	});
	it('is none of none', () => {
		expect(pickTarget([], 10, -1, 8)).toBe(-1);
	});
});
