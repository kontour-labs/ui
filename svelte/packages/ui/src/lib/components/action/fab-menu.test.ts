import { describe, expect, it } from 'vitest';
import { motion } from '../../theme/generated/tokens.ts';
import { fabMenuGeometry, landingStrength, landingTime, screenMargin, turnedLabelShift, type FabMenuLayout, type FabMenuRoom } from './fab-menu.ts';

const phone = { width: 390, height: 800 };
const room = (layout: FabMenuLayout, count: number, x: number, y: number, more: Partial<FabMenuRoom> = {}): FabMenuRoom => ({
	layout,
	count,
	centre: { x, y },
	...phone,
	anchorRadius: 28,
	footprint: 40,
	...more,
});
/** From the button to the first item, and from each item to the next. */
const [first, step] = [28 + 12 + 20, 40 + 12];

describe('a FabMenu’s arrangement', () => {
	it('is a column above, nearest first', () => {
		const { points, labelOnLeft } = fabMenuGeometry(room('vertical', 3, 346, 756));
		expect(points).toEqual([0, 1, 2].map((at) => ({ x: 0, y: -(first + at * step) })));
		expect(labelOnLeft).toBe(true);
	});

	it('goes down and to the right from the top left', () => {
		expect(fabMenuGeometry(room('vertical', 3, 44, 44)).points[0]).toEqual({ x: 0, y: first });
		expect(fabMenuGeometry(room('vertical', 3, 44, 44)).labelOnLeft).toBe(false);
		expect(fabMenuGeometry(room('horizontal', 3, 44, 44)).points[1]).toEqual({ x: first + step, y: 0 });
	});

	it('still goes up past the middle of the window, as long as it fits', () => {
		expect(fabMenuGeometry(room('vertical', 3, 346, 300)).points[0]!.y).toBeLessThan(0);
	});

	it('puts the ends of a fan straight up and straight along', () => {
		const { points } = fabMenuGeometry(room('fan', 3, 346, 756));
		expect(points[0]!.x).toBeCloseTo(0);
		expect(points[0]!.y).toBeLessThan(-first + 1);
		expect(points[2]!.y).toBeCloseTo(0);
		expect(points[2]!.x).toBeCloseTo(points[0]!.y);
	});

	it.each(['vertical', 'horizontal', 'fan'] as const)('%s: stays in the window, with no item on another, in every corner', (layout) => {
		for (const x of [44, 195, 346])
			for (const y of [44, 200, 356])
				for (const count of [1, 2, 3, 5]) {
					const { points } = fabMenuGeometry(room(layout, count, x, y, { height: 400 }));
					for (const [index, point] of points.entries()) {
						expect(x + point.x - 20).toBeGreaterThanOrEqual(screenMargin - 0.01);
						expect(x + point.x + 20).toBeLessThanOrEqual(390 - screenMargin + 0.01);
						expect(y + point.y - 20).toBeGreaterThanOrEqual(screenMargin - 0.01);
						expect(y + point.y + 20).toBeLessThanOrEqual(400 - screenMargin + 0.01);
						const next = points[index + 1];
						if (next) expect(Math.hypot(next.x - point.x, next.y - point.y)).toBeGreaterThan(10);
					}
				}
	});

	it('clears a wide button by the half of it that is longer', () => {
		expect(fabMenuGeometry(room('horizontal', 1, 300, 756, { anchorRadius: 60 })).points[0]!.x).toBe(-(60 + 12 + 20));
	});
});

describe('a turned label', () => {
	const label = { width: 100, height: 28 };

	it('stays where it is with room to', () => {
		expect(turnedLabelShift(200, label, 390, false)).toBe(0);
	});

	it('is kept in the window at the end it reaches towards, in either direction', () => {
		const reach = 100 * Math.SQRT1_2;
		expect(turnedLabelShift(370, label, 390, false)).toBeCloseTo(390 - 16 - reach - 370);
		expect(turnedLabelShift(20, label, 390, true)).toBeCloseTo(16 + reach - 20);
	});
});

describe('an item’s landing', () => {
	it('is felt a little before the spring has settled', () => {
		const at = landingTime(motion.springDefault);
		expect(at).toBeGreaterThan(40);
		expect(at).toBeLessThan(169);
	});

	it('comes from the fade where nothing moves', () => {
		expect(landingTime({ duration: 150, easing: [0, 0, 1, 1] })).toBe(128);
	});

	it('is softer than the one before, down to a floor', () => {
		expect([0, 1, 4, 9].map(landingStrength)).toEqual([1, 0.9, 0.6, 0.6]);
	});
});
