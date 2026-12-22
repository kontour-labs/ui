import { contentColourFor } from '../a11y/contrast.ts';
import { colourValue, isColourName, type Colour } from '../theme/css.ts';
import type { ColourName } from '../theme/generated/tokens.ts';

/** The theme's own grounds, and the colour it means to be read on each. */
const onGround: Partial<Record<ColourName, ColourName>> = {
	background: 'content',
	surface: 'content',
	surfaceSunken: 'content',
	surfaceIndicator: 'content',
	surfaceRaised: 'content',
	surfaceInverse: 'onSurfaceInverse',
	primary: 'onPrimary',
	...tone('accent'),
	...tone('success'),
	...tone('warning'),
	...tone('danger'),
	...tone('info'),
};

function tone(name: 'accent' | 'success' | 'warning' | 'danger' | 'info'): Partial<Record<ColourName, ColourName>> {
	return { [`${name}.solid`]: `${name}.onSolid`, [`${name}.container`]: `${name}.onContainer` };
}

const white = '#ffffff';
const black = '#121212';

/**
 * The colour to read on `ground`, or `undefined` to leave the surrounding one,
 * which is right for a ground that can be seen through.
 */
export function contentColour(ground: Colour): string | undefined {
	if (ground === 'transparent') return undefined;
	if (isColourName(ground)) return colourValue(onGround[ground] ?? 'content');
	let ink: string;
	try {
		ink = contentColourFor(ground, white, black);
	} catch {
		// A `var()`, or a colour in a space only the browser can work out.
		return undefined;
	}
	// Which of the theme's two inks is the light one changes with the scheme.
	return ink === white
		? 'light-dark(var(--k-colour-on-primary), var(--k-colour-content))'
		: 'light-dark(var(--k-colour-content), var(--k-colour-on-primary))';
}
