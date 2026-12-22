import { describe, expect, it } from 'vitest';
import { ratingAt, ratingKeyTarget } from './rating.ts';

const whole = { count: 5, allowHalf: false, allowZero: true };
const halves = { count: 5, allowHalf: true, allowZero: false };
const marks = [0, 30, 60, 90, 120].map((left) => ({ left, width: 24 }));

describe('ratingKeyTarget', () => {
	it('goes along by a step, and no further than either end', () => {
		expect(ratingKeyTarget('ArrowRight', 3, whole, false)).toBe(4);
		expect(ratingKeyTarget('ArrowDown', 3, halves, false)).toBe(2.5);
		expect(ratingKeyTarget('ArrowUp', 5, whole, false)).toBe(5);
		expect(ratingKeyTarget('Home', 3, whole, false)).toBe(0);
		expect(ratingKeyTarget('Home', 3, halves, false)).toBe(0.5);
		expect(ratingKeyTarget('End', 3, whole, false)).toBe(5);
	});

	it('mirrors across, and not up', () => {
		expect(ratingKeyTarget('ArrowRight', 3, whole, true)).toBe(2);
		expect(ratingKeyTarget('ArrowUp', 3, whole, true)).toBe(4);
	});

	it('goes from an average to the next one along', () => {
		expect(ratingKeyTarget('ArrowUp', 4.3, whole, false)).toBe(5);
		expect(ratingKeyTarget('ArrowDown', 4.3, whole, false)).toBe(4);
	});

	it('leaves every other key alone', () => {
		expect(ratingKeyTarget('Tab', 3, whole, false)).toBeUndefined();
	});
});

describe('ratingAt', () => {
	it('is the nearest mark, and nothing off the start', () => {
		expect(ratingAt(70, marks, whole, false)).toBe(3);
		expect(ratingAt(500, marks, whole, false)).toBe(5);
		expect(ratingAt(-5, marks, whole, false)).toBe(0);
		expect(ratingAt(-5, marks, { ...whole, allowZero: false }, false)).toBe(1);
	});

	it('halves by which side of the mark it is on', () => {
		expect(ratingAt(33, marks, halves, false)).toBe(1.5);
		expect(ratingAt(50, marks, halves, false)).toBe(2);
	});

	it('mirrors', () => {
		const mirrored = [...marks].reverse();
		expect(ratingAt(150, mirrored, whole, true)).toBe(0);
		expect(ratingAt(140, mirrored, halves, true)).toBe(0.5);
	});

	it('has no answer before there is anything to measure', () => {
		expect(ratingAt(10, [], whole, false)).toBeUndefined();
		expect(ratingAt(10, [{ left: 0, width: 0 }], whole, false)).toBeUndefined();
	});
});
