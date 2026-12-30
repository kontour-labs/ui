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
/** A push has eased off when it is down to this much of its most, and another has begun when it is this many times its least again. A hand's own wavering is less than either, and so is what a push loses while the page is busy moving the sheet. */
const eased = 0.4;
const grown = 2;

/**
 * Tells the turns of a wheel, or of two fingers on a trackpad, that move a sheet
 * from the ones that scroll what is in it.
 *
 * A trackpad says nothing of the fingers leaving it: it goes on sending turns,
 * each a little smaller, for a second or more. One flick would open a sheet, and
 * open it again, and then scroll its list. So a gesture that has moved the sheet
 * goes on being the sheet's until it is quiet, or until there is clearly another
 * in it: it has eased off and grown again, or its turns are a wheel's notches,
 * far apart or all of one size.
 *
 * One push is one place, however long it lasts, and doesn't go on into the list.
 * Until 0.6.3 it went on for as long as it was made, so that a scroll of a little
 * under half a second went one place, and one of a little more went two.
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
	/** Whether this gesture has moved the sheet, and the most and the least it has been since. */
	#stepped = false;
	#most = 0;
	#least = Infinity;
	#run: { from: number; at: number; size: number }[] = [];

	/**
	 * A turn at `at` milliseconds, by `by` pixels, down being positive. `busy` is
	 * whether the sheet is on its way somewhere, and `canStep` whether it has
	 * anywhere to go that way. `landing` is whether it is on its way to its top as
	 * this goes down the content: another gesture made then is the content's, which
	 * is all there is left for it to be. It was swallowed until the sheet had
	 * settled, the spring's slow tail and all.
	 */
	turn(at: number, by: number, busy: boolean, canStep: boolean, landing = false): WheelTurn {
		const [way, size, gap, gapBefore] = [Math.sign(by), Math.abs(by), at - this.#last, this.#gap];
		const another = gap > quiet || way !== this.#way;
		if (another) {
			// A wheel turned slowly is a gesture a notch, and it still adds up.
			if (this.#stage !== 'asking' || way !== this.#way || gap > slowestNotch) this.#travel = 0;
			this.#stage = 'asking';
			this.#claimed = false;
			this.#stepped = false;
			this.#run = [];
		}
		this.#run = [...this.#run.filter((each) => each.at > at - 4 * stretch), { from: gap > quiet ? at - 1 : this.#last, at, size }];
		this.#way = way;
		this.#last = at;
		this.#gap = gap;

		if (this.#stage === 'content') return 'content';
		if (this.#stepped) this.#measure(at);
		if (landing && (another || (size >= few && this.#pushedAgain(at)))) {
			this.#stage = 'content';
			return 'content';
		}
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
		this.#stepped = true;
		[this.#most, this.#least] = [0, Infinity];
		return true;
	}

	#stillPushed(at: number, size: number, gap: number): boolean {
		if (at - this.#steppedAt < settling || size < few) return false;
		// A slow page hears a tail this far apart too, but every one of it is less than the third before it.
		// And a push, whose turns are smaller than any notch, isn't one for being heard late.
		if (gap >= notchGap && (size >= enough || !this.#stepped)) return size >= (this.#run.at(-4)?.size ?? 0) * shrunk;
		if (this.#run[0]!.at > at - 2 * stretch) return false;
		const now = this.#over(at - stretch, at);
		// A wheel spun fast sends the same notch over and over, which no hand does.
		const spun = size >= enough && this.#run.every((each) => each.size === size);
		if (this.#stepped && !spun && now < this.#least * grown) return false;
		return now >= this.#over(at - 2 * stretch, at - stretch) * shrunk;
	}

	/** Whether it has eased off since it moved the sheet, and clearly grown again. */
	#pushedAgain(at: number): boolean {
		const now = this.#over(at - stretch, at);
		return this.#stepped && now >= enough && now >= this.#least * grown;
	}

	/** How hard the gesture is being made, for its easing off and growing again. */
	#measure(at: number): void {
		const now = this.#over(at - stretch, at);
		this.#most = Math.max(this.#most, now);
		if (this.#least < Infinity || now <= this.#most * eased) this.#least = Math.min(this.#least, now);
	}

	/** How far it was turned between two times. Each is spread over the time since the one before, since a page that loses a few frames hears them all as one. */
	#over(from: number, to: number): number {
		return this.#run.reduce((sum, each) => sum + (each.size * Math.max(0, Math.min(to, each.at) - Math.max(from, each.from))) / Math.max(1, each.at - each.from), 0);
	}
}
