import { describe, expect, it } from 'vitest';
import { windowWidthClassFor } from '../adaptive/window-size-class.ts';
import { arranged, markerParts } from './nav-bar.ts';
import { navigationSuiteTypeFor } from './navigation-suite.svelte.ts';

describe('navigationSuiteTypeFor', () => {
	it('is a bar on a phone, a rail on a small tablet and a sidebar on anything wider', () => {
		expect([400, 599, 600, 839, 840, 1600].map((width) => navigationSuiteTypeFor(windowWidthClassFor(width)))).toEqual(['bar', 'bar', 'rail', 'rail', 'expandedRail', 'expandedRail']);
	});
});

describe('arranged', () => {
	it('is a word of CSS, or a space between them, in the middle unless it says', () => {
		expect(arranged('spaceBetween')).toEqual({ justify: 'space-between', gap: 0 });
		expect(arranged({ gap: 20 })).toEqual({ justify: 'center', gap: 20 });
		expect(arranged({ gap: 20, align: 'end' })).toEqual({ justify: 'flex-end', gap: 20 });
	});
});

describe('markerParts', () => {
	it('says which it goes round, however it was written', () => {
		expect(markerParts('destination')).toEqual({ covers: true, inset: 0 });
		expect(markerParts('glyph').covers).toBe(false);
		expect(markerParts({ around: 'destination', inset: 3 }).inset).toBe(3);
		expect(markerParts({ around: 'glyph', width: 56, height: 32 })).toMatchObject({ covers: false, width: 56, height: 32 });
	});
});
