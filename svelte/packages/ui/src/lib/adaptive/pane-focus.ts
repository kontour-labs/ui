import { focusFromPress } from '../interaction/press-focus.ts';

/** What has the focus in `pane`, if anything there does. */
export function focusWithin(pane: HTMLElement | undefined): HTMLElement | undefined {
	const active = document.activeElement;
	return active instanceof HTMLElement && pane?.contains(active) ? active : undefined;
}

/**
 * Gives the focus to a pane whose neighbour has gone and had it, or it would be
 * at the top of the page. `back` is what had it in this pane before, and has it
 * again. Otherwise it is the pane, so that what a keyboard or a screen reader
 * comes to next is what is in it. Left alone where the app has put it somewhere
 * itself, a heading as a rule.
 */
export function takeFocus(pane: HTMLElement, gone: HTMLElement | undefined, back?: HTMLElement): void {
	const active = document.activeElement;
	if (active && active !== document.body && !gone?.contains(active)) return;
	if (back?.isConnected && pane.contains(back)) {
		focusFromPress(back);
		return;
	}
	pane.tabIndex = -1;
	pane.addEventListener('blur', () => pane.removeAttribute('tabindex'), { once: true });
	focusFromPress(pane);
}
