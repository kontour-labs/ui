import type { Attachment } from 'svelte/attachments';
import { coast, FingerTrack } from './sheet-physics.ts';

/** What a drag moves: the sheet, which knows where it may go. */
export interface DraggedSheet {
	/** Whether it is on its way somewhere, so that a finger laid on it catches it. */
	readonly moving: boolean;
	/** Whether it is as far up as it goes. */
	readonly expanded: boolean;
	/** A finger has caught it, or is about to move it. */
	hold(): void;
	/** Moves it, down being positive, and answers how much of that it used. Anything past its ends it may stretch by. */
	drag(by: number): number;
	/** Let go of, at `velocity` pixels a second. */
	release(velocity: number): void;
}

/** How a touch was dealt with, for a page that shows it. */
export type SheetGesture = 'sheet' | 'browser' | 'across';

export interface SheetDragOptions {
	sheet: DraggedSheet;
	onGesture?: (gesture: SheetGesture) => void;
	/** The drag went on from the sheet into the list. */
	onHandOver?: () => void;
}

/** How far a finger goes before whose it is is settled. Less than any browser waits before it starts to scroll. */
const slop = 6;
/** How much steeper than across it goes to be the sheet's rather than a carousel's: about sixty degrees. */
const steepness = 1.75;

const scrolls = (element: Element, axis: 'x' | 'y') => {
	const style = getComputedStyle(element);
	const over = axis === 'y' ? element.scrollHeight - element.clientHeight : element.scrollWidth - element.clientWidth;
	return over > 1 && /auto|scroll/.test(axis === 'y' ? style.overflowY : style.overflowX);
};

function scroller(from: EventTarget | null, within: Element, axis: 'x' | 'y'): HTMLElement | undefined {
	for (let each = from instanceof Element ? from : null; each && each !== within.parentElement; each = each.parentElement)
		if (scrolls(each, axis)) return each as HTMLElement;
	return undefined;
}

/**
 * One finger, moving a sheet and then scrolling what is in it.
 *
 * A browser settles early whether a touch scrolls, and won't hand it over
 * afterwards. So whose it is is asked once, as it sets off:
 *
 * - **Up, with the sheet not yet at the top**, or **down, with the list at its
 *   top**, is the sheet's. If it reaches the top with the finger still going, the
 *   list is scrolled from here, and thrown from here.
 * - Anything else is the browser's own scrolling, which nothing here can match.
 *   It stops at the top of the list and doesn't go on to the sheet, which is
 *   Compose's rule as well.
 */
export function sheetDrag({ sheet, onGesture, onHandOver }: SheetDragOptions): Attachment<HTMLElement> {
	return (element) => {
		let finger: number | undefined;
		let whose: SheetGesture | undefined;
		let start = { x: 0, y: 0 };
		let y = 0;
		let track = new FingerTrack(0);
		let list: HTMLElement | undefined;
		let caught = false;
		let handed = false;
		let coasting: number | undefined;

		const stopCoasting = () => {
			if (coasting !== undefined) cancelAnimationFrame(coasting);
			coasting = undefined;
		};

		const throwList = (within: HTMLElement, velocity: number) => {
			const [from, started] = [within.scrollTop, performance.now()];
			const frame = (now: number) => {
				const at = coast(velocity, Math.max(0, now - started));
				const to = from + at.distance;
				within.scrollTop = to;
				const end = to <= 0 || to >= within.scrollHeight - within.clientHeight;
				coasting = end || Math.abs(at.velocity) < 20 ? undefined : requestAnimationFrame(frame);
			};
			coasting = requestAnimationFrame(frame);
		};

		const move = (by: number) => {
			let left = by;
			// Back down: what the finger scrolled of the list comes back before the sheet moves.
			if (left > 0 && list && list.scrollTop > 0) {
				const before = list.scrollTop;
				list.scrollTop = before - left;
				left -= before - list.scrollTop;
			}
			// Up at the top, with a list to scroll: nothing to stretch, so the list has it.
			const room = left < 0 && sheet.expanded && list;
			if (!room && left !== 0) left -= sheet.drag(left);
			if (left < 0 && list) {
				if (!handed) {
					handed = true;
					onHandOver?.();
				}
				list.scrollTop -= left;
			}
		};

		const down = (event: TouchEvent) => {
			stopCoasting();
			if (finger !== undefined) return;
			const touch = event.changedTouches[0]!;
			finger = touch.identifier;
			whose = undefined;
			handed = false;
			start = { x: touch.clientX, y: touch.clientY };
			y = touch.clientY;
			track = new FingerTrack(event.timeStamp);
			list = scroller(event.target, element, 'y');
			caught = sheet.moving;
			if (caught) sheet.hold();
		};

		const decide = (event: TouchEvent, dx: number, dy: number): SheetGesture => {
			const across = scroller(event.target, element, 'x');
			if (Math.abs(dy) < Math.abs(dx) * (across ? steepness : 1)) return 'across';
			if (caught) return 'sheet';
			if (dy < 0) return sheet.expanded && list ? 'browser' : 'sheet';
			return list && list.scrollTop > 0 ? 'browser' : 'sheet';
		};

		const moved = (event: TouchEvent) => {
			const touch = [...event.changedTouches].find((each) => each.identifier === finger);
			if (!touch) return;
			if (whose === undefined) {
				const [dx, dy] = [touch.clientX - start.x, touch.clientY - start.y];
				if (Math.hypot(dx, dy) < slop) return;
				whose = decide(event, dx, dy);
				// Too late to ask: the browser is scrolling already.
				if (whose === 'sheet' && !event.cancelable) whose = 'browser';
				onGesture?.(whose);
				if (whose === 'sheet' && !caught) sheet.hold();
				// What it took to tell is part of a throw's run, and moves nothing: the sheet doesn't jump to the finger.
				track.move(event.timeStamp, dy);
				y = touch.clientY;
				if (whose === 'sheet') event.preventDefault();
				return;
			}
			if (whose !== 'sheet') return;
			event.preventDefault();
			const by = touch.clientY - y;
			y = touch.clientY;
			track.move(event.timeStamp, by);
			move(by);
		};

		const up = (event: TouchEvent) => {
			if (![...event.changedTouches].some((each) => each.identifier === finger)) return;
			finger = undefined;
			const lifted = event.type === 'touchend';
			if (whose !== 'sheet') {
				// Caught and never moved: on to where it was going, or the nearest place to rest.
				if (caught) sheet.release(0);
				return;
			}
			if (handed && sheet.expanded && list) {
				sheet.release(0);
				if (lifted && Math.abs(track.velocity(event.timeStamp)) > 50) throwList(list, -track.velocity(event.timeStamp));
				return;
			}
			sheet.release(lifted ? track.throw(event.timeStamp) : 0);
		};

		element.addEventListener('touchstart', down, { passive: true });
		element.addEventListener('touchmove', moved, { passive: false });
		element.addEventListener('touchend', up);
		element.addEventListener('touchcancel', up);
		element.addEventListener('wheel', stopCoasting, { passive: true });
		return () => {
			stopCoasting();
			element.removeEventListener('touchstart', down);
			element.removeEventListener('touchmove', moved);
			element.removeEventListener('touchend', up);
			element.removeEventListener('touchcancel', up);
			element.removeEventListener('wheel', stopCoasting);
		};
	};
}
