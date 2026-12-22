import type { Attachment } from 'svelte/attachments';
import { pressesTaken } from '../interaction/press-focus.ts';

export interface ClearFocusOnTapOptions {
	/** Off for a page that looks after focus itself, or a kiosk whose keyboard stays up. */
	enabled?: boolean;
}

/** What wants a press for itself, or takes the focus with it. */
const wanted =
	'a[href], button, input, select, textarea, label, summary, audio[controls], video[controls], iframe, [contenteditable]:not([contenteditable="false"]), [tabindex], [role="button"], [role="option"], [role="menuitem"]';

/** How far a finger may wander and still be a tap rather than a scroll. */
const slop = 10;

/**
 * Lets go of the field being typed in when an empty part of the page is tapped,
 * which is what puts a phone's keyboard away.
 *
 * ```svelte
 * <main {@attach clearFocusOnTap()}>…</main>
 * ```
 *
 * A browser does this for a mouse, and not every one does it for a finger. Put it
 * on whatever covers the screen: a tap outside it isn't heard. A tap on anything
 * that wants it is left alone, and a scroll keeps the keyboard up.
 */
export function clearFocusOnTap({ enabled = true }: ClearFocusOnTapOptions = {}): Attachment<HTMLElement> {
	return (element) => {
		if (!enabled) return;
		let from: { x: number; y: number; taken: number } | undefined;
		const down = (event: PointerEvent) => (from = event.isPrimary && event.button === 0 ? { x: event.clientX, y: event.clientY, taken: pressesTaken() } : undefined);
		const cancel = () => (from = undefined);
		const up = (event: PointerEvent) => {
			// A slider's track is none of what is `wanted`, and gives the focus to the input in it.
			const still = from && from.taken === pressesTaken() && Math.hypot(event.clientX - from.x, event.clientY - from.y) <= slop;
			from = undefined;
			if (!still || !(event.target instanceof Element)) return;
			const taker = event.target.closest(wanted);
			// This element may take focus itself, to be scrolled to, and that is no reason to keep it elsewhere.
			if (taker && taker !== element && element.contains(taker)) return;
			const { activeElement } = document;
			if (activeElement instanceof HTMLElement && element.contains(activeElement)) activeElement.blur();
		};
		element.addEventListener('pointerdown', down, { capture: true });
		element.addEventListener('pointercancel', cancel, { capture: true });
		element.addEventListener('pointerup', up);
		return () => {
			element.removeEventListener('pointerdown', down, { capture: true });
			element.removeEventListener('pointercancel', cancel, { capture: true });
			element.removeEventListener('pointerup', up);
		};
	};
}
