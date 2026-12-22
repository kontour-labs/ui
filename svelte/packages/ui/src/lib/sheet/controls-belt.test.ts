import { describe, expect, it } from 'vitest';
import { alongTheBelt, planBelt } from './controls-belt.ts';

const around = { safe: 0, rowLeft: 100, sheetLeft: 84, sheetRight: 564, toRight: true };
const three = [0, 48, 96].map((x) => ({ x: 300 + x, y: 0, width: 40, height: 40 }));

describe('the belt beside a sheet', () => {
	it('goes across, then down', () => {
		expect(alongTheBelt(100, 100, 1, 0)).toEqual([0, 0]);
		expect(alongTheBelt(100, 100, 1, 1)).toEqual([100, 100]);
		expect(alongTheBelt(100, 100, 1, 0.2)[1]).toBe(0);
		expect(alongTheBelt(100, 100, 1, 0.8)[0]).toBe(100);
	});
	it('puts the nearest the side at the foot, and the furthest at the top', () => {
		const [far, middle, near] = planBelt(three, around);
		expect([far!.y, middle!.y, near!.y]).toEqual([16, 64, 112]);
		expect(near!.x).toBe(580);
		expect(near!.end).toBeLessThanOrEqual(middle!.end);
		expect(far!.end).toBe(1);
	});
	it('goes to the left where there is more room there', () => {
		const [near, , far] = planBelt(three, { ...around, toRight: false });
		expect(near!.x).toBe(28);
		expect(near!.y).toBeGreaterThan(far!.y);
	});
	it('never takes one over another', () => {
		const plans = planBelt(three, around);
		for (let frame = 0; frame <= 64; frame++) {
			const at = three.map((control, i) => {
				const from = [100 + control.x, 4] as const;
				const [dx, dy] = alongTheBelt(plans[i]!.x - from[0], plans[i]!.y - from[1], plans[i]!.end, frame / 64);
				return [from[0] + dx, from[1] + dy] as const;
			});
			for (const [i, a] of at.entries()) for (const b of at.slice(i + 1)) expect(Math.abs(a[0] - b[0]) >= 39 || Math.abs(a[1] - b[1]) >= 39).toBe(true);
		}
	});
});
