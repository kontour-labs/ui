import { getContext, setContext } from 'svelte';

/**
 * How going from page to page looks, and going back.
 *
 * - `predictive`: Android's, and the web's unless it is told otherwise. A page moves a third of the way across and fades.
 * - `swipe`: iOS's. A page slides in over the last one, which moves a third of the way and dims. A pane can be swiped back from anywhere on it.
 */
export type BackStyle = 'predictive' | 'swipe';

const key = Symbol('kontour-back-style');

/**
 * Chooses the style for everything inside. A function, so that it can change.
 *
 * @param style The style that going from page to page has.
 */
export function provideBackStyle(style: () => BackStyle): void {
	setContext(key, style);
}

/** The style in force, to be asked where it is used. */
export function enclosingBackStyle(): () => BackStyle {
	return getContext<(() => BackStyle) | undefined>(key) ?? (() => 'predictive');
}
