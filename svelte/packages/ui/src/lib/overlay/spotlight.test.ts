import { describe, expect, test } from 'vitest';
import type { Rect } from './anchoring.ts';
import { comingAlpha, eased, exponentOf, goingAlpha, holePath, scaledBy, tipOf } from './spotlight.ts';

const box: Rect = { left: 100, top: 100, right: 300, bottom: 200 };
const points = (path: string) => path.slice(1, -1).split('L').map((each) => each.split(' ').map(Number) as [number, number]);

describe('holePath', () => {
	test('a square one is its four corners', () => {
		expect(holePath(box, { radii: [0, 0, 0, 0], exponent: 2 })).toBe('M100 100L300 100L300 200L100 200Z');
	});
	test('goes round in one direction, and every point of a circle’s corner is its radius from the middle', () => {
		const path = points(holePath(box, { radii: [20, 20, 20, 20], exponent: 2 }));
		const area = path.reduce((sum, [x, y], at) => sum + x * path[(at + 1) % path.length]![1] - path[(at + 1) % path.length]![0] * y, 0) / 2;
		// A box less what four rounded corners cut off it.
		expect(area).toBeCloseTo(200 * 100 - (4 - Math.PI) * 400, -1);
		for (const [x, y] of path.filter(([x, y]) => x < 120 && y < 120)) expect(Math.hypot(120 - x, 120 - y)).toBeCloseTo(20, 1);
	});
	test('a smoothed corner is fuller than a round one', () => {
		const nearest = (exponent: number) => Math.min(...points(holePath(box, { radii: [20, 20, 20, 20], exponent })).map(([x, y]) => Math.hypot(x - 100, y - 100)));
		expect(nearest(2.5)).toBeLessThan(nearest(2));
	});
	test('corners larger than there is room for meet, and one with no size is nothing', () => {
		expect(points(holePath(box, { radii: [90, 90, 90, 90], exponent: 2 })).some(([x, y]) => x === 100 && y === 150)).toBe(true);
		expect(holePath(scaledBy(box, 0), { radii: [8, 8, 8, 8], exponent: 2 })).toBe('');
	});
});

test('a hole closes on its own middle', () => {
	expect(scaledBy(box, 0.5)).toEqual({ left: 150, top: 125, right: 250, bottom: 175 });
	expect(scaledBy(box, 1.02)).toBe(box);
});

test('the ball is on the side of the bubble nearest the control, clear of its corners', () => {
	expect(tipOf(box, undefined)).toEqual({ x: 200, y: 150 });
	expect(tipOf(box, { left: 210, top: 40, right: 250, bottom: 80 })).toEqual({ x: 230, y: 100 });
	expect(tipOf(box, { left: 0, top: 220, right: 40, bottom: 260 })).toEqual({ x: 150, y: 200 });
});

test('the words are gone before a mark is a ball, and come once it is nearly one again', () => {
	expect([0, 0.15, 0.3, 1].map((out) => goingAlpha(out, true))).toEqual([1, 0.5, 0, 0]);
	expect(goingAlpha(0.3, false)).toBeCloseTo(0.7);
	expect(comingAlpha(1, 0.5, true)).toBe(0);
	expect(comingAlpha(0.85, 1, true)).toBeCloseTo(0.5);
	expect(comingAlpha(0.4, 1, false)).toBeCloseTo(0.4);
});

test('eased is Compose’s FastOutSlowIn', () => {
	expect([-1, 0, 1, 2].map(eased)).toEqual([0, 0, 1, 1]);
	expect(eased(0.5)).toBeCloseTo(0.7756, 3);
	expect(eased(0.25)).toBeCloseTo(0.2369, 2);
});

test('reads a corner’s curve as a browser writes it', () => {
	expect(['round', undefined, 'superellipse(1)', 'squircle'].map(exponentOf)).toEqual([2, 2, 2, 4]);
	expect(exponentOf('superellipse(1.32)')).toBeCloseTo(2.497, 3);
});
