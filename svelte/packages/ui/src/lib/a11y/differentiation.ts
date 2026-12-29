import { getContext, setContext } from 'svelte';

const key = Symbol('kontour-differentiate');

/**
 * Whether what tells things apart should be more than their colour: a pattern
 * as well as a hue, a symbol as well as a tint. Call it while the component is
 * being set up, and the function it answers with as often as you like.
 *
 * No component of the library leans on colour alone. This is for a drawing where
 * a second cue costs something in the ordinary case, such as the series of a
 * chart. A browser has no such setting to read, unlike a phone, so it is `false`
 * unless the app says otherwise with `provideDifferentiateWithoutColour`.
 */
export function differentiateWithoutColour(): () => boolean {
	return getContext<(() => boolean) | undefined>(key) ?? (() => false);
}

/**
 * An app's own setting, for everything inside the component that calls it.
 *
 * ```ts
 * provideDifferentiateWithoutColour(() => settings.patterns);
 * ```
 *
 * @param asked Whether the reader wants more than colour. A function, so that it can change.
 */
export function provideDifferentiateWithoutColour(asked: () => boolean): void {
	setContext(key, asked);
}
