import { describe, expect, it } from 'vitest';
import { layoutWheelPanel } from './wheel-panel.ts';

const field = (centre: number) => ({ top: centre - 26, bottom: centre + 26 });
const open = { room: { top: 8, bottom: 792 }, row: 40, padding: 4, reach: 2, progress: 1 };
/** Where the middle of the wheel is in the window. */
const middle = ({ top, wheel }: { top: number; wheel: number }) => top + wheel + (40 * 9 + 8) / 2;

describe('where a wheel opens from its field', () => {
	it('about it, where there is room both ways', () => {
		const at = layoutWheelPanel({ ...open, field: field(400) });
		expect(at).toMatchObject({ opening: 'about', top: 296, height: 208 });
		expect(middle(at)).toBe(400);
	});
	it('below it near the top, with half a row above, and its value still on the field', () => {
		const at = layoutWheelPanel({ ...open, field: field(60) });
		expect(at).toMatchObject({ opening: 'below', top: 20, height: 40 + 20 + 164 });
		expect(middle(at)).toBe(60);
	});
	it('above it near the foot', () => {
		const at = layoutWheelPanel({ ...open, field: field(740) });
		expect(at).toMatchObject({ opening: 'above', top: 740 - 20 - 164 });
		expect(middle(at)).toBe(740);
	});
	it('off it to fit, where neither side has the room', () => {
		const at = layoutWheelPanel({ ...open, room: { top: 8, bottom: 240 }, field: field(124) });
		expect(at.top).toBeGreaterThanOrEqual(8);
		expect(at.top + at.height).toBeLessThanOrEqual(240);
	});
	it('the way it opened, for as long as it is', () => {
		expect(layoutWheelPanel({ ...open, field: field(400), opening: 'below' }).opening).toBe('below');
	});
	it('out of the field, whose value stays where it is', () => {
		const start = layoutWheelPanel({ ...open, field: field(400), progress: 0 });
		expect(start).toMatchObject({ top: 374, height: 52 });
		for (const progress of [0, 0.3, 0.7]) expect(middle(layoutWheelPanel({ ...open, field: field(60), progress }))).toBeCloseTo(60, 0);
	});
});
