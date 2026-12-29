import type { Snippet } from 'svelte';

/** What is drawn over what, lowest first. */
export const overlayLayers = ['sheet', 'dialog', 'menu', 'tooltip', 'toast', 'critical'] as const;

/**
 * Where an overlay goes in the stack. By what it is and not by when it opened,
 * or a menu opened from a sheet would depend on which was shown last.
 */
export type OverlayLayer = (typeof overlayLayers)[number];

/**
 * What is behind something that is over the page.
 *
 * - `none`: nothing. The page is as it was, and can still be used.
 * - `transparent`: nothing that is seen, but a press anywhere outside closes.
 * - `dimmed`: the same, with the page darkened, and out of reach.
 */
export type ScrimStyle = 'none' | 'transparent' | 'dimmed';

/** What a dimmed overlay does to the page behind it, besides dimming it. */
export type BackdropStyle = 'none' | 'blur' | 'scale' | 'blurAndScale';

export const blurs = (style: BackdropStyle): boolean => style === 'blur' || style === 'blurAndScale';
export const scales = (style: BackdropStyle): boolean => style === 'scale' || style === 'blurAndScale';

/** One thing in the stack. `Dialog`, `DropdownMenu` and the rest make their own: this is for something they aren't. */
export interface OverlayEntry {
	/** Which one it is. Showing another with the same key replaces it. */
	key: unknown;
	/** What it is over, and what is over it: a dialog is above a sheet, whichever opened first. */
	layer: OverlayLayer;
	/** `dimmed` where it is left out. */
	scrim?: ScrimStyle;
	/** `blur` where it is left out and the page is dimmed. */
	backdrop?: BackdropStyle;
	/** Whether a press outside it closes it. Yes, where it is left out. */
	dismissOnOutside?: boolean;
	/** Whether a scroll of the page closes it. As `dismissOnOutside`, unless it dims, where it is left out. */
	dismissOnScroll?: boolean;
	/** Whether Escape, and the back gesture where a browser has one to give, close it. Yes, where it is left out. */
	dismissOnBack?: boolean;
	/** Whether the keyboard stays inside it. Yes, where it is left out. */
	trapFocus?: boolean;
	/** What a screen reader calls the way out of it. */
	dismissLabel?: string;
	/** For one that moves itself out of the way, and calls `hide` when it has. */
	managesOwnExit?: boolean;
	/** How far in it is, from 0 to 1, for one that a finger can move. */
	visibility?: () => number;
	/** It was closed by a press outside, a scroll, Escape or a back gesture. */
	onDismiss?: () => void;
	/** What it draws. It fills the window, and only what it makes `pointer-events: auto` can be pressed. */
	content: Snippet;
}
