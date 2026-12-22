import { getContext, setContext } from 'svelte';

const key = Symbol('kontour-named-by-content');

/**
 * Tells what is inside a control that the control is called by what it says: a
 * row, a button, a card that can be pressed. A picture of somebody beside their
 * name then leaves the name out, or it would be read twice.
 */
export function provideNamedByContent(named: () => boolean): void {
	setContext(key, named);
}

/** Whether what is here is read as part of the name of what it is in. */
export function isNamedByContent(): () => boolean {
	return getContext<(() => boolean) | undefined>(key) ?? (() => false);
}
