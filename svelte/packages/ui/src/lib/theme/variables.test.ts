import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { springAt, springTransition } from './motion.ts';
import { componentDefaults, elevation, motion, shapes, sizing, spacing, typography, lightColours } from './generated/tokens.ts';
import { tokenVariables } from './variables.ts';

const standard = { highContrast: false, reduceMotion: false };
const css = readFileSync(new URL('./generated/tokens.css', import.meta.url), 'utf8');

const parse = (style: string | undefined) =>
	new Map((style ?? '').split(';').filter(Boolean).map((it) => [it.slice(0, it.indexOf(':')), it.slice(it.indexOf(':') + 1)] as const));

describe('tokenVariables', () => {
	it('writes nothing when nothing is changed', () => {
		expect(tokenVariables({}, standard)).toBeUndefined();
	});

	it('names only variables that the stylesheet has', () => {
		const all = parse(
			tokenVariables({ colours: lightColours, typography, shapes, spacing, sizing, elevation, motion, componentDefaults }, standard),
		);
		expect(all.size).toBeGreaterThan(200);
		const missing = [...all.keys()].filter((name) => !css.includes(`\t${name}:`));
		expect(missing).toEqual([]);
	});

	it('says what the stylesheet says, for the theme’s own values', () => {
		const same = parse(tokenVariables({ spacing, shapes, componentDefaults, typography }, standard));
		for (const name of ['--k-spacing-md', '--k-shape-medium', '--k-shape-sheet', '--k-button-padding-medium', '--k-press-scale-small', '--k-type-body-medium-size']) {
			const declared = new RegExp(`\\t${name}: ([^;]+);`).exec(css)?.[1];
			// The sheet follows another shape in the stylesheet, and is written out here.
			if (declared?.startsWith('var(')) continue;
			expect(same.get(name), name).toBe(declared);
		}
	});

	it('gives light and dark a colour each', () => {
		const out = parse(tokenVariables({ colours: { light: { primary: '#111111' }, dark: { primary: '#eeeeee' } } }, standard));
		expect(out.get('--k-colour-primary')).toBe('light-dark(#111111, #eeeeee)');
	});

	it('takes along the tokens that follow the one changed, unless they were given too', () => {
		const high = { ...standard, highContrast: true };
		expect(parse(tokenVariables({ colours: { accent: { solid: 'red' } } }, high)).get('--k-colour-focus-ring')).toBe('var(--k-colour-accent-solid)');
		expect(parse(tokenVariables({ colours: { accent: { solid: 'red' }, focusRing: 'blue' } }, high)).get('--k-colour-focus-ring')).toBe('blue');
		expect(parse(tokenVariables({ shapes: { capsule: 4 } }, standard)).get('--k-shape-control')).toBe('var(--k-shape-capsule)');
	});

	it('keeps springs out of the way of reduced motion', () => {
		const out = parse(tokenVariables({ motion: { fast: 90, springBouncy: { dampingRatio: 0.5, stiffness: 500 } } }, { ...standard, reduceMotion: true }));
		expect(out.has('--k-motion-spring-bouncy')).toBe(false);
		expect(out.get('--k-motion-tween-slow')).toContain('duration-fast');
	});
});

describe('springs', () => {
	it.each([0.45, 1, 1.4])('damped at %s, starts at rest and arrives', (dampingRatio) => {
		const spring = { dampingRatio, stiffness: 900 };
		expect(springAt(spring, 0)).toBeCloseTo(0);
		expect(springAt(spring, 2)).toBeCloseTo(1, 3);
	});

	it('takes as long as the stylesheet’s own', () => {
		for (const [name, spring] of [['snappy', motion.springSnappy], ['bouncy', motion.springBouncy], ['gentle', motion.springGentle]] as const) {
			const declared = Number(new RegExp(`--k-motion-spring-${name}: (\\d+)ms`).exec(css)?.[1]);
			expect(Math.abs(parseInt(springTransition(spring)) - declared), name).toBeLessThanOrEqual(40);
		}
	});
});
