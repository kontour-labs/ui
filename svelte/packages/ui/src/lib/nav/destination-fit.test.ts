import { describe, expect, it } from 'vitest';
import { badgeCentreInside, cornerInset } from './destination-fit.ts';

describe('cornerInset', () => {
	it('is nothing past the corner, all of it at the edge, and a circle between', () => {
		expect(cornerInset(24, 24)).toBe(0);
		expect(cornerInset(24, 0)).toBe(24);
		expect(cornerInset(24, 6)).toBeCloseTo(8.13, 1);
	});
});

describe('badgeCentreInside', () => {
	const [marker, badge] = [{ width: 68, height: 48 }, { width: 22, height: 16 }];
	it('leaves a badge with room where it is', () => {
		expect(badgeCentreInside({ x: 40, y: 24 }, badge, marker, 24, 2)).toEqual({ x: 40, y: 24 });
	});
	it('brings one above the top down inside', () => {
		expect(badgeCentreInside({ x: 34, y: 6 }, badge, marker, 0, 2).y).toBe(10);
	});
	it('moves one in a corner out of the curve', () => {
		const placed = badgeCentreInside({ x: 46, y: 6 }, badge, marker, 24, 2);
		const past = Math.hypot(placed.x + badge.width / 2 - (68 - 24), placed.y - badge.height / 2 - 24);
		expect(past).toBeLessThanOrEqual(22.01);
		expect(placed.y).toBeGreaterThanOrEqual(10);
	});
});
