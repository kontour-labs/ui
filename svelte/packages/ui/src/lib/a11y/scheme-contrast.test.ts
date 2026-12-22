import { expect, it } from 'vitest';
import { darkColours, highContrastDarkColours, highContrastLightColours, lightColours } from '../theme/generated/tokens.ts';
import { brandIsSafeForText, contrastFailures } from './scheme-contrast.ts';

it('passes the library’s own schemes, each at its own tier', () => {
	expect(contrastFailures(lightColours, 'standard')).toEqual([]);
	expect(contrastFailures(darkColours, 'standard')).toEqual([]);
	expect(contrastFailures(highContrastLightColours, 'high')).toEqual([]);
	expect(contrastFailures(highContrastDarkColours, 'high')).toEqual([]);
});

it('names the pairing that fails', () => {
	const pale = { ...lightColours, contentMuted: '#bbbbbb' };
	const failures = contrastFailures(pale, 'standard');
	expect(failures.map((it) => it.pair)).toContain('contentMuted on surface');
	expect(failures.every((it) => it.ratio < it.required)).toBe(true);
});

it('answers for the brand colour on its own', () => {
	expect(brandIsSafeForText({ ...lightColours, brand: '#bb86fc' })).toBe(false);
	expect(brandIsSafeForText({ ...lightColours, brand: '#6d28d9' })).toBe(true);
});
