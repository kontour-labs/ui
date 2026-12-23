import type { DragHost, Handle } from '../dragdrop/drag-host.svelte.ts';
import type { Point } from '../dragdrop/drag-maths.ts';
import { pickUps } from '../dragdrop/pick-up.ts';

/** How far a finger held on a tab goes before it is moving it, and not only asking for its menu. */
const setsOff = 24;

export interface StripHoldOptions {
	host: DragHost;
	handle: Handle;
	disabled: () => boolean;
	/** Whether a hold on a tab opens a menu. */
	hasMenu: () => boolean;
	/** A finger is holding still on the tab. */
	onHeld: (at: Point) => void;
	/** A pointer has set off with it. */
	onSetOff: () => void;
	longPressed: () => void;
}

/**
 * Lets a tab of a `DocumentTabs` be picked up by a mouse, or by a finger that
 * holds it, as anything in a list is, except that a hold opens the tab's menu
 * where it has one. Let go there, and the menu stays. Moved on from there, the
 * finger has the tab.
 *
 * The tab is picked up only then, and not as its menu opens: it would lie over
 * the menu, as what is carried lies over everything.
 */
export function stripHold(tab: HTMLElement, { host, handle, disabled, hasMenu, onHeld, onSetOff, longPressed }: StripHoldOptions): () => void {
	let owned = false;
	/** Where a finger is holding still, with the tab's menu open. */
	let still: Point | undefined;

	const pickUp = (from: Point) => {
		owned = host.hurry() && host.pickUp(handle, from);
		if (owned) onSetOff();
	};
	return pickUps(tab, {
		start: () => 'auto',
		// Its × is pressed, and isn't a place to hold it by.
		ignores: '[data-k-strip-close]',
		takes: () => !disabled() && host.session?.phase !== 'carrying',
		onPickUp(from, held) {
			still = undefined;
			if (held) longPressed();
			if (!held || !hasMenu()) return pickUp(from);
			still = from;
			onHeld(from);
		},
		onCarry(at) {
			if (still) {
				if (Math.hypot(at.x - still.x, at.y - still.y) <= setsOff) return;
				pickUp(still);
				still = undefined;
			}
			if (owned) host.carry(at);
		},
		onEnd(lifted) {
			if (owned) lifted ? host.putDown() : host.cancel();
			owned = false;
			still = undefined;
		},
	});
}
