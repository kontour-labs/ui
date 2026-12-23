/** Whose a turn of the wheel is, as `WheelTurns` has it. */
export type WheelTurn =
	/** What is in the sheet scrolls. */
	| 'content'
	/** Nobody can say yet but whoever knows what is under the pointer: answer with `claim` or `leave`. */
	| 'ask'
	/** The sheet's, which stays where it is, and nothing scrolls. */
	| 'hold'
	/** The sheet goes on to its next place. */
	| 'step';

/** This long without a turn, and the next is a new gesture. */
const quiet = 150;
/** Further apart than this, turns are the notches of a wheel. A trackpad's are a frame apart. */
const notchGap = 40;
/** A notch slower than this after the last has nothing to do with it. */
const slowestNotch = 1000;
/** How far it is turned before the sheet moves. A Mac's slowest notch is less, and two of those will do. */
const enough = 30;
/** Less than this at once is a trackpad coming to a stop, or a finger resting on it. */
const few = 4;
/** How long the sheet has to itself once it has set off, for one that is there at once under reduced motion. */
const settling = 350;
/** Two of these are compared to tell a push from the tail of one. A tail loses a fifth or more from one to the next. */
const stretch = 120;
const shrunk = 0.95;

/**
 * Tells the turns of a wheel, or of two fingers on a trackpad, that move a sheet
 * from the ones that scroll what is in it.
 *
 * A trackpad says nothing of the fingers leaving it: it goes on sending turns,
 * each a little smaller, for a second or more. One flick would open a sheet, and
 * open it again, and then scroll its list. So a gesture that has moved the sheet
 * goes on being the sheet's until it is quiet, or until it is clearly being made
 * still: it has stopped shrinking, or its turns are as far apart as a wheel's
 * notches.
 *
 * It keeps no time of its own, so a test can give it any. Compose's is
 * `SheetTurns`, and `design/fixtures/sheet-wheel.json` is run by both.
 */
export class WheelTurns {
	#stage: 'asking' | 'resting' | 'content' = 'asking';
	/** Whether the sheet has had this gesture from what is in it. */
	#claimed = false;
	#way = 0;
	#last = -Infinity;
	#gap = Infinity;
	#travel = 0;
	#steppedAt = -Infinity;
	#run: { from: number; at: number; size: number }[] = [];

	/**
	 * A turn at `at` milliseconds, by `by` pixels, down being positive. `busy` is
	 * whether the sheet is on its way somewhere, and `canStep` whether it has
	 * anywhere to go that way.
	 */
	turn(at: number, by: number, busy: boolean, canStep: boolean): WheelTurn {
		const [way, size, gap, gapBefore] = [Math.sign(by), Math.abs(by), at - this.#last, this.#gap];
		if (gap > quiet || way !== this.#way) {
			// A wheel turned slowly is a gesture a notch, and it still adds up.
			if (this.#stage !== 'asking' || way !== this.#way || gap > slowestNotch) this.#travel = 0;
			this.#stage = 'asking';
			this.#claimed = false;
			this.#run = [];
		}
		this.#run = [...this.#run.filter((each) => each.at > at - 4 * stretch), { from: gap > quiet ? at - 1 : this.#last, at, size }];
		this.#way = way;
		this.#last = at;
		this.#gap = gap;

		if (this.#stage === 'content') return 'content';
		if (busy) {
			this.#stage = 'resting';
			return 'hold';
		}
		if (this.#stage === 'resting') {
			if (!this.#stillPushed(at, size, Math.min(gap, gapBefore))) return 'hold';
			this.#stage = 'asking';
			this.#travel = 0;
		}
		if (!canStep) {
			this.#stage = 'content';
			return 'content';
		}
		this.#travel += this.#travel > 0 && gap >= notchGap && size >= few ? enough : size;
		if (!this.#claimed) return 'ask';
		return this.#stepIfEnough() ? 'step' : 'hold';
	}

	/** The sheet's, after `ask`. Answers whether it goes on to its next place now. */
	claim(): boolean {
		this.#claimed = true;
		return this.#stepIfEnough();
	}
	/** What is in the sheet has it, after `ask`, until the gesture is over. */
	leave(): void {
		this.#stage = 'content';
	}

	#stepIfEnough(): boolean {
		if (this.#stage !== 'asking' || this.#travel < enough) return false;
		this.#stage = 'resting';
		this.#travel = 0;
		this.#steppedAt = this.#last;
		return true;
	}

	#stillPushed(at: number, size: number, gap: number): boolean {
		if (at - this.#steppedAt < settling || size < few) return false;
		// A slow page hears a tail this far apart too, but every one of it is less than the third before it.
		if (gap >= notchGap) return size >= (this.#run.at(-4)?.size ?? 0) * shrunk;
		if (this.#run[0]!.at > at - 2 * stretch) return false;
		// Each spread over the time since the one before, since a page that loses a few frames hears them all as one.
		const over = (from: number, to: number) =>
			this.#run.reduce((sum, each) => sum + (each.size * Math.max(0, Math.min(to, each.at) - Math.max(from, each.from))) / Math.max(1, each.at - each.from), 0);
		return over(at - stretch, at) >= over(at - 2 * stretch, at - stretch) * shrunk;
	}
}
