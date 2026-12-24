import { describe, expect, it } from 'vitest';
import { endStopTravel, sideOf, thumbAt } from './switch-thumb.ts';

describe('thumbAt', () => {
	it('rests a gap in from either end', () => {
		expect(thumbAt(0)).toEqual({ left: 2, width: 24, wall: 0 });
		expect(thumbAt(1)).toEqual({ left: 22, width: 24, wall: 0 });
	});

	it('keeps the gap when a press widens it', () => {
		expect(thumbAt(0, { press: 1.25 })).toMatchObject({ left: 2, width: 30 });
		expect(thumbAt(1, { press: 1.25 })).toMatchObject({ left: 16, width: 30 });
	});

	it('is widest at speed, and no wider for going faster', () => {
		expect(thumbAt(0.5, { speed: -2.5 }).width).toBe(27);
		expect(thumbAt(0.5, { speed: 5 }).width).toBe(30);
		expect(thumbAt(0.5, { speed: 50 }).width).toBe(30);
	});

	it('is squashed against the end it is pushed into, which it does not leave', () => {
		const end = thumbAt(1, { press: 1.25, band: endStopTravel });
		expect(end.width).toBeCloseTo(19.2);
		expect(end.left + end.width).toBeCloseTo(46);
		expect(end.wall).toBe(1);
		// Barely pushed it is still wider than it is tall, and a pill.
		expect(thumbAt(1, { press: 1.25, band: 2 }).wall).toBe(0);
		const start = thumbAt(0, { band: -endStopTravel });
		expect(start.left).toBe(2);
		expect(start.width).toBeCloseTo(19.2);
	});
});

describe('sideOf', () => {
	it('has to be well past the middle to change', () => {
		expect(sideOf(0.55, false)).toBe(false);
		expect(sideOf(0.6, false)).toBe(true);
		expect(sideOf(0.45, true)).toBe(true);
		expect(sideOf(0.39, true)).toBe(false);
	});
});
