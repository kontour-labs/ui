import { contrastFailures, darkColours, type ColourScheme } from '@kontour-labs/ui';
import { expect, it } from 'vitest'; // not shown

const oceanDark: ColourScheme = {
	...darkColours,
	accent: { solid: '#4FC3F7', onSolid: '#002E3F', container: '#0A2A38', onContainer: '#B3E5FC', border: '#17495E' },
	brand: '#4FC3F7',
	focusRing: '#4FC3F7',
};

it('is readable', () => {
	expect(contrastFailures(oceanDark, 'standard')).toEqual([]);
});
