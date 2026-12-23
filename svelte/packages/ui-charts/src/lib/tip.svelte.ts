import { byTouch, hoverDelay, touchDuration } from '@kontour-labs/ui/internal';

const nothing = Symbol('nothing');

/**
 * Whether a chart's tooltip is out. A mouse has to rest first, as over anything
 * with a tooltip. A finger's goes a while after it lifts, and any goes when the
 * chart moves under it, until something is chosen again.
 */
export class ChartTip {
	#awayFrom = $state.raw<unknown>(nothing);
	#resting = $state(false);
	/** How many times it has been asked for, each of which starts its time again. */
	#asked = $state(0);
	/** Whether a finger is down on the chart, choosing. */
	held = $state(false);
	#timer: ReturnType<typeof setTimeout> | undefined;

	shownFor(chosen: unknown): boolean {
		return chosen !== undefined && chosen !== this.#awayFrom && !this.#resting;
	}

	/** Until something else is chosen, or the same again. */
	putAway(chosen: unknown): void {
		this.#awayFrom = chosen;
	}

	bringBack(): void {
		this.#awayFrom = nothing;
		this.#asked++;
	}

	/** A mouse has arrived, and has to rest before it shows. */
	rest(): void {
		if (this.#resting) return;
		this.#resting = true;
		this.#timer = setTimeout(() => (this.#resting = false), hoverDelay);
	}

	wake(): void {
		clearTimeout(this.#timer);
		this.#resting = false;
	}

	/** For an effect: times out what a finger chose, counted from when it lifts. */
	timeOut(chosen: unknown): (() => void) | undefined {
		void this.#asked;
		if (chosen === undefined || this.held || !byTouch()) return;
		const going = setTimeout(() => this.putAway(chosen), touchDuration);
		return () => clearTimeout(going);
	}

	/** For an effect: goes when what it is about moves, by a scroll or anything that comes with one. */
	followed(element: HTMLElement, chosen: unknown): () => void {
		const { left, top } = element.getBoundingClientRect();
		const moved = () => {
			const now = element.getBoundingClientRect();
			// Past a pixel's rounding.
			if (Math.hypot(now.left - left, now.top - top) > 2) this.putAway(chosen);
		};
		window.addEventListener('scroll', moved, { capture: true, passive: true });
		return () => window.removeEventListener('scroll', moved, { capture: true });
	}
}
