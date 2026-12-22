import { expect, it } from 'vitest';
import { HapticPattern } from './pattern.ts';

it('is in the order its steps start', () => {
	const pattern = new HapticPattern([{ at: 40, kind: 'click' }, { at: 0, kind: 'tick' }]);
	expect(pattern.events).toEqual([{ at: 0, kind: 'tick' }, { at: 40, kind: 'click' }]);
});

it('measures `after` from the end of the step before', () => {
	const pattern = new HapticPattern([{ after: 5, kind: 'tick' }, { after: 60, kind: 'click', strength: 0.9 }]);
	// A tick lasts 10ms and a click 15.
	expect(pattern.events).toEqual([{ at: 5, kind: 'tick' }, { at: 75, kind: 'click', strength: 0.9 }]);
	expect(pattern.duration).toBe(90);
	expect(new HapticPattern([]).duration).toBe(0);
});

it('refuses what no platform could play', () => {
	expect(() => new HapticPattern([{ at: -1, kind: 'tick' }])).toThrow(RangeError);
	expect(() => new HapticPattern([{ after: -1, kind: 'tick' }])).toThrow(RangeError);
	expect(() => new HapticPattern([{ at: NaN, kind: 'tick' }])).toThrow(RangeError);
	expect(() => new HapticPattern([{ at: 6000, kind: 'tick' }])).toThrow(RangeError);
	const steps = Array.from({ length: HapticPattern.maxEvents + 1 }, (_, at) => ({ at, kind: 'tick' as const }));
	expect(() => new HapticPattern(steps)).toThrow(RangeError);
	expect(new HapticPattern(steps.slice(1)).events).toHaveLength(HapticPattern.maxEvents);
});
