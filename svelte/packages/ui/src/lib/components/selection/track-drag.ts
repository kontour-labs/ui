import type { Attachment } from 'svelte/attachments';
import { focusFromPress } from '../../interaction/press-focus.ts';

export interface TrackDrag {
	/** The space at each end that the track doesn't use. */
	inset: number;
	disabled: () => boolean;
	/** A finger comes down, at a share of the way along that may be outside 0 to 1, of a track whose length is given. `false` leaves it alone. */
	start(finger: number, at: number, track: number): boolean | void;
	/** It has moved by a share of the track, whose length is given. */
	move(finger: number, by: number, track: number): void;
	end(finger: number): void;
	/** What a press gives the focus to. */
	focus?: () => HTMLElement | null | undefined;
}

export const isRtl = (element: Element): boolean => getComputedStyle(element).direction === 'rtl';

/**
 * A track that owns every press on it, at once and in both directions, as
 * Compose's `horizontalDragOwning` does: a slider is set by touching it, so
 * there is nothing to wait for. The page is still scrolled from anywhere else.
 * The element needs `touch-action: none`.
 */
export const trackDrag =
	(drag: TrackDrag): Attachment<HTMLElement> =>
	(element) => {
		const fingers = new Map<number, number>();
		let rtl = false;
		let track = 1;

		// The browser's own range input would follow the finger as well, by its own
		// rules. Both of its beginnings are refused, and the focus given by hand.
		const refuse = (event: Event) => {
			if (!drag.disabled() && event.cancelable && !(event instanceof MouseEvent && event.button !== 0)) event.preventDefault();
		};
		const down = (event: PointerEvent) => {
			if (event.button !== 0 || drag.disabled()) return;
			const box = element.getBoundingClientRect();
			rtl = isRtl(element);
			track = Math.max(1, box.width - drag.inset * 2);
			const along = (event.clientX - box.left - drag.inset) / track;
			if (drag.start(event.pointerId, rtl ? 1 - along : along, track) === false) return;
			fingers.set(event.pointerId, event.clientX);
			element.setPointerCapture(event.pointerId);
			focusFromPress(drag.focus?.());
		};
		const move = (event: PointerEvent) => {
			const last = fingers.get(event.pointerId);
			const by = event.clientX - (last ?? event.clientX);
			if (last === undefined || by === 0) return;
			fingers.set(event.pointerId, event.clientX);
			drag.move(event.pointerId, (rtl ? -by : by) / track, track);
		};
		const up = (event: PointerEvent) => {
			if (fingers.delete(event.pointerId)) drag.end(event.pointerId);
		};

		element.addEventListener('mousedown', refuse);
		element.addEventListener('touchstart', refuse, { passive: false });
		element.addEventListener('pointerdown', down);
		element.addEventListener('pointermove', move);
		element.addEventListener('pointerup', up);
		element.addEventListener('pointercancel', up);
		element.addEventListener('lostpointercapture', up);
		return () => {
			element.removeEventListener('mousedown', refuse);
			element.removeEventListener('touchstart', refuse);
			element.removeEventListener('pointerdown', down);
			element.removeEventListener('pointermove', move);
			element.removeEventListener('pointerup', up);
			element.removeEventListener('pointercancel', up);
			element.removeEventListener('lostpointercapture', up);
		};
	};
