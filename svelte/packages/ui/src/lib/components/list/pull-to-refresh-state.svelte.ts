export interface PullToRefreshStateOptions {
	/** How far the content comes down before letting go refreshes, in pixels. */
	threshold?: number;
}

/** What each pixel of a finger is worth past the threshold, on the way out. */
const resistance = 0.4;
/** How far back over the line a finger comes to undo it, as a share of the threshold. */
const slack = 0.1;

let inside: (state: PullToRefreshState) => number;

/**
 * How far a `PullToRefresh` has been pulled, for an app that draws its own
 * indicator, or pulls it with something other than a finger.
 */
export class PullToRefreshState {
	readonly #threshold: number;
	#offset = $state(0);
	#willRefresh = $state(false);

	constructor({ threshold = 80 }: PullToRefreshStateOptions = {}) {
		this.#threshold = threshold;
	}

	/** How far it is pulled, where 1 is far enough. It goes past 1. */
	get progress(): number {
		return this.#threshold <= 0 ? 0 : this.#offset / this.#threshold;
	}
	/** Whether letting go now refreshes. It takes a little to undo, so that a finger resting on the line doesn't flicker. */
	get willRefresh(): boolean {
		return this.#willRefresh;
	}

	/**
	 * Pulls it by this many pixels, down being more, and answers how many of them it went.
	 *
	 * @param delta How far to pull, in pixels. Negative lets it back up.
	 */
	drag(delta: number): number {
		const before = this.#offset;
		// Stiffer on the way out alone, or a finger would go nowhere for a while on its way back.
		this.#offset = Math.max(0, before + (delta > 0 && before > this.#threshold ? delta * resistance : delta));
		this.#willRefresh = this.progress >= (this.#willRefresh ? 1 - slack : 1);
		return this.#offset - before;
	}

	/** Lets go of it, and answers whether that refreshes. */
	release(): boolean {
		const refreshes = this.#willRefresh;
		this.#offset = 0;
		this.#willRefresh = false;
		return refreshes;
	}

	static {
		inside = (state) => state.#offset;
	}
}

/** The same in pixels, for what draws it. */
export const pullOffset = (state: PullToRefreshState): number => inside(state);
