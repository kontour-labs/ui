import { describe, expect, test } from 'vitest';
import fixture from '../../../../../../design/fixtures/colour-spaces.json' with { type: 'json' };
import { colourFromHex, hslToColour, hsvToColour, toHex, toHsl, toHsv } from './colour-spaces.ts';

describe('colour spaces', () => {
	test.each(fixture.colours)('$hex: $why', ({ hex, hsv, hsl }) => {
		const { hue, saturation, value } = toHsv(hex);
		[hue, saturation, value].forEach((it, at) => expect(it).toBeCloseTo(hsv[at]!, 3));
		const other = toHsl(hex);
		[other.hue, other.saturation, other.lightness].forEach((it, at) => expect(it).toBeCloseTo(hsl[at]!, 3));
		expect(hsvToColour(toHsv(hex))).toBe(hex);
		expect(hslToColour(toHsl(hex))).toBe(hex);
	});

	test('every colour comes back from both', () => {
		for (let red = 0; red < 256; red += 17)
			for (let green = 0; green < 256; green += 17)
				for (let blue = 0; blue < 256; blue += 17) {
					const hex = toHex(`rgb(${red} ${green} ${blue})`);
					expect(hsvToColour(toHsv(hex))).toBe(hex);
					expect(hslToColour(toHsl(hex))).toBe(hex);
				}
	});

	test('a hue goes round, and the rest stop at their ends', () => {
		expect(hsvToColour({ hue: 360, saturation: 1, value: 1 })).toBe('#FF0000');
		expect(hsvToColour({ hue: -120, saturation: 2, value: 9 })).toBe('#0000FF');
		expect(hslToColour({ hue: 480, saturation: 1, lightness: 0.5 }, 0.5)).toBe('#00FF0080');
	});

	test.each(fixture.reads)('"$text" is $hex', ({ text, hex }) => expect(colourFromHex(text)).toBe(hex));
	test.each(fixture.refuses)('"%s" is not a colour', (text) => expect(colourFromHex(text)).toBeUndefined());

	test('alpha is last, and only where it is asked for', () => {
		expect(toHex('rgb(51 85 170 / 50%)')).toBe('#3355AA');
		expect(toHex('rgb(51 85 170 / 50%)', true)).toBe('#3355AA80');
		expect(() => toHex('var(--k-colour-surface)')).toThrow('neither');
	});
});
