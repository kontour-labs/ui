import type { Attachment } from 'svelte/attachments';
import { carriesAtOnce, isCarrying } from '../dragdrop/pick-up.ts';
import { keptPress } from '../interaction/keeps-presses.ts';
import { coast, FingerTrack } from './sheet-physics.ts';
import { WheelTurns, type WheelTurn } from './sheet-wheel.ts';

/** What a drag moves: the sheet, which knows where it may go. */
export interface DraggedSheet {
	/** Whether it is on its way somewhere, so that a finger laid on it catches it. */
	readonly moving: boolean;
	/** Whether it is as far up as it goes. */
	readonly expanded: boolean;
	/** Whether a list in it scrolls where the sheet is, without drawing it up first. */
	readonly scrollsInPlace: boolean;
	/** Whether it is on its way to somewhere a list scrolls in place, and a finger on the list leaves it to land. */
	readonly landing: boolean;
	/** Whether it is on its way as far up as it goes. */
	readonly opening: boolean;
	/** Whether there is more in it than shows. */
	readonly cutOff: boolean;
	/** Whether scrolling moves it before what is in it. */
	readonly scrollExpands: boolean;
	/** Whether there is more than one place for it to rest, so that a wheel has something to do with it. */
	readonly steps: boolean;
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
	/** Whether there is a place for it to rest above where it is, or below it, that isn't out of sight. */
	canStep?: (way: 'up' | 'down') => boolean;
	/** Goes on to that place. */
	onStep?: (way: 'up' | 'down') => void;
	/** How far down from the top edge is the sheet's own to be dragged by, and not its list's. */
	grabBand?: () => number;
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

/** Whether there is a word under the pointer, for a mouse to select. */
function onWords(target: Element, x: number, y: number): boolean {
	const range = document.createRange();
	return [...target.childNodes].some((each) => {
		if (each.nodeType !== Node.TEXT_NODE || !each.textContent?.trim()) return false;
		range.selectNodeContents(each);
		return [...range.getClientRects()].some((box) => x >= box.left && x <= box.right && y >= box.top && y <= box.bottom);
	});
}

const pressable = 'a, button, input, textarea, select, label, summary, video, audio, [role="button"], [role="slider"], [contenteditable="true"], [draggable="true"], [tabindex]:not([tabindex="-1"])';

/** Marks what is turned or pulled up and down by itself, such as a wheel: a drag that begins on it is never the sheet's. */
const ownsDrags = '[data-k-own-drag]';
/** What heads a sheet: a drag that begins on it is the sheet's, even where it is stuck to the top of a list. */
const heads = '[data-k-sheet-header], [data-k-top-bar]';
/** What the reader is in, rather than what the sheet holds, and which scrolls by itself while it can. */
const ownsWheel = 'textarea, select, [contenteditable]:not([contenteditable="false"])';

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
 * - **On a header or a top bar it is the sheet's wherever the list is**, but for up
 *   with the sheet at its top, where there is only the list left to move.
 *
 * A mouse drags it by whatever isn't a control or a word, or something in it that the
 * mouse carries, as it does a row that is put in order.
 *
 * **A wheel or a trackpad moves the sheet first too**, a place at a time: down, it
 * opens it until it is as far up as it goes, and only then scrolls the list. Up,
 * from the top of the list, it lowers it, and never out of sight. Until
 * 2026-12-23, for 0.6.0, it only scrolled, and opened the sheet at the list's end,
 * as was asked for in October: *"i don't want that, i want it to just scroll"*.
 * Having used it, the owner asked for the opposite: *"if there's scrolling content
 * within a sheet, it'll scroll that instead of expanding or collapsing the
 * sheet"*. The old way is what `scrollExpands={false}` still does, but for lowering
 * it, which nothing about a wheel did there until 0.6.3. `WheelTurns`
 * tells one gesture from the next.
 */
export function sheetDrag({ sheet, onGesture, onHandOver, canStep, onStep, grabBand }: SheetDragOptions): Attachment<HTMLElement> {
	return (element) => {
		let finger: number | undefined;
		let whose: SheetGesture | undefined;
		let start = { x: 0, y: 0 };
		let y = 0;
		let track = new FingerTrack(0);
		let list: HTMLElement | undefined;
		let caught = false;
		let landing = false;
		let handed = false;
		let byHeader = false;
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
			if (left > 0 && list && list.scrollTop > 0 && (handed || !byHeader)) {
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
			if (finger !== undefined || (event.target as Element).closest?.(ownsDrags)) return;
			const touch = event.changedTouches[0]!;
			finger = touch.identifier;
			whose = undefined;
			handed = false;
			start = { x: touch.clientX, y: touch.clientY };
			y = touch.clientY;
			track = new FingerTrack(event.timeStamp);
			list = scroller(event.target, element, 'y');
			const grabbed = touch.clientY - element.getBoundingClientRect().top < (grabBand?.() ?? 0);
			byHeader = (event.target as Element).closest(heads) !== null;
			landing = sheet.landing && !grabbed && !byHeader && list !== undefined;
			caught = sheet.moving && !landing;
			if (caught) sheet.hold();
		};

		const decide = (event: TouchEvent, dx: number, dy: number): SheetGesture => {
			const across = scroller(event.target, element, 'x');
			if (Math.abs(dy) < Math.abs(dx) * (across ? steepness : 1)) return 'across';
			if (caught) return 'sheet';
			if (landing) return 'browser';
			if (dy < 0) return (sheet.expanded || (sheet.scrollsInPlace && !byHeader)) && list ? 'browser' : 'sheet';
			return list && list.scrollTop > 0 && !byHeader ? 'browser' : 'sheet';
		};

		const moved = (event: TouchEvent) => {
			const touch = [...event.changedTouches].find((each) => each.identifier === finger);
			if (!touch) return;
			if (whose === undefined) {
				const [dx, dy] = [touch.clientX - start.x, touch.clientY - start.y];
				if (Math.hypot(dx, dy) < slop) return;
				// Something in it has this one already: a row being swiped, a list being pulled.
				whose = event.defaultPrevented ? 'across' : decide(event, dx, dy);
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

		let mouse: { id: number; x: number; y: number; dragging: boolean } | undefined;
		// By the window: a quick one is off the sheet before the sheet has heard that it moved.
		const hearMouse = (on: boolean) => {
			const change = on ? 'addEventListener' : 'removeEventListener';
			window[change]('pointermove', mouseMove as EventListener);
			window[change]('pointerup', mouseUp as EventListener);
			window[change]('pointercancel', mouseUp as EventListener);
		};
		const letGoOfMouse = () => {
			mouse = undefined;
			hearMouse(false);
		};
		const mouseDown = (event: PointerEvent, kept = false) => {
			if (event.pointerType !== 'mouse' || event.button !== 0 || mouse || event.defaultPrevented || carriesAtOnce(event)) return;
			const target = event.target as Element;
			if (target.closest(ownsDrags)) return;
			const grip = target.closest('[data-k-sheet-handle]');
			if (!grip && target.closest(pressable) !== element.closest(pressable)) return;
			// What a bar kept has none of its words to select either.
			const held = grip ?? (kept || target.closest(heads));
			if (!held && onWords(target, event.clientX, event.clientY)) return;
			// On a scrollbar.
			if (target !== element && event.offsetX > (target as HTMLElement).clientWidth && target.scrollHeight > target.clientHeight) return;
			mouse = { id: event.pointerId, x: event.clientX, y: event.clientY, dragging: false };
			track = new FingerTrack(event.timeStamp);
			hearMouse(true);
		};
		const barDown = (event: Event) => mouseDown((event as CustomEvent<PointerEvent>).detail, true);
		// Or the browser carries off the picture it was pressed on instead.
		const noCarrying = (event: DragEvent) => {
			if (mouse) event.preventDefault();
		};
		const mouseMove = (event: PointerEvent) => {
			if (event.pointerId !== mouse?.id) return;
			// Held still for long enough, and something in it was picked up.
			if (isCarrying()) return dropMouse(0);
			const by = event.clientY - mouse.y;
			if (!mouse.dragging) {
				const across = Math.abs(event.clientX - mouse.x);
				if (Math.max(across, Math.abs(by)) < 3) return;
				if (across > Math.abs(by) || event.buttons === 0) return letGoOfMouse();
				mouse.dragging = true;
				element.setPointerCapture(event.pointerId);
				getSelection()?.removeAllRanges();
				element.style.userSelect = 'none';
				list = undefined;
				sheet.hold();
			}
			mouse.y = event.clientY;
			track.move(event.timeStamp, by);
			sheet.drag(by);
		};
		const mouseUp = (event: PointerEvent) => {
			if (event.pointerId === mouse?.id) dropMouse(event.type === 'pointerup' ? track.throw(event.timeStamp) : 0);
		};
		const dropMouse = (velocity: number) => {
			const dragging = mouse?.dragging;
			letGoOfMouse();
			if (!dragging) return;
			element.style.userSelect = '';
			sheet.release(velocity);
		};

		/** From what is under the pointer out to the sheet. */
		const scrollersAt = function* (target: EventTarget | null) {
			for (let each = target as Element | null; each && each !== element.parentElement; each = each.parentElement) if (scrolls(each, 'y')) yield each;
		};

		const turns = new WheelTurns();
		/** Whether what is under the pointer has somewhere to scroll before the sheet moves. */
		const contentFirst = (event: WheelEvent) => {
			for (const each of scrollersAt(event.target)) {
				if (event.deltaY < 0 ? each.scrollTop > 0.5 : each.matches(ownsWheel) && each.scrollTop + each.clientHeight < each.scrollHeight - 1) return true;
			}
			return false;
		};
		/** With `scrollExpands` off, down: what is in it scrolls, and the sheet only opens once that is at its end. Up is as ever, for the content has always gone first that way. */
		const wheelInPlace = (event: WheelEvent, turn: WheelTurn) => {
			let scrolled = false;
			let anything = false;
			for (const each of scrollersAt(event.target)) {
				if (each.scrollTop + each.clientHeight < each.scrollHeight - 1) return;
				anything = true;
				scrolled ||= each.scrollTop > 0;
			}
			if (!sheet.cutOff || (anything && !scrolled) || turn === 'content') return;
			event.preventDefault();
			if (turn === 'step' || (turn === 'ask' && turns.claim())) onStep?.('up');
		};
		const wheel = (event: WheelEvent) => {
			stopCoasting();
			// Across, a zoom, or something in it has had it already.
			if (!event.deltaY || Math.abs(event.deltaY) < Math.abs(event.deltaX) || event.shiftKey || event.ctrlKey || event.defaultPrevented) return;
			if ((event.target as Element).closest(ownsDrags)) return;
			if (!sheet.steps) return;
			// Turned down it goes up, as what is in it would.
			const way = event.deltaY > 0 ? 'up' : 'down';
			const unit = event.deltaMode === WheelEvent.DOM_DELTA_LINE ? 16 : event.deltaMode === WheelEvent.DOM_DELTA_PAGE ? element.clientHeight : 1;
			const busy = sheet.moving || finger !== undefined || mouse?.dragging === true;
			let turn = turns.turn(event.timeStamp, event.deltaY * unit, busy, (way === 'down' || sheet.cutOff) && canStep?.(way) === true, way === 'up' && sheet.opening);
			if (!sheet.scrollExpands && way === 'up') return wheelInPlace(event, turn);
			if (turn === 'ask') {
				if (contentFirst(event)) return turns.leave();
				turn = turns.claim() ? 'step' : 'hold';
			}
			if (turn === 'content') return;
			event.preventDefault();
			if (turn === 'step') onStep?.(way);
		};

		const pressed = (event: PointerEvent) => mouseDown(event);
		element.addEventListener('pointerdown', pressed);
		element.addEventListener(keptPress, barDown);
		element.addEventListener('dragstart', noCarrying);
		element.addEventListener('touchstart', down, { passive: true });
		element.addEventListener('touchmove', moved, { passive: false });
		element.addEventListener('touchend', up);
		element.addEventListener('touchcancel', up);
		element.addEventListener('wheel', wheel, { passive: false });
		return () => {
			stopCoasting();
			element.removeEventListener('pointerdown', pressed);
			element.removeEventListener(keptPress, barDown);
			element.removeEventListener('dragstart', noCarrying);
			hearMouse(false);
			element.removeEventListener('touchstart', down);
			element.removeEventListener('touchmove', moved);
			element.removeEventListener('touchend', up);
			element.removeEventListener('touchcancel', up);
			element.removeEventListener('wheel', wheel);
		};
	};
}
