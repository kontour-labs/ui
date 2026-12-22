import { describe, expect, it } from 'vitest';
import { parallaxOffset } from '../motion/parallax.ts';
import { easedFade } from './bar-fade.ts';
import { collapseProgress } from './top-bar-collapse.svelte.ts';

describe('collapseProgress', () => {
	it('goes from open to collapsed over the distance, and no further either way', () => {
		expect([-20, 0, 14, 28, 56, 900].map((it) => collapseProgress(it, 56))).toEqual([0, 0, 0.25, 0.5, 1, 1]);
	});
	it('is open where there is no distance to go', () => {
		expect(collapseProgress(100, 0)).toBe(0);
	});
	it('takes what a large bar collapses in where it is given none', () => {
		expect(collapseProgress(28)).toBe(0.5);
	});
});

describe('easedFade', () => {
	it('is whole at one end and nothing at the other, either way up', () => {
		const up = easedFade({ to: 'top', solidAt: '50%' });
		expect(up).toMatch(/^linear-gradient\(to top, color-mix\(in srgb, black 100%, transparent\) calc\(50% \+/);
		expect(up).toContain('black 0%, transparent) calc(50% + (100% - 50%) * 1)');
	});
});

describe('parallaxOffset', () => {
	it('goes with the distance near the middle, and never past 16px', () => {
		expect(parallaxOffset(0, 0.05)).toBe(0);
		expect(parallaxOffset(20, 0.05)).toBeCloseTo(1, 1);
		expect(parallaxOffset(-1e5, 0.05)).toBe(-16);
	});
});
