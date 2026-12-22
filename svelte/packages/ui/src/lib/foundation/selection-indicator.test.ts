import { describe, expect, it } from 'vitest';
import { leanOf, leant, resolveIndicatorBounds, type IndicatorSizing, type Rect } from './selection-indicator.ts';

const item: Rect = { left: 100, top: 200, width: 80, height: 64 };
const resolve = (sizing: IndicatorSizing, at = item, rtl = false) => resolveIndicatorBounds(sizing, at, rtl);
const centre = ({ left, top, width, height }: Rect) => [left + width / 2, top + height / 2];

describe('resolveIndicatorBounds', () => {
	it('fills the item', () => expect(resolve('fill')).toEqual(item));

	it('centres a set size, and one larger than its item', () => {
		expect(centre(resolve({ width: 56, height: 32 }))).toEqual(centre(item));
		const wide = resolve({ width: 200, height: 8 });
		expect(centre(wide)).toEqual(centre(item));
		expect(wide.left).toBeLessThan(item.left);
	});

	it('puts a set size where its bias says', () => {
		expect(resolve({ width: 56, height: 32, verticalBias: 0 }).top).toBe(200);
		expect(resolve({ width: 56, height: 32, verticalBias: 1 }).top).toBe(232);
	});

	it('pins a bar to its edge, drawn in along its length only', () => {
		expect(resolve({ edge: 'bottom', thickness: 3 })).toEqual({ left: 100, top: 261, width: 80, height: 3 });
		expect(resolve({ edge: 'top', thickness: 3 })).toEqual({ left: 100, top: 200, width: 80, height: 3 });
		expect(resolve({ edge: 'bottom', thickness: 3, inset: 8 })).toEqual({ left: 108, top: 261, width: 64, height: 3 });
	});

	it('mirrors start and end, and nothing else', () => {
		expect(resolve({ edge: 'start', thickness: 3 }).left).toBe(100);
		expect(resolve({ edge: 'start', thickness: 3 }, item, true).left).toBe(177);
		expect(resolve({ edge: 'end', thickness: 3 }).left).toBe(177);
		expect(resolve({ edge: 'end', thickness: 3 }, item, true).left).toBe(100);
		expect(resolve({ edge: 'bottom', thickness: 3 }, item, true)).toEqual(resolve({ edge: 'bottom', thickness: 3 }));
	});

	it('insets evenly, and never inside out', () => {
		expect(resolve({ inset: 4 })).toEqual({ left: 104, top: 204, width: 72, height: 56 });
		expect(resolve({ inset: { horizontal: 4, vertical: 0 } })).toEqual({ left: 104, top: 200, width: 72, height: 64 });
		const tiny = { left: 0, top: 0, width: 10, height: 6 };
		expect(resolve({ inset: 8 }, tiny)).toEqual({ left: 5, top: 3, width: 0, height: 0 });
	});
});

describe('leanOf', () => {
	const marker: Rect = { left: 0, top: 0, width: 100, height: 40 };

	it('a press leans as far for the next as for the last', () => {
		const press = (x: number) => leanOf(marker, 400, 40, { x, y: 20, pull: 0.12, withinSpan: true }, 1);
		expect(press(150)).toEqual({ across: true, by: 12, stretch: 1.12 });
		expect(press(350)).toEqual(press(150));
	});

	it('stays inside its group, and stretches only so far', () => {
		expect(leanOf(marker, 400, 40, { x: -500, y: 20, pull: 1 }, 1)?.by).toBe(-0);
		expect(leanOf(marker, 400, 40, { x: 5000, pull: 1 }, 1)).toEqual({ across: true, by: 300, stretch: 1.2 });
	});

	it('stretches from the edge it is leaving', () => {
		expect(leant({ ...marker, left: 100 }, { across: true, by: 10, stretch: 1.1 })).toMatchObject({ left: 110 });
		const back = leant({ ...marker, left: 100 }, { across: true, by: -10, stretch: 1.1 });
		expect(back.left).toBeCloseTo(80, 9);
		expect(back.left + back.width).toBeCloseTo(190, 9);
	});
});
