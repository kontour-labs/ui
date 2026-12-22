import type { Insets } from './anchoring.ts';

let probe: HTMLElement | undefined;

/**
 * What is taken off each edge of the window: a notch, a home indicator, and the
 * keyboard, which on an iPhone covers the page rather than making it shorter, and
 * pushes what is at the top out of sight to show the field being typed in.
 */
export function windowInsets(): Insets {
	const view = window.visualViewport;
	if (!probe?.isConnected) {
		probe = document.createElement('div');
		probe.style.cssText =
			'position:fixed;visibility:hidden;pointer-events:none;width:0;height:0;padding:env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)';
		document.body.append(probe);
	}
	const { paddingTop, paddingRight, paddingBottom, paddingLeft } = getComputedStyle(probe);
	return { left: parseFloat(paddingLeft), top: Math.max(parseFloat(paddingTop), keyboardHeight() ? view!.offsetTop : 0), right: parseFloat(paddingRight), bottom: Math.max(parseFloat(paddingBottom), keyboardHeight()) };
}

/** How much of the foot of the window the keyboard covers. */
export function keyboardHeight(): number {
	const view = window.visualViewport;
	// A page the reader has zoomed has a smaller window on it as well.
	if (!view || view.scale > 1.01) return 0;
	const covered = window.innerHeight - view.height - view.offsetTop;
	return covered > 40 ? covered : 0;
}
