import type { Attachment } from 'svelte/attachments';
import { transformChange, wheelZoom, type Point } from './transform-change.ts';
import './transform-gesture.css';

/** Where a gesture is in its life: its first change, each one after that, and over, with no change of its own. */
export type GesturePhase = 'began' | 'changed' | 'ended';

/**
 * What made a gesture. `touch` is fingers on the screen. `trackpad` is a pinch or
 * a twist that Safari reports as one. `wheel` is a scroll: with Ctrl held, a mouse's
 * wheel, or a trackpad's pinch in every other browser, and without it one that pans,
 * where `scrollPans` asks for that. It has no end of its own, so
 * it ends once a short while passes without another.
 */
export type GestureDevice = 'touch' | 'trackpad' | 'wheel';

/**
 * One change in a pinch, a twist or a two-finger pan: the totals since it began,
 * so that something can be set from them, and the change since the last, so that
 * something can be moved by it.
 */
export interface TransformGestureValue {
	/** Where the gesture is in its life. */
	phase: GesturePhase;
	/** What made it. */
	device: GestureDevice;
	/** The scale since it began: 1 for none, 2 for twice the size. */
	magnification: number;
	/** The turn since it began, in degrees, clockwise positive. */
	rotation: number;
	/** How far it has moved since it began, in pixels: two fingers moving together on a screen or in a trackpad's pinch, or a scroll with `scrollPans`. */
	translation: { x: number; y: number };
	/** Where it is centred, in the element's own pixels: the fingers' middle, or the pointer. */
	anchor: { x: number; y: number };
	/** The scale since the last report: multiply by it. */
	magnificationChange: number;
	/** The turn since the last report, in degrees: add it. */
	rotationChange: number;
	/** The move since the last report, in pixels: add it. */
	translationChange: { x: number; y: number };
}

export interface MagnifyGestureOptions {
	/** Each change, from the first. */
	onChanged: (value: TransformGestureValue) => void;
	/** The gesture is over, with its totals. */
	onEnded?: (value: TransformGestureValue) => void;
	/** Reports no gesture, and takes none from what is under it. */
	disabled?: boolean;
}

export interface TransformGestureOptions extends MagnifyGestureOptions {
	/** Whether a pinch scales. A gesture made only of what is switched off is left to what is under it. */
	magnifies?: boolean;
	/** Whether a twist turns. */
	rotates?: boolean;
	/** Whether two fingers moving together move, on a touchscreen. For a trackpad's, turn `scrollPans` on as well. */
	pans?: boolean;
	/**
	 * Whether a scroll with no Ctrl held moves too, where `pans` does: a trackpad's
	 * two fingers, which a browser doesn't tell from a wheel, and so a mouse's wheel
	 * as well. For a map or a canvas that has the whole window. A page that scrolls
	 * past this would stop here instead. A list inside it still scrolls first.
	 */
	scrollPans?: boolean;
}

/** How far two fingers go before it is a gesture, in pixels: Compose's own for a touch. */
const slop = 18;
/** How long a wheel is quiet before its gesture is over. */
const wheelEnds = 250;

type Kind = 'zoom' | 'turn' | 'pan';

/** Safari's own event, which TypeScript has no name for. */
interface SafariGesture extends UIEvent {
	scale: number;
	rotation: number;
	clientX: number;
	clientY: number;
}

/** One element's gesture: its totals, and whom it tells. */
class Tracker {
	device: GestureDevice | undefined;
	#totals = { magnification: 1, rotation: 0, translation: { x: 0, y: 0 }, anchor: { x: 0, y: 0 } };
	readonly #element: HTMLElement;
	readonly #kinds: Record<Kind, boolean>;
	readonly #tell: Pick<TransformGestureOptions, 'onChanged' | 'onEnded'>;

	constructor(element: HTMLElement, kinds: Record<Kind, boolean>, tell: Pick<TransformGestureOptions, 'onChanged' | 'onEnded'>) {
		this.#element = element;
		this.#kinds = kinds;
		this.#tell = tell;
	}

	takes(kind: Kind): boolean {
		return this.#kinds[kind];
	}

	/** A change, with what is switched off taken out of it. The first begins the gesture. */
	move(device: GestureDevice, at: Point, zoom: number, turn = 0, pan: Point = { x: 0, y: 0 }) {
		const box = this.#element.getBoundingClientRect();
		// In its own pixels, whatever it is scaled by.
		const scale = box.width / this.#element.offsetWidth || 1;
		const magnificationChange = this.takes('zoom') ? zoom : 1;
		const rotationChange = this.takes('turn') ? turn : 0;
		const translationChange = this.takes('pan') ? { x: pan.x / scale, y: pan.y / scale } : { x: 0, y: 0 };
		const began = !this.device;
		const { magnification, rotation, translation } = began ? { magnification: 1, rotation: 0, translation: { x: 0, y: 0 } } : this.#totals;
		this.device = device;
		this.#totals = {
			magnification: magnification * magnificationChange,
			rotation: rotation + rotationChange,
			translation: { x: translation.x + translationChange.x, y: translation.y + translationChange.y },
			anchor: { x: (at.x - box.left) / scale, y: (at.y - box.top) / scale },
		};
		this.#tell.onChanged({ phase: began ? 'began' : 'changed', device, ...this.#totals, magnificationChange, rotationChange, translationChange });
	}

	end() {
		const { device } = this;
		if (!device) return;
		this.device = undefined;
		this.#tell.onEnded?.({
			phase: 'ended',
			device,
			...this.#totals,
			magnificationChange: 1,
			rotationChange: 0,
			translationChange: { x: 0, y: 0 },
		});
	}
}

const trackers = new WeakMap<Element, Tracker>();

/** The gestures round `from`, the innermost first. */
function* round(from: EventTarget | null): Generator<[Element, Tracker]> {
	for (let element = from instanceof Element ? from : null; element; element = element.parentElement) {
		const tracker = trackers.get(element);
		if (tracker) yield [element, tracker];
	}
}

/** Whether something between what a wheel was turned over and `element` has any further to scroll that way. */
function scrollsInside({ target, deltaX, deltaY }: WheelEvent, element: HTMLElement): boolean {
	const more = (by: number, at: number, most: number) => (by < 0 ? at > 0.5 : by > 0 && at < most - 0.5);
	for (let each = target instanceof Element ? target : null; each && each !== element; each = each.parentElement) {
		const { overflowX, overflowY, direction } = getComputedStyle(each);
		const across = each.scrollWidth - each.clientWidth;
		if (/auto|scroll/.test(overflowY) && more(deltaY, each.scrollTop, each.scrollHeight - each.clientHeight)) return true;
		// Right to left, it counts down from 0.
		if (/auto|scroll/.test(overflowX) && more(deltaX, each.scrollLeft + (direction === 'rtl' ? across : 0), across)) return true;
	}
	return false;
}

/**
 * A pinch, a twist and a two-finger pan, from a touchscreen or a trackpad:
 * SwiftUI's `MagnifyGesture` and `RotateGesture` together.
 *
 * ```svelte
 * <div class="frame" {@attach transformGesture({ onChanged: (change) => (scale *= change.magnificationChange) })}>
 *   <div style:scale>…</div>
 * </div>
 * ```
 *
 * **On the frame, not on what it moves**: the anchor and the pan are in the
 * element's own pixels, and would move with it.
 *
 * **Two fingers on a trackpad are a scroll, and `scrollPans` is what makes that move
 * things.** No browser says that a scroll came from fingers and not from a wheel, so
 * `pans` alone is a touchscreen's: with a trackpad it does nothing but for what moves
 * in the middle of a pinch or a twist. Off, a scroll goes on past to the page.
 *
 * One finger is left to whatever is under it. Of two of these one inside the other,
 * the inner takes what it answers. A pinch takes two fingers
 * and a steady hand, so give zoom a pair of buttons too.
 */
export function transformGesture({
	onChanged,
	onEnded,
	disabled = false,
	magnifies = true,
	rotates = true,
	pans = true,
	scrollPans = false,
}: TransformGestureOptions): Attachment<HTMLElement> {
	return (element) => {
		if (disabled) return;
		const tracker = new Tracker(element, { zoom: magnifies, turn: rotates, pan: pans }, { onChanged, onEnded });
		trackers.set(element, tracker);
		element.setAttribute('data-k-transforms', tracker.takes('zoom') ? 'zoom' : '');

		// Touch events and not pointer events: one has every finger in it, so that a
		// pinch is one change and not two, and it is what keeps a list under two
		// fingers from scrolling. Its fingers also go on being heard in Safari.
		let fingers = new Map<number, Point>();
		let gone: Record<Kind, number> = { zoom: 0, turn: 0, pan: 0 };
		const down = (event: TouchEvent) =>
			new Map([...event.touches].filter((it) => element.contains(it.target as Node)).map((it) => [it.identifier, { x: it.clientX, y: it.clientY }]));

		/** Whether this is the one to begin, and not one inside it or one that is at it already. */
		const mine = (event: TouchEvent): boolean => {
			const most = (Object.keys(gone) as Kind[]).reduce((a, b) => (gone[b] > gone[a] ? b : a));
			const on = [...event.touches].map((it) => it.target as Node).filter((it) => element.contains(it));
			const every = [...round(event.target)].filter(([it]) => on.every((node) => it.contains(node)));
			if (every.some(([, it]) => it.device)) return false;
			// Mostly a twist isn't the pinch-only one's, for what a twist has of a pinch in it.
			const taker = every.find(([, it]) => it.takes(most))?.[1];
			return !taker || taker === tracker;
		};
		const touched = (event: TouchEvent) => {
			const now = down(event);
			if (now.size < 2) {
				if (tracker.device === 'touch') tracker.end();
				gone = { zoom: 0, turn: 0, pan: 0 };
			}
			// Whoever has arrived or left moves the middle, which isn't a pan.
			fingers = now;
		};
		const moved = (event: TouchEvent) => {
			const now = down(event);
			const before = fingers;
			fingers = now;
			if (now.size < 2) return;
			// From the first of it, or the page begins to scroll and won't be stopped.
			if (event.cancelable && (tracker.device === 'touch' || tracker.takes('pan'))) event.preventDefault();
			const same = [...now.keys()].filter((it) => before.has(it));
			if (same.length < 2 || (tracker.device && tracker.device !== 'touch')) return;
			const { zoom, turn, pan, middle, span } = transformChange(
				same.map((it) => before.get(it)!),
				same.map((it) => now.get(it)!),
			);
			// Two fingers on two things in here are two events, and the second has nothing new.
			if (zoom === 1 && turn === 0 && !pan.x && !pan.y) return;
			if (!tracker.device) {
				gone.zoom += Math.abs(1 - zoom) * span;
				gone.turn += ((Math.abs(turn) * Math.PI) / 180) * span;
				gone.pan += Math.hypot(pan.x, pan.y);
				const total = (Object.keys(gone) as Kind[]).reduce((sum, kind) => sum + (tracker.takes(kind) ? gone[kind] : 0), 0);
				if (total < slop || !mine(event)) return;
			}
			tracker.move('touch', middle, zoom, turn, pan);
		};

		let quiet: ReturnType<typeof setTimeout> | undefined;
		/** Safari's pinch has begun and not ended. */
		let pinching = false;
		/** How far a scroll moves what is here: scrolled down, it goes up, as a page does. */
		const panned = ({ deltaX, deltaY, deltaMode }: WheelEvent): Point => {
			const unit = deltaMode === WheelEvent.DOM_DELTA_LINE ? 16 : deltaMode === WheelEvent.DOM_DELTA_PAGE ? element.clientHeight : 1;
			return { x: -deltaX * unit, y: -deltaY * unit };
		};
		const wheeled = (event: WheelEvent) => {
			// In the middle of Safari's pinch or twist it is the same two fingers, moving together as
			// they do it, so it is that gesture's as it would be on a screen, `scrollPans` or not.
			if (tracker.device === 'trackpad' && !event.ctrlKey && tracker.takes('pan') && !event.defaultPrevented) {
				event.preventDefault();
				tracker.move('trackpad', { x: event.clientX, y: event.clientY }, 1, 0, panned(event));
				return;
			}
			const zooms = event.ctrlKey && event.deltaY !== 0 && tracker.takes('zoom');
			const goes = scrollPans && !event.ctrlKey && (event.deltaX !== 0 || event.deltaY !== 0) && tracker.takes('pan') && (tracker.device === 'wheel' || !scrollsInside(event, element));
			if (!(zooms || goes) || event.defaultPrevented) {
				if (tracker.device === 'wheel') tracker.end();
				return;
			}
			event.preventDefault();
			if (pinching || (tracker.device && tracker.device !== 'wheel')) return;
			const at = { x: event.clientX, y: event.clientY };
			if (zooms) tracker.move('wheel', at, wheelZoom(event.deltaY, event.deltaMode));
			else tracker.move('wheel', at, 1, 0, panned(event));
			clearTimeout(quiet);
			quiet = setTimeout(() => {
				if (tracker.device === 'wheel') tracker.end();
			}, wheelEnds);
		};

		// Safari's own, for a trackpad. An iPhone has them for fingers too, whose touches have been heard.
		let glass = 0;
		let last = { scale: 1, rotation: 0, x: 0, y: 0 };
		const touching = (event: TouchEvent) => (glass = event.touches.length);
		const begun = (event: Event) => {
			if (glass >= 2 || !(tracker.takes('zoom') || tracker.takes('turn'))) return;
			// From its start, or it is the page that zooms.
			event.preventDefault();
			if (tracker.device === 'wheel') tracker.end();
			pinching = true;
			last = { scale: 1, rotation: 0, x: (event as SafariGesture).clientX, y: (event as SafariGesture).clientY };
		};
		const pinched = (event: Event) => {
			if (!pinching) return;
			const { scale, rotation, clientX, clientY } = event as SafariGesture;
			// Its totals since it began, of which a change is what has come since the last.
			const [zoom, turn] = [scale > 0 && last.scale > 0 ? scale / last.scale : 1, rotation - last.rotation];
			// Where it is, too, should its middle move.
			const pan = { x: clientX - last.x, y: clientY - last.y };
			last = { scale, rotation, x: clientX, y: clientY };
			event.preventDefault();
			if (zoom === 1 && turn === 0 && !pan.x && !pan.y) return;
			const takes = (it: Tracker) => (zoom !== 1 && it.takes('zoom')) || (turn !== 0 && it.takes('turn'));
			const every = [...round(event.target)].map(([, it]) => it);
			const taker = every.find((it) => it.device === 'trackpad') ?? every.find(takes);
			if (taker === tracker) tracker.move('trackpad', { x: clientX, y: clientY }, zoom, turn, pan);
		};
		const over = (event: Event) => {
			if (!pinching) return;
			pinching = false;
			event.preventDefault();
			if (tracker.device === 'trackpad') tracker.end();
		};

		const heard = new AbortController();
		const { signal } = heard;
		element.addEventListener('touchstart', touched, { passive: true, signal });
		element.addEventListener('touchend', touched, { signal });
		element.addEventListener('touchcancel', touched, { signal });
		element.addEventListener('touchmove', moved, { passive: false, signal });
		element.addEventListener('wheel', wheeled, { passive: false, signal });
		if ('GestureEvent' in window) {
			for (const type of ['touchstart', 'touchend', 'touchcancel'] as const) window.addEventListener(type, touching, { capture: true, passive: true, signal });
			element.addEventListener('gesturestart', begun, { signal });
			element.addEventListener('gesturechange', pinched, { signal });
			element.addEventListener('gestureend', over, { signal });
		}
		return () => {
			heard.abort();
			clearTimeout(quiet);
			trackers.delete(element);
			element.removeAttribute('data-k-transforms');
			tracker.end();
		};
	};
}

/** A pinch alone: `transformGesture` with nothing but its scale. A twist or a two-finger pan is left to what is under it. */
export function magnifyGesture({ onChanged, onEnded, disabled = false }: MagnifyGestureOptions): Attachment<HTMLElement> {
	return transformGesture({ onChanged, onEnded, disabled, rotates: false, pans: false });
}

/**
 * A twist alone: `transformGesture` with nothing but its turn. Only Safari says
 * when a trackpad is twisted, so in other browsers it takes a touchscreen.
 */
export function rotateGesture({ onChanged, onEnded, disabled = false }: MagnifyGestureOptions): Attachment<HTMLElement> {
	return transformGesture({ onChanged, onEnded, disabled, magnifies: false, pans: false });
}
