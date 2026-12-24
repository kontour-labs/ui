import { expect, it } from 'vitest';
import { checkRange, fractionOf, rangeGap, sliderKeyTarget, sliderTicks, snapFraction, snapValue, thumbBox, thumbRadius, valueAt } from './slider.ts';

it('gives both ends back exactly', () => {
	// `start + span * fraction` misses this one: 0.1 + 0.6 is not 0.7.
	expect(valueAt([0.1, 0.7], 1)).toBe(0.7);
	expect(valueAt([0.1, 0.7], 0)).toBe(0.1);
	expect(valueAt([-20, 5], 1)).toBe(5);
});

it('makes nothing of a range with no length', () => {
	expect(fractionOf(3, [3, 3])).toBe(0);
	expect(valueAt([3, 3], 0.7)).toBe(3);
	expect(snapValue([3, 3], 4, 9)).toBe(3);
	expect(() => checkRange('Slider', [3, 3])).not.toThrow();
	expect(() => checkRange('Slider', [4, 3])).toThrow(/runs backwards/);
});

it('stops only at its steps', () => {
	expect(snapFraction([0, 10], 9, 0.34)).toBeCloseTo(3);
	expect(snapFraction([0, 10], 0, 0.34)).toBeCloseTo(3.4);
	expect(snapValue([1, 5], 3, 2.6)).toBe(3);
	expect(snapValue([1, 5], 3, 90)).toBe(5);
});

it('goes the way an arrow points, a hundredth or a step, and a tenth for a page', () => {
	const key = (name: string, steps = 0, rtl = false) => sliderKeyTarget(name, 50, [0, 100], [0, 100], steps, rtl);
	expect(key('ArrowRight')).toBe(51);
	expect(key('ArrowRight', 0, true)).toBe(49);
	expect(key('ArrowLeft', 0, true)).toBe(51);
	expect(key('ArrowUp', 0, true)).toBe(51);
	expect(key('ArrowDown')).toBe(49);
	expect(key('PageUp')).toBe(60);
	expect(key('ArrowRight', 4)).toBe(70);
	expect(key('PageDown', 4)).toBe(30);
	expect(key('Home')).toBe(0);
	expect(key('End')).toBe(100);
	expect(key('Enter')).toBeUndefined();
	expect(key('toString')).toBeUndefined();
	expect(sliderKeyTarget('End', 20, [0, 100], [0, 40], 0, false)).toBe(40);
});

it('marks the ends, the steps, and what is between them', () => {
	expect(sliderTicks(0, 3)).toEqual([]);
	expect(sliderTicks(1, 0).map((it) => it.at)).toEqual([0, 0.5, 1]);
	const both = sliderTicks(4, 1);
	expect(both).toHaveLength(11);
	expect(both.filter((it) => it.major)).toHaveLength(6);
});

it('stretches the thumb towards the finger, and only so far', () => {
	expect(thumbBox({ scale: 1, aspect: 1 })).toEqual({ start: -12, width: 24, height: 24 });
	const ahead = thumbBox({ scale: 1, aspect: 1, reach: 4 });
	expect([ahead.start, ahead.width]).toEqual([-12, 28]);
	const behind = thumbBox({ scale: 1, aspect: 1, reach: -4 });
	expect([behind.start, behind.width]).toEqual([-16, 28]);
	expect(thumbBox({ scale: 1, aspect: 1, reach: 500 }).width).toBeCloseTo(24 + thumbRadius * 0.6);
});

it('flattens the thumb against the end it is pushed into, whose edge doesn’t move', () => {
	const rest = thumbBox({ scale: 1.25, aspect: 1.5 });
	const end = thumbBox({ scale: 1.25, aspect: 1.5, squash: 26 });
	expect(end.width).toBeCloseTo(rest.width * 0.8);
	expect(end.start + end.width).toBeCloseTo(rest.start + rest.width);
	const start = thumbBox({ scale: 1.25, aspect: 1.5, squash: -26 });
	expect(start.start).toBeCloseTo(rest.start);
	// Narrower than tall is an egg, with its blunt end on the wall.
	expect(end.egg).toBeUndefined();
	expect(thumbBox({ scale: 1, aspect: 1, squash: 26 }).egg).toMatch(/^min\(var\(--k-shape-pill\), (6\.4|7\.)\d*px\) min\(var\(--k-shape-pill\), 12(\.\d*)?px\)/);
});

it('keeps a least distance that its steps can keep', () => {
	expect(rangeGap(5, [0, 100], 0)).toBe(5);
	expect(rangeGap(500, [0, 100], 0)).toBe(100);
	expect(rangeGap(-5, [0, 100], 0)).toBe(0);
	// Three and a bit of ten is four, and three is three however it was written.
	expect(rangeGap(35, [0, 100], 9)).toBeCloseTo(40);
	expect(rangeGap(0.1 + 0.2, [0, 1], 9)).toBeCloseTo(0.3);
});
