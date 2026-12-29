import type { Attachment } from 'svelte/attachments';
import { holdSlop } from '../../interaction/pressable.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import { dragSlop, swallowClick } from '../selection/drag.ts';

/** How long a finger holds a day still for a drag from it to draw a range: well short of a phone's own long press, and longer than any tap. */
const holdMillis = 250;
/** How much further across than up or down a finger sets off to draw one at once: within about 34° of level. A thumb that scrolls drifts too. */
const acrossSlope = 1.5;

export interface DayDrag {
	/** The day under a point of the window, if there is one. */
	dayAt(x: number, y: number): LocalDate | undefined;
	/** Whether a drag may start on it. */
	accepts(day: LocalDate): boolean;
	/** Whether a press on it takes hold of it at once: the start or the end of a range. */
	grabs?(day: LocalDate): boolean;
	/** `felt` where a finger has to be told that it draws now, and no longer scrolls. One that took hold of an end is told by `held`. */
	begin(day: LocalDate, grabbed: boolean, felt: boolean, x: number, y: number): void;
	/** A finger that took hold of an end has kept it still as long as a hold: until then it may only be tapping it. */
	held?(): void;
	move(x: number, y: number): void;
	/** Let go, rather than taken away by the browser. */
	lifted?(): void;
	end(): void;
}

/**
 * Days chosen by dragging over them, on something that scrolls up and down.
 *
 * A finger scrolls, so it draws by setting off across, by holding a day still for
 * a moment first, or by pressing an end of a range that is there. A mouse draws as
 * soon as it has moved. A pen is a finger here: the browser scrolls with both, and
 * would take the drag away.
 *
 * The element needs `touch-action: pan-y`, so that across is the script's, and up
 * and down stays the browser's until a range is being drawn.
 */
export const dayDrag =
	(drag: DayDrag): Attachment<HTMLElement> =>
	(element) => {
		let pointer: number | undefined;
		let live = false;
		let day: LocalDate | undefined;
		let [fromX, fromY] = [0, 0];
		let holding: ReturnType<typeof setTimeout> | undefined;

		const start = (grabbed: boolean, felt: boolean, x: number, y: number) => {
			clearTimeout(holding);
			live = true;
			try {
				element.setPointerCapture(pointer!);
			} catch {
				// Let go in the moment between.
			}
			drag.begin(day!, grabbed, felt, x, y);
		};
		const finish = () => {
			clearTimeout(holding);
			pointer = undefined;
			window.removeEventListener('pointermove', move);
			window.removeEventListener('pointerup', up);
			window.removeEventListener('pointercancel', up);
			if (!live) return;
			live = false;
			drag.end();
		};
		const down = (event: PointerEvent) => {
			if (pointer !== undefined) {
				// A second finger is a pinch, or a scroll, unless the first is drawing.
				if (!live && event.pointerId !== pointer) finish();
				return;
			}
			if (event.button !== 0) return;
			day = drag.dayAt(event.clientX, event.clientY);
			const grabbed = day !== undefined && drag.grabs?.(day) === true;
			if (!day || !(grabbed || drag.accepts(day))) return;
			pointer = event.pointerId;
			[fromX, fromY] = [event.clientX, event.clientY];
			window.addEventListener('pointermove', move);
			window.addEventListener('pointerup', up);
			window.addEventListener('pointercancel', up);
			const finger = event.pointerType !== 'mouse';
			if (grabbed) {
				start(true, false, fromX, fromY);
				if (finger) holding = setTimeout(() => drag.held?.(), holdMillis);
			} else if (finger) holding = setTimeout(() => start(false, true, fromX, fromY), holdMillis);
		};
		const move = (event: PointerEvent) => {
			if (event.pointerId !== pointer) return;
			const [dx, dy] = [event.clientX - fromX, event.clientY - fromY];
			const finger = event.pointerType !== 'mouse';
			const still = Math.hypot(dx, dy) <= (finger ? holdSlop : dragSlop);
			if (live) {
				// Carried off, the days it passes are what is felt.
				if (!still) clearTimeout(holding);
				return drag.move(event.clientX, event.clientY);
			}
			if (still) return;
			// Up and down is the page's.
			if (finger && Math.abs(dx) <= Math.abs(dy) * acrossSlope) return finish();
			start(false, false, fromX, fromY);
			drag.move(event.clientX, event.clientY);
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== pointer) return;
			const lifted = live && event.type === 'pointerup';
			if (lifted) drag.lifted?.();
			finish();
			if (lifted) swallowClick();
		};
		// Begun as a hold, it may yet go up or down, which the browser would scroll with.
		const keep = (event: Event) => {
			if (live && event.cancelable) event.preventDefault();
		};

		element.addEventListener('pointerdown', down);
		element.addEventListener('touchmove', keep, { passive: false });
		element.addEventListener('contextmenu', keep);
		return () => {
			finish();
			element.removeEventListener('pointerdown', down);
			element.removeEventListener('touchmove', keep);
			element.removeEventListener('contextmenu', keep);
		};
	};
