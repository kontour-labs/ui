import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { motion } from './generated/tokens.ts';
import { ease, springFrom } from './motion.ts';
import { SpringValue, SpringValues } from './spring-value.ts';
import { testFrames } from './frames.test.helper.ts';

let frames: ReturnType<typeof testFrames>;
beforeEach(() => void (frames = testFrames()));
afterEach(() => void vi.unstubAllGlobals());

describe('springFrom', () => {
	it('is a solution, whatever the damping', () => {
		for (const dampingRatio of [0.3, 0.85, 1, 1.6]) {
			const spring = { dampingRatio, stiffness: 700 };
			expect(springFrom(spring, 40, -300, 0)).toEqual([expect.closeTo(40, 9), expect.closeTo(-300, 9)]);
			const small = 1e-5;
			for (const at of [0.01, 0.05, 0.2]) {
				const [distance, velocity] = springFrom(spring, 40, -300, at);
				const [later, faster] = springFrom(spring, 40, -300, at + small);
				expect((later - distance) / small).toBeCloseTo(velocity, 0);
				const pull = -spring.stiffness * distance - 2 * dampingRatio * Math.sqrt(spring.stiffness) * velocity;
				expect(Math.abs((faster - velocity) / small - pull)).toBeLessThan(Math.abs(pull) * 0.01 + 10);
			}
		}
	});
});

it('eases as CSS does', () => {
	expect(ease([0, 0, 1, 1], 0.3)).toBeCloseTo(0.3, 5);
	expect(ease([0.25, 0.1, 0.25, 1], 0.5)).toBeCloseTo(0.8024, 3);
	expect(ease(motion.standard, 1)).toBe(1);
});

describe('SpringValue', () => {
	it('arrives exactly, and says so', async () => {
		const value = new SpringValue(0);
		const arrived = value.animateTo(100, motion.springDefault);
		expect(frames.run()).toBe(true);
		expect(await arrived).toBe(true);
		expect(value.value).toBe(100);
		expect(value.velocity).toBe(0);
		expect(value.running).toBe(false);
	});

	it('carries the speed a finger let go at', () => {
		const value = new SpringValue(0);
		void value.animateTo(0, motion.springDefault, { velocity: 2000 });
		let furthest = 0;
		frames.run(2000, () => (furthest = Math.max(furthest, value.value)));
		expect(furthest).toBeGreaterThan(20);
		expect(value.value).toBe(0);
	});

	it('is sent somewhere else on the way with no jolt', async () => {
		const value = new SpringValue(0);
		const first = value.animateTo(100, motion.springDefault);
		frames.run(5);
		const [at, going] = [value.value, value.velocity];
		expect(going).toBeGreaterThan(100);
		void value.animateTo(0, motion.springDefault);
		expect(await first).toBe(false);
		expect(value.velocity).toBe(going);
		frames.run(1);
		// Still going the way it was, for a moment.
		expect(value.value).toBeGreaterThan(at);
		frames.run();
		expect(value.value).toBe(0);
	});

	it('is not there yet while it is only passing', () => {
		const value = new SpringValue(0);
		void value.animateTo(100, motion.springBouncy);
		let past = 0;
		frames.run(2000, () => (past = Math.max(past, value.value)));
		expect(past).toBeGreaterThan(110);
	});

	it('takes a tween for reduced motion, and no longer than it says', () => {
		const value = new SpringValue(0);
		void value.animateTo(10, { duration: 80, easing: motion.standard });
		expect(frames.run(10)).toBe(true);
		expect(value.value).toBe(10);
	});

	it('may be sent on from the frame it arrived in', async () => {
		const seen: number[] = [];
		const value: SpringValue = new SpringValue(0, {
			onframe: () => {
				seen.push(value.value);
				if (value.value === 1) void value.animateTo(0, motion.springSnappy);
			},
		});
		const arrived = value.animateTo(1, motion.springSnappy);
		expect(frames.run()).toBe(true);
		expect(await arrived).toBe(true);
		expect(value.value).toBe(0);
	});
});

it('moves several together, and stops when the last has', () => {
	const values = new SpringValues([0, 0]);
	void values.animateTo([1, 100], motion.springDefault);
	frames.run();
	expect(values.values).toEqual([1, 100]);
});

it('gives a new list each frame, which is how Svelte sees that something has moved', () => {
	const lists: (readonly number[])[] = [];
	const values = new SpringValues([0], { onframe: () => lists.push(values.values) });
	void values.animateTo([1], motion.springSnappy);
	frames.run();
	expect(lists.length).toBeGreaterThan(5);
	expect(new Set(lists).size).toBe(lists.length);
	expect(lists[1]![0]).toBeLessThan(lists[2]![0]!);
});
