import type { Insets } from './anchoring.ts';

let probe: HTMLElement | undefined;

/** What the system keeps for itself at each edge, without the keyboard: a notch, a home indicator. */
export function safeArea(): Insets {
	if (!probe?.isConnected) {
		probe = document.createElement('div');
		probe.style.cssText =
			'position:fixed;visibility:hidden;pointer-events:none;width:0;height:0;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)';
		document.body.append(probe);
	}
	const { paddingTop, paddingRight, paddingBottom, paddingLeft } = getComputedStyle(probe);
	return { left: parseFloat(paddingLeft), top: parseFloat(paddingTop), right: parseFloat(paddingRight), bottom: parseFloat(paddingBottom) };
}

/**
 * What is taken off each edge of the window: the safe area, and the keyboard,
 * which on an iPhone covers the page rather than making it shorter.
 */
export function windowInsets(): Insets {
	const safe = safeArea();
	return { ...safe, bottom: Math.max(safe.bottom, keyboardHeight()) };
}

/** How much of the foot of the window the keyboard covers. */
export function keyboardHeight(): number {
	const view = window.visualViewport;
	// A page the reader has zoomed has a smaller window on it as well.
	if (!view || view.scale > 1.01) return 0;
	const covered = window.innerHeight - view.height - view.offsetTop;
	return covered > 40 ? covered : 0;
}
