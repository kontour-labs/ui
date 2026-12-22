import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { motion } from '../theme/generated/tokens.ts';
import { testFrames } from '../theme/frames.test.helper.ts';
import { banded, carryBandOn, followBand, RubberBand } from './rubber-band.svelte.ts';

let frames: ReturnType<typeof testFrames>;
beforeEach(() => void (frames = testFrames()));
afterEach(() => void vi.unstubAllGlobals());

const critical = { dampingRatio: 1, stiffness: 1400 };

it('gives the same however the pull was chopped up', () => {
	const [whole, pieces] = [new RubberBand(), new RubberBand()];
	whole.pull(90, 48);
	for (let i = 0; i < 90; i++) pieces.pull(1, 48);
	expect(pieces.offset).toBeCloseTo(whole.offset, 9);
	expect(whole.offset).toBeLessThan(48);
	// A pull of one limit is 63% of the way there.
	const one = new RubberBand();
	expect(one.pull(48, 48)).toBeCloseTo(48 * 0.632, 1);
});

it('closes what is open before anything else moves', () => {
	const band = new RubberBand();
	expect(band.payBack(-10)).toBe(0);
	band.pull(20, 48);
	const open = band.offset;
	expect(band.payBack(5)).toBe(0);
	expect(band.payBack(-5)).toBe(-5);
	expect(band.offset).toBeCloseTo(open - 5, 9);
	expect(band.payBack(-100)).toBeCloseTo(-(open - 5), 9);
	expect(band.stretched).toBe(false);
});

it('follows a finger that is measured whole', () => {
	const band = new RubberBand();
	followBand(band, 0, 200, 48);
	const far = band.offset;
	followBand(band, 200, 100, 48);
	expect(band.offset).toBeLessThan(far);
	expect(band.offset).toBeCloseTo(48 * (1 - Math.exp(-100 / 48)), 9);
	followBand(band, 100, 0, 48);
	expect(band.offset).toBe(0);
});

it('lets go without ever going past home', async () => {
	for (const pull of [40, -40]) {
		const band = new RubberBand();
		band.pull(pull, 48);
		const home = band.release(motion.springBouncy);
		frames.run(2000, () => expect(band.offset * pull).toBeGreaterThanOrEqual(0));
		await home;
		expect(band.offset).toBeCloseTo(0, 9);
	}
});

it('a finger takes over from a release', async () => {
	const band = new RubberBand();
	band.pull(40, 48);
	const home = band.release(motion.springSnappy);
	frames.run(3);
	band.pull(10, 48);
	const held = band.offset;
	await home;
	expect(frames.run()).toBe(true);
	expect(band.offset).toBe(held);
});

it('an end met exactly still gives', async () => {
	const band = new RubberBand();
	const seen: number[] = [];
	const home = band.bounce(2000, 180, critical);
	frames.run(2000, () => seen.push(band.offset));
	await home;
	expect(Math.max(...seen)).toBeGreaterThan(10);
	expect(band.offset).toBe(0);
});

it('an end already passed carries on from where it is, out once and home once', async () => {
	const band = new RubberBand();
	const seen: number[] = [];
	const home = carryBandOn(band, { past: 12, velocity: 2000, limit: 180, spec: critical, since: 0, back: { duration: 200, easing: motion.standard } });
	for (let tick = 0; tick < 400; tick++) {
		frames.run(1, () => seen.push(band.offset));
		await Promise.resolve();
	}
	await home;
	expect(seen[0]).toBeGreaterThan(12 * 0.9);
	const peak = seen.indexOf(Math.max(...seen));
	seen.slice(1, peak + 1).forEach((value, index) => expect(value).toBeGreaterThanOrEqual(seen[index]!));
	seen.slice(peak + 1).forEach((value, index) => expect(value).toBeLessThanOrEqual(seen[peak + index]!));
	expect(Math.min(...seen)).toBeGreaterThanOrEqual(0);
	expect(band.offset).toBe(0);
});

it('a pull known whole gives half its limit at one limit', () => {
	expect(banded(50, 50)).toBe(25);
	expect(banded(-5, 50)).toBe(0);
	expect(banded(1e9, 50)).toBeLessThan(50.001);
});
