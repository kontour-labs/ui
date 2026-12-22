import type { Attachment } from 'svelte/attachments';
import { dragSlop, swallowClick } from '../components/selection/drag.ts';
import { holdSlop, longPress } from '../interaction/pressable.ts';

export interface ToastGesture {
	/** A pointer is down on it. */
	press(): void;
	/** Whether holding it still would do anything. */
	canGather(): boolean;
	/** It was held still, from the press, for as long as a long press is. */
	gather(): void;
	/** It has become a drag. */
	start(): void;
	/** It moved this far since the last. */
	pull(dx: number, dy: number): void;
	/** It is over. `lifted` is false where it was taken away rather than let go. */
	end(lifted: boolean): void;
}

/**
 * A toast's drag, in any direction, and holding it still. What is pressed inside
 * it stays the browser's own until the pointer moves or the hold is up, and
 * after either its click never happens. One taken off in the middle of a drag
 * hears no more of it.
 *
 * A hold is only ever timed from the press: a drag that stops is still a drag.
 * The element needs `touch-action: none`, or the page scrolls under it.
 */
export const toastGesture =
	(on: ToastGesture): Attachment<HTMLElement> =>
	(element) => {
		let pointer: number | undefined;
		let touched = false;
		/** Whether it is a drag or a hold now, and no longer a press. */
		let taken = false;
		let holding: ReturnType<typeof setTimeout> | undefined;
		let [fromX, fromY, atX, atY] = [0, 0, 0, 0];

		const take = () => {
			taken = true;
			// What was pressed may be about to go, and the rest of the gesture with it.
			if (pointer !== undefined && element.hasPointerCapture?.(pointer) === false) element.setPointerCapture(pointer);
		};
		const down = (event: PointerEvent) => {
			// A second finger isn't holding still.
			if (pointer !== undefined) return clearTimeout(holding);
			if (event.button !== 0) return;
			pointer = event.pointerId;
			touched = event.pointerType !== 'mouse';
			taken = false;
			[fromX, fromY] = [atX, atY] = [event.clientX, event.clientY];
			window.addEventListener('pointermove', moved);
			window.addEventListener('pointerup', up);
			window.addEventListener('pointercancel', cancelled);
			if (on.canGather()) {
				holding = setTimeout(() => {
					if (!on.canGather()) return;
					take();
					on.gather();
				}, longPress);
			}
			on.press();
		};
		const moved = (event: PointerEvent) => {
			if (event.pointerId !== pointer) return;
			const wander = Math.hypot(event.clientX - fromX, event.clientY - fromY);
			if (wander > holdSlop) clearTimeout(holding);
			if (!taken) {
				if (wander < dragSlop) return;
				take();
				on.start();
			}
			const [dx, dy] = [event.clientX - atX, event.clientY - atY];
			[atX, atY] = [event.clientX, event.clientY];
			if (dx || dy) on.pull(dx, dy);
		};
		const letGo = () => {
			clearTimeout(holding);
			pointer = undefined;
			window.removeEventListener('pointermove', moved);
			window.removeEventListener('pointerup', up);
			window.removeEventListener('pointercancel', cancelled);
		};
		const finish = (lifted: boolean) => {
			letGo();
			if (taken && lifted) swallowClick();
			on.end(lifted && taken);
			taken = false;
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId === pointer) finish(true);
		};
		const cancelled = (event: PointerEvent) => {
			if (event.pointerId === pointer) finish(false);
		};
		// Android opens its menu on a hold, under the finger that is still down.
		const menu = (event: Event) => {
			if (touched && pointer !== undefined) event.preventDefault();
		};

		element.addEventListener('pointerdown', down);
		element.addEventListener('contextmenu', menu);
		return () => {
			element.removeEventListener('pointerdown', down);
			element.removeEventListener('contextmenu', menu);
			// Without an end: something else is in front, and what is torn down reads the state of before.
			letGo();
		};
	};
