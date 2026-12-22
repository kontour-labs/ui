import { expect, it } from 'vitest';
import type { HapticEffect } from './effect.ts';
import { HapticPattern } from './pattern.ts';
import { effectVibration, mostEntries, patternVibration, rumbleVibration, shortest, warningGap } from './vibration.ts';

const everyEffect = (strength: number): HapticEffect[] => [
	...(['tick', 'lowTick', 'click', 'thud', 'spin', 'quickRise', 'slowRise', 'quickFall', 'longPress', 'keyPress'] as const).map((kind) => ({ kind, strength })),
	...[true, false].flatMap((it): HapticEffect[] => [
		{ kind: 'selection', fine: it, strength },
		{ kind: 'toggle', on: it, strength },
		{ kind: 'threshold', activate: it, strength },
	]),
	...(['light', 'medium', 'heavy', 'soft', 'rigid'] as const).map((style): HapticEffect => ({ kind: 'impact', style, strength })),
	...(['success', 'warning', 'error'] as const).map((type): HapticEffect => ({ kind: 'notification', type, strength })),
];
const sum = (entries: number[]) => entries.reduce((a, b) => a + b, 0);

it('makes every vibration one a hand can feel, in an array a browser takes', () => {
	for (const strength of [0.1, 0.3, 0.5, 0.7, 1, 5]) {
		for (const effect of everyEffect(strength)) {
			const entries = effectVibration(effect);
			expect(entries.length, JSON.stringify(effect)).toBeGreaterThan(0);
			expect(entries.length).toBeLessThanOrEqual(mostEntries);
			entries.forEach((ms, i) => i % 2 === 0 && expect(ms, JSON.stringify(effect)).toBeGreaterThanOrEqual(shortest));
		}
	}
});

it('makes a stronger effect no shorter', () => {
	const weak = everyEffect(0.2);
	everyEffect(1).forEach((strong, i) => expect(sum(effectVibration(strong))).toBeGreaterThanOrEqual(sum(effectVibration(weak[i]!))));
});

it('plays an impact of no named style as a medium one', () => {
	expect(effectVibration({ kind: 'impact' })).toEqual(effectVibration({ kind: 'impact', style: 'medium' }));
});

it('makes a warning two knocks, well apart and both felt', () => {
	const [first = 0, rest = 0, second = 0, ...more] = effectVibration({ kind: 'notification', type: 'warning' });
	expect(first + rest).toBe(warningGap);
	expect(second).toBeGreaterThanOrEqual(20);
	expect(more).toEqual([]);
});

it('has a pattern wait for its first step, and cuts one short at the next', () => {
	expect(patternVibration(new HapticPattern([{ at: 30, kind: 'thud' }, { at: 40, kind: 'tick' }]))).toEqual([0, 30, 10, 0, 20]);
});

it('leaves a silent step out of a pattern, and the end off one too long for a browser', () => {
	expect(patternVibration(new HapticPattern([{ at: 0, kind: 'tick', strength: 0 }]))).toEqual([]);
	const long = new HapticPattern(Array.from({ length: 64 }, (_, i) => ({ at: i * 50, kind: 'tick' as const })));
	expect(patternVibration(long)).toHaveLength(mostEntries - 1);
});

it('makes a rumble a faint duty cycle, longer the stronger it is', () => {
	for (const intensity of [0, 0.5, 1]) {
		const entries = rumbleVibration(intensity, 3000);
		expect(entries.length % 2).toBe(0);
		expect(entries.length).toBeLessThanOrEqual(mostEntries);
		expect(entries[0]).toBeGreaterThanOrEqual(shortest);
		expect(entries[0]! + entries[1]!).toBe(70);
	}
	expect(rumbleVibration(1, 3000)[0]).toBeGreaterThan(rumbleVibration(0, 3000)[0]!);
	expect(rumbleVibration(1, 60_000)).toHaveLength(mostEntries);
});
