import { describe, expect, test } from 'vitest';
// The Compose library's `ContrastFixtureTest` reads the same file.
import fixture from '../../../../../../design/fixtures/contrast.json' with { type: 'json' };
import { contentColourFor, contrastRatio, ContrastThreshold, meetsContrast } from './contrast.ts';

describe('contrast', () => {
	test.each(fixture.ratios)('$foreground on $background: $why', ({ foreground, background, ratio, bodyText }) => {
		expect(contrastRatio(foreground, background)).toBeCloseTo(ratio, 2);
		expect(meetsContrast(foreground, background)).toBe(bodyText);
	});

	test.each(fixture.content)('$reads reads better on $background', ({ background, light = '#ffffff', dark = '#121212', reads }) => {
		expect(contentColourFor(background, light, dark)).toBe(reads === 'light' ? light : dark);
	});

	test('the thresholds', () => {
		const named = Object.fromEntries(Object.entries(ContrastThreshold).map(([name, value]) => [name[0]!.toLowerCase() + name.slice(1), value]));
		expect(named).toEqual(fixture.thresholds);
	});

	test('every way of writing a colour CSS and this both have', () => {
		for (const white of ['#fff', '#ffff', '#FFFFFF', '#ffffffff', 'rgb(255, 255, 255)', 'rgb(255 255 255 / 100%)', 'rgba(255, 255, 255, 1)', 'rgb(100% 100% 100%)']) {
			expect(contrastRatio(white, '#000')).toBeCloseTo(21, 5);
		}
		expect(contrastRatio('rgb(18 18 18 / 50%)', '#fff')).toBeCloseTo(contrastRatio('rgba(18,18,18,.5)', '#fff'), 5);
	});

	test('what it cannot measure, it says', () => {
		expect(() => contrastRatio('var(--k-colour-content)', '#fff')).toThrow(/neither/);
		expect(() => contrastRatio('white', '#000')).toThrow(/neither/);
	});
});
