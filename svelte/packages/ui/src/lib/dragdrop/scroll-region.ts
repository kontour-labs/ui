import { enclosingScroller } from '../foundation/scroller.ts';
import { edgeDepth, scrollStep, within, type Box, type Point } from './drag-maths.ts';

/** Which way a list runs, or something scrolls. */
export type DragOrientation = 'vertical' | 'horizontal';

/** Something that scrolls as a drag comes near one of its ends. */
export class ScrollRegion {
	readonly #element: HTMLElement;
	readonly #orientation: () => DragOrientation;
	/** Whether the drag has been clear of the ends: a thing picked up beside one isn't asking for the list to run away. */
	#armed = false;
	#enteredAt: number | undefined;
	/** Less than a pixel, which some browsers can't scroll by. */
	#owed = 0;
	/** As far as it may scroll, where what is dragged would itself make more to scroll to. */
	limit = Infinity;

	constructor(element: HTMLElement, orientation: () => DragOrientation) {
		this.#element = element;
		this.#orientation = orientation;
	}

	/** What scrolls: the element, or what it is in, where it doesn't itself. */
	get scroller(): HTMLElement {
		const style = getComputedStyle(this.#element);
		if (/auto|scroll/.test(this.#orientation() === 'vertical' ? style.overflowY : style.overflowX)) return this.#element;
		return enclosingScroller(this.#element) ?? document.documentElement;
	}

	box(scroller: HTMLElement = this.scroller): Box {
		return scroller === document.documentElement ? { left: 0, top: 0, right: window.innerWidth, bottom: window.innerHeight } : scroller.getBoundingClientRect();
	}

	reset(): void {
		this.#armed = false;
		this.#enteredAt = undefined;
		this.#owed = 0;
	}

	/** Whether the drag is where this would scroll. One clear of the ends arms it. */
	wants(at: Point): boolean {
		const box = this.box();
		const inside = within(box, at);
		const depth = inside ? this.#depth(box, at) : 0;
		if (inside && depth === 0) this.#armed = true;
		if (depth === 0) this.#enteredAt = undefined;
		return depth !== 0 && this.#armed;
	}

	/** Scrolls for a frame of so many milliseconds. Says whether there was anywhere to go. */
	scroll(at: Point, now: number, frame: number): boolean {
		if (!this.wants(at)) return false;
		const scroller = this.scroller;
		const vertical = this.#orientation() === 'vertical';
		this.#enteredAt ??= now;
		this.#owed += scrollStep(this.#depth(this.box(scroller), at), now - this.#enteredAt, frame);
		const step = Math.trunc(this.#owed);
		if (step === 0) return true;
		this.#owed -= step;
		const where = () => (vertical ? scroller.scrollTop : scroller.scrollLeft);
		const before = where();
		const by = step > 0 ? Math.min(step, Math.max(0, this.limit - before)) : step;
		scroller.scrollBy({ [vertical ? 'top' : 'left']: by, behavior: 'instant' });
		return where() !== before;
	}

	#depth(box: Box, { x, y }: Point): number {
		return this.#orientation() === 'vertical' ? edgeDepth(y, box.top, box.bottom) : edgeDepth(x, box.left, box.right);
	}
}

/** Scrolls whatever wants to for as long as it does, a frame at a time. `moved` hears of each. */
export class EdgeScroll {
	readonly #scroll: (now: number, frame: number) => boolean;
	readonly #moved: () => void;
	#frame: number | undefined;
	#last: number | undefined;

	constructor(scroll: (now: number, frame: number) => boolean, moved: () => void) {
		this.#scroll = scroll;
		this.#moved = moved;
	}

	/** Goes on until nothing moves. Call it again as the pointer does. */
	start(): void {
		this.#frame ??= requestAnimationFrame(this.#step);
	}
	stop(): void {
		if (this.#frame !== undefined) cancelAnimationFrame(this.#frame);
		this.#frame = undefined;
		this.#last = undefined;
	}

	readonly #step = (now: number): void => {
		this.#frame = undefined;
		const since = this.#last === undefined ? 0 : Math.min(50, now - this.#last);
		this.#last = now;
		if (!this.#scroll(now, since)) return this.stop();
		this.#frame = requestAnimationFrame(this.#step);
		this.#moved();
	};
}
