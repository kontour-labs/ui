import { kebab } from './css.ts';
import { colourNames } from './generated/tokens.ts';

const variables = colourNames.map((name) => `--k-colour-${kebab(name)}`);

let known = false;

/**
 * Tells the browser that the theme's variables are colours, which is what lets it
 * fade one: to CSS a variable is any text at all. Only when a theme asks to be
 * faded, because it is for the whole page and can't be taken back.
 */
export function registerColours(): void {
	if (known || !('registerProperty' in CSS)) return;
	known = true;
	for (const name of variables) {
		try {
			CSS.registerProperty({ name, syntax: '<color>', inherits: true, initialValue: 'transparent' });
		} catch {
			// The page has already said what it is.
		}
	}
}

/** Every colour of the theme, faded together. */
export const fadedColours = variables.map((name) => `${name} var(--k-motion-tween-default)`).join(', ');

/**
 * Ends whatever fades are running on `element`, where they were going.
 *
 * A change of contrast is one of widths as well, which don't fade, and half of a
 * change fading behind the other half is worse than either.
 */
export function cutFades(element: Element): void {
	for (const animation of element.getAnimations()) {
		if (animation instanceof CSSTransition && animation.transitionProperty.startsWith('--k-colour-')) animation.finish();
	}
}
