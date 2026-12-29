import { dragSlop, swallowClick } from '../components/selection/drag.ts';
import { longPress } from '../interaction/pressable.ts';
import type { Point } from './drag-maths.ts';
import './carried.css';

/**
 * What starts a drag. `auto` is at once with a mouse, and by holding still with a
 * finger, which otherwise scrolls. `immediate` never waits, and `longPress` always
 * does.
 */
export type DragStart = 'auto' | 'immediate' | 'longPress';

/** How far a finger may wander while it is holding, in pixels. Further than for a menu: it is about to move anyway. */
const wander = 24;

export interface PickUpOptions {
	start: () => DragStart;
	/** Whether what was pressed can be picked up. Asked as it is pressed, and again as it is taken. */
	takes: () => boolean;
	/** What in it is only pressed, as a selector. */
	ignores?: string;
	/** Only a mouse that sets off up or down is a drag: sideways is for what is in the row. */
	upAndDown?: boolean;
	/** It has been picked up, from where it was pressed. `held` is whether it was by holding still. */
	onPickUp: (from: Point, held: boolean) => void;
	onCarry: (at: Point) => void;
	/** Let go, or, where it wasn't `lifted`, taken away by the browser. */
	onEnd: (lifted: boolean) => void;
}

/** Presses that something inside has already spoken for. */
const taken = new WeakSet<Event>();
/** And those of them that are carried as soon as they move. */
const atOnce = new WeakSet<Event>();

/** Whether a press is something's to carry as soon as it moves, for what is round it and is dragged as well, as a sheet is. */
export const carriesAtOnce = (press: Event): boolean => atOnce.has(press);
/** Whether anything is being carried. */
export const isCarrying = (): boolean => document.documentElement.hasAttribute('data-k-dragging');

/** What has a drag of its own, or words to select. */
const itsOwn = 'input, textarea, select, [contenteditable]:not([contenteditable="false"]), [role="slider"]';

/**
 * Says on an element how it is picked up, and nothing where it can't be. What is
 * swiped inside one that is held lets a finger wander first.
 */
export function marksPickUp(element: HTMLElement, start: DragStart | undefined): void {
	if (start) element.setAttribute('data-k-carries', start === 'immediate' ? 'immediate' : 'held');
	else element.removeAttribute('data-k-carries');
	element.toggleAttribute('data-k-picks-up', start !== undefined && start !== 'immediate');
}

/**
 * Hears an element being picked up and carried, by a mouse, a pen or a finger.
 *
 * With pointer events, and not HTML's own drag and drop, which has no touch, no
 * say in the picture and no springs. The window hears the rest of a drag, because
 * the element may be moved about in the page while it is carried.
 */
export function pickUps(element: HTMLElement, options: PickUpOptions): () => void {
	let pointer: number | undefined;
	let kind = 'mouse';
	let carrying = false;
	let from: Point = { x: 0, y: 0 };
	let waiting: ReturnType<typeof setTimeout> | undefined;

	const immediate = () => options.start() === 'immediate' || (options.start() === 'auto' && kind === 'mouse');
	const pickUp = (held: boolean) => {
		if (!options.takes()) return finish();
		carrying = true;
		// On the document, which nothing takes out of the page. It keeps the mouse from
		// pointing at what it passes over, and has the cursor for all of it.
		const root = document.documentElement;
		if (kind === 'mouse' && pointer !== undefined) {
			try {
				root.setPointerCapture(pointer);
			} catch {
				// Let go of already.
			}
		}
		root.setAttribute('data-k-dragging', '');
		getSelection()?.removeAllRanges();
		options.onPickUp(from, held);
	};

	const down = (event: PointerEvent) => {
		if (pointer !== undefined || event.button !== 0 || !event.isPrimary || taken.has(event) || !options.takes()) return;
		const own = event.target instanceof Element ? event.target.closest(options.ignores ? `${itsOwn}, ${options.ignores}` : itsOwn) : null;
		if (own && element.contains(own)) return;
		taken.add(event);
		pointer = event.pointerId;
		kind = event.pointerType;
		from = { x: event.clientX, y: event.clientY };
		window.addEventListener('pointermove', moved);
		window.addEventListener('pointerup', up);
		window.addEventListener('pointercancel', up);
		window.addEventListener('selectstart', selected, { capture: true });
		if (immediate()) atOnce.add(event);
		else waiting = setTimeout(() => pickUp(true), longPress);
	};
	const moved = (event: PointerEvent) => {
		if (event.pointerId !== pointer) return;
		const at = { x: event.clientX, y: event.clientY };
		if (!carrying) {
			const [dx, dy] = [Math.abs(at.x - from.x), Math.abs(at.y - from.y)];
			// Something in it that is dragged as well got there first, a row that is swiped.
			if (element.querySelector('[data-k-dragging]')) return finish();
			if (!immediate()) {
				if (Math.hypot(dx, dy) >= wander) finish();
				return;
			}
			if (Math.hypot(dx, dy) < dragSlop) return;
			if (options.upAndDown && dy < dx) return finish();
			pickUp(false);
			if (!carrying) return;
		}
		options.onCarry(at);
	};
	const up = (event: PointerEvent) => {
		if (event.pointerId !== pointer) return;
		const carried = carrying;
		finish();
		if (!carried) return;
		swallowClick();
		options.onEnd(event.type === 'pointerup');
	};
	const finish = () => {
		clearTimeout(waiting);
		if (carrying) document.documentElement.removeAttribute('data-k-dragging');
		pointer = undefined;
		carrying = false;
		window.removeEventListener('pointermove', moved);
		window.removeEventListener('pointerup', up);
		window.removeEventListener('pointercancel', up);
		window.removeEventListener('selectstart', selected, { capture: true });
	};

	// Safari selects the words that are dragged over, whatever the drag began on.
	const selected = (event: Event) => event.preventDefault();
	// A finger that has picked something up isn't scrolling. This has to be there
	// before the finger comes down, or Safari doesn't wait to be told.
	const touchMoved = (event: TouchEvent) => {
		if (carrying && event.cancelable) event.preventDefault();
	};
	// A link or a picture would be taken away by the browser's own drag.
	const dragged = (event: DragEvent) => {
		if (pointer !== undefined) event.preventDefault();
	};
	// Android opens its menu on a hold.
	const menu = (event: MouseEvent) => {
		if (pointer !== undefined && kind !== 'mouse') event.preventDefault();
	};

	element.addEventListener('pointerdown', down);
	element.addEventListener('touchmove', touchMoved, { passive: false });
	element.addEventListener('dragstart', dragged);
	element.addEventListener('contextmenu', menu);
	return () => {
		element.removeEventListener('pointerdown', down);
		element.removeEventListener('touchmove', touchMoved);
		element.removeEventListener('dragstart', dragged);
		element.removeEventListener('contextmenu', menu);
		const carried = carrying;
		finish();
		if (carried) options.onEnd(false);
	};
}
