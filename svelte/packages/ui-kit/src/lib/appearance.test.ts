import { describe, expect, it } from 'vitest';
import { appearanceAttributes, parseAppearance, writeAppearance, type AppearanceChoices } from './appearance.svelte.ts';

describe('the appearance cookie', () => {
	it('reads back what it wrote', () => {
		const each: AppearanceChoices[] = [{}, { darkTheme: true }, { darkTheme: false, contrast: 'high' }, { contrast: 'standard', reduceMotion: true }, { reduceMotion: false }];
		for (const choices of each) expect(parseAppearance(writeAppearance(choices))).toEqual({ darkTheme: undefined, contrast: undefined, reduceMotion: undefined, ...choices });
	});
	it('says it on the page as the theme does', () => {
		expect(appearanceAttributes({})).toBe('');
		expect(appearanceAttributes({ darkTheme: true, reduceMotion: false })).toBe(' data-k-theme="dark" data-k-motion="full"');
	});
	it('makes nothing of what it does not know', () => {
		expect(parseAppearance('blue.sideways')).toEqual({});
		expect(parseAppearance(undefined)).toEqual({});
	});
});
