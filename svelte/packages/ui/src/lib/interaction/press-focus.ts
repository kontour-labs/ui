const modifiers = new Set(['Shift', 'Control', 'Alt', 'Meta', 'CapsLock']);

let given = 0;

/** How many times a press has given something the focus, for whoever has to tell one that did from one that nothing wanted. */
export const pressFocuses = (): number => given;

/**
 * Gives the focus to something that a press has taken hold of, with no ring.
 *
 * A browser takes a focus given by script to be one the reader should be shown,
 * so `:focus-visible` matches it and the ring stays on a slider that was only
 * dragged. This marks it with `data-k-press-focus`, which a component leaves out:
 * `:focus-visible:not([data-k-press-focus])`. The first key takes the mark away,
 * and the ring is there from then on, as it is in Compose.
 */
export function focusFromPress(element: HTMLElement | null | undefined): void {
	if (!element) return;
	given++;
	if (!element.hasAttribute('data-k-press-focus')) {
		element.setAttribute('data-k-press-focus', '');
		const clear = () => {
			element.removeAttribute('data-k-press-focus');
			element.removeEventListener('keydown', key, true);
			element.removeEventListener('blur', blur);
		};
		const key = (event: KeyboardEvent) => {
			if (!modifiers.has(event.key)) clear();
		};
		// Another window in front blurs it too, and it is still the focus when this one is back.
		const blur = () => {
			if (document.activeElement !== element) clear();
		};
		element.addEventListener('keydown', key, true);
		element.addEventListener('blur', blur);
	}
	element.focus({ preventScroll: true });
}
