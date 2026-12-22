import { describe, expect, it } from 'vitest';
import { backdropFit, blurShares, overlayAppearance, scrimShares } from './overlay-maths.ts';

/** How dark the page comes out under all of them. */
const darkness = (fractions: number[], alpha: number) => 1 - scrimShares(fractions, alpha).reduce((light, share) => light * (1 - share * alpha), 1);

describe('scrims over one another', () => {
	it('are never darker together than one', () => {
		expect(darkness([1, 1, 1], 0.5)).toBeCloseTo(0.5);
		expect(darkness([1], 0.5)).toBeCloseTo(0.5);
	});
	it('keep the page as dark as it was while another arrives', () => {
		for (const arriving of [0, 0.2, 0.5, 0.9, 1]) expect(darkness([1, arriving], 0.4)).toBeCloseTo(0.4);
	});
	it('give what is under the top one all of its dimming', () => {
		expect(scrimShares([1, 1], 0.5)).toEqual([0, 1]);
		expect(scrimShares([1, 0], 0.5)).toEqual([1, 0]);
	});
	it('draw nothing in a colour that is nothing', () => expect(scrimShares([1], 0)).toEqual([0]));
});

it('blurs over one another come to the strongest', () => {
	const [under, over] = blurShares([1, 0.6]);
	expect(Math.hypot(under!, over!)).toBeCloseTo(1);
	expect(over).toBeCloseTo(0.6);
});

it('a page recedes by the same amount on every side', () => {
	expect(backdropFit(400, 800, 12)).toEqual({ x: 0.94, y: 0.97 });
	expect(backdropFit(0, 0, 12)).toEqual({ x: 1, y: 1 });
});

it('a panel fades ahead of its size, and only fades where movement is reduced', () => {
	expect(overlayAppearance(0.5, 0.9, false)).toEqual({ scale: 0.95, opacity: 0.5 ** 0.6 });
	expect(overlayAppearance(0, 0.9, true)).toEqual({ scale: 1, opacity: 0 });
});
