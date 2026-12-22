import { focusFromPress } from '../interaction/press-focus.ts';

let kind: 'keyboard' | 'touch' | 'mouse' = 'mouse';
let pressed: HTMLElement | undefined;
let listening = false;

/** Starts to hear how the reader is using the page. Once is enough. */
export function hearInput(): void {
	if (listening) return;
	listening = true;
	window.addEventListener(
		'keydown',
		(event) => {
			// Option and Tab is how Safari reaches a button.
			if (!event.metaKey && !event.ctrlKey && (!event.altKey || event.key === 'Tab')) kind = 'keyboard';
		},
		{ capture: true, passive: true },
	);
	window.addEventListener(
		'pointerdown',
		(event) => {
			kind = event.pointerType === 'mouse' ? 'mouse' : 'touch';
			const control = event.target instanceof Element ? event.target.closest('a[href], button, input, select, textarea, [tabindex]') : null;
			pressed = control instanceof HTMLElement ? control : undefined;
		},
		{ capture: true, passive: true },
	);
}

export const byKeyboard = (): boolean => kind === 'keyboard';
/** A finger or a pen. */
export const byTouch = (): boolean => kind === 'touch';

/** What the reader is on now: what has the focus or, in Safari, which gives a pressed button none, what was pressed. */
export function inHand(): HTMLElement | undefined {
	const active = document.activeElement instanceof HTMLElement ? document.activeElement : document.body;
	// Safari leaves it on whatever round the button can have it.
	if (kind !== 'keyboard' && pressed?.isConnected && active.contains(pressed)) return pressed;
	return active === document.body ? undefined : active;
}

/** Gives the focus back to where it was, showing a ring only to a reader who is using the keyboard. */
export function focusAgain(element: HTMLElement | undefined): void {
	if (!element?.isConnected) return;
	// A finger that is done with a dialog hasn't asked for the keyboard back.
	if (kind === 'touch' && element.matches('input, textarea, [contenteditable]')) return;
	if (kind === 'keyboard') element.focus({ preventScroll: true });
	else focusFromPress(element);
}
