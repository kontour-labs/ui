import type { Rect } from './anchoring.ts';

/**
 * What an overlay written inside something belongs to: what it is written in, as
 * Compose's is laid out against its parent. `marker` is a hidden element of its own.
 */
export function writtenIn(marker: HTMLElement | undefined): HTMLElement | undefined {
	let round = marker?.parentElement ?? undefined;
	while (round && getComputedStyle(round).display === 'contents') round = round.parentElement ?? undefined;
	return round;
}

/** Where it is, or nothing once it has left the page or is no longer laid out. */
export function boundsOf(element: HTMLElement | undefined): Rect | undefined {
	return element?.isConnected && element.getClientRects().length > 0 ? element.getBoundingClientRect() : undefined;
}
