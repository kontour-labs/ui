import { clamp } from '../../interaction/clamp.ts';
import { pageWithin } from './carousel.ts';

export interface CarouselStateOptions {
	/** How many pages there are. A function, so that it is asked again as pages load in or are taken away. */
	pageCount: () => number;
}

/** What draws the pages, which is what can move them. */
export interface CarouselMover {
	/** Puts it there, for whoever is holding it: the finger on a strip of thumbnails. */
	hold(position: number): void;
	turnTo(page: number, seen: boolean): Promise<void>;
	/** The page it is on its way to, if it is. */
	readonly aim: number | undefined;
}

export interface InnerCarousel {
	mover: CarouselMover | undefined;
	/** Where it is, as whatever moves it says. */
	position: number;
	/** The page it is going to, or is on. */
	readonly heading: number;
	hold(position: number): void;
}

let inside: (state: CarouselState) => InnerCarousel;

/**
 * Which page a `Carousel` is on, and how to get to another one. A
 * `PageIndicator` and a `ThumbnailStrip` take the same one.
 *
 * ```svelte
 * const carousel = new CarouselState({ pageCount: () => photos.length });
 * ```
 */
export class CarouselState {
	#count: () => number;
	#position = $state(0);
	#mover: CarouselMover | undefined;
	#inner: InnerCarousel;

	constructor(options: CarouselStateOptions) {
		this.#count = options.pageCount;
		const state = this;
		this.#inner = {
			get mover() {
				return state.#mover;
			},
			set mover(mover) {
				state.#mover = mover;
			},
			get position() {
				return state.pagePosition;
			},
			set position(position) {
				state.#position = position;
			},
			get heading() {
				return pageWithin(state.#mover?.aim ?? state.currentPage, state.pageCount);
			},
			hold(position) {
				if (state.#mover) state.#mover.hold(position);
				else state.#position = position;
			},
		};
	}

	static {
		inside = (state) => state.#inner;
	}

	/** How many pages there are. */
	get pageCount(): number {
		const count = this.#count();
		if (!(count >= 0)) {
			throw new Error(
				`CarouselState's pageCount returned ${count}. A page count can't be negative. ` +
					'This is usually a subtraction from a list that has not loaded yet.',
			);
		}
		return count;
	}

	/** The page it rests on, or the one a drag is nearest to, from 0. For whatever has to name a page. */
	get currentPage(): number {
		return Math.round(this.pagePosition);
	}

	/** Where it is between pages: `2.5` is halfway from the third to the fourth. For whatever draws the way there. */
	get pagePosition(): number {
		return clamp(this.#position, 0, Math.max(0, this.pageCount - 1));
	}

	/**
	 * Goes to a page at once, or to the nearest there is.
	 *
	 * @param page The page to go to, from 0.
	 */
	scrollToPage(page: number): Promise<void> {
		return this.#go(page, false);
	}

	/**
	 * Slides to a page, as a dot or an arrow does, and answers when it is there or
	 * something else has taken it. At once under reduced motion.
	 *
	 * @param page The page to go to, from 0.
	 */
	animateScrollToPage(page: number): Promise<void> {
		return this.#go(page, true);
	}

	async #go(page: number, seen: boolean) {
		const to = pageWithin(Math.round(page), this.pageCount);
		if (this.#mover) await this.#mover.turnTo(to, seen);
		else this.#position = to;
	}
}

/** The part of a state that the components sharing it have between them. */
export const innerCarousel = (state: CarouselState): InnerCarousel => inside(state);
