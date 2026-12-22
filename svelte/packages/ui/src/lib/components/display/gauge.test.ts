import { expect, test } from 'vitest';
import { checkRange, colourAlong, fractionOf, labelsOf, ticksOf } from './gauge.ts';

test('a range that is the wrong way round is refused, and one of no length reads as its start', () => {
	expect(() => checkRange('Gauge', [1, 0])).toThrow(/inverted/);
	expect(() => checkRange('Gauge', [1, 1])).not.toThrow();
	expect(fractionOf(5, [5, 5])).toBe(0);
	expect(fractionOf(-10, [-20, 20])).toBe(0.25);
});

test('the ticks go from one end to the other, the short ones between the long', () => {
	expect(ticksOf(1, 4)).toEqual([]);
	expect(ticksOf(3, 1)).toEqual([
		{ at: 0, major: true },
		{ at: 0.25, major: false },
		{ at: 0.5, major: true },
		{ at: 0.75, major: false },
		{ at: 1, major: true },
	]);
	expect(labelsOf(3, [0, 200], (it) => `${it}`)).toEqual(['0', '100', '200']);
	expect(labelsOf(3, [0, 200], undefined)).toEqual([]);
});

test('a needle that matches the fill is in the colour the scale has there', () => {
	const bands = [[0, 'red'], [0.5, 'red'], [0.5, 'blue'], [1, 'blue']] as const;
	expect(colourAlong(bands, 0.49)).toBe('red');
	expect(colourAlong(bands, 0.5)).toBe('blue');
	expect(colourAlong(bands, 1)).toBe('blue');
	expect(colourAlong([[0, 'red'], [1, 'blue']], 0.25)).toBe('color-mix(in srgb, blue 25%, red)');
});
