import { springFrom, type Tween } from '../../theme/motion.ts';
import type { Spring } from '../../theme/generated/tokens.ts';

/** How long the band, the arrows and the pulse take to go round, in milliseconds: a `StepProgress`'s band too, in Compose. */
export const railLoop = 1400;

/** How many of their own spacings a run of arrows moves on in each. */
export const arrowsPerLoop = 2;

/** How long the arrows take to ease back onto the clock after a turn. */
const drift = 2 * railLoop;

/** Near enough to facing the other way to stop turning, in degrees. */
const turned = 0.1;

const fraction = (value: number) => value - Math.floor(value);

/** How long a spring takes to turn half a circle, in milliseconds. */
function turnLength(spring: Spring, by: number): number {
	let end = 0;
	for (let at = 0; at < 3000; at += 1000 / 120) {
		if (Math.abs(springFrom(spring, by, 0, at / 1000)[0]) > turned) end = at + 1000 / 120;
	}
	return end;
}

/**
 * A journey that turns round while its arrows are moving. They stand where they are,
 * turn in place on the theme's bouncy spring, and set off the other way, easing back
 * onto the plain clock, by less than the space between two, so that what is drawn
 * after the turn is in step with them.
 *
 * Everything that is only going one way is CSS's, in `rail.css`. This is for the turn,
 * and is Compose's `RailMotion`.
 */
export class RailTurn {
	#reversed: boolean;
	#turn: { at: number; length: number; from: number; by: Spring | Tween; frozen: number; drift: number } | undefined;

	constructor(reversed: boolean) {
		this.#reversed = reversed;
	}

	#clock = (time: number) => (this.#reversed ? -time : time) / railLoop;

	#loops(time: number): number {
		const turn = this.#turn;
		if (!turn) return this.#clock(time);
		const since = time - turn.at;
		if (since < turn.length) return turn.frozen;
		const along = Math.min(1, (since - turn.length) / drift);
		return this.#clock(time) + turn.drift * (1 - along * along * (3 - 2 * along));
	}

	/** How far through their loop the band and the arrows are, from 0 to 1. */
	travel(time: number): number {
		return fraction(this.#loops(time));
	}

	/** Which way the arrows point, in degrees from the way the timeline runs. */
	heading(time: number): number {
		const turn = this.#turn;
		const facing = this.#reversed ? 180 : 0;
		if (!turn || time - turn.at >= turn.length || 'duration' in turn.by) return facing;
		return facing + springFrom(turn.by, turn.from - facing, 0, (time - turn.at) / 1000)[0];
	}

	/** Whether the arrows are back on the clock, so that CSS can have them again. */
	settled(time: number): boolean {
		return !this.#turn || time - this.#turn.at >= this.#turn.length + drift;
	}

	/**
	 * Heads the journey the other way from `time`. `flips` turns the arrows in place
	 * first, which a band has nothing to do, and `period` is how far through the loop
	 * the picture is the same again.
	 */
	steer(reversed: boolean, time: number, { flips, period, by }: { flips: boolean; period: number; by: Spring | Tween }): void {
		if (reversed === this.#reversed) return;
		const [frozen, from] = [this.#loops(time), this.heading(time)];
		this.#reversed = reversed;
		const facing = reversed ? 180 : 0;
		const length = flips && 'stiffness' in by ? turnLength(by, from - facing) : 0;
		const ahead = frozen - this.#clock(time + length);
		this.#turn = { at: time, length, from, by, frozen, drift: ahead - period * Math.round(ahead / period) };
	}
}

/** The start that every rail's movements have in common, by the document's clock. */
let epoch: number | undefined;

/** The time on the rails' own clock at a frame. */
export const railTime = (now: number): number => now - (epoch ?? 0);

/**
 * Puts what moves inside an element in step with every other rail, whenever each was
 * drawn: two rows draw halves of one leg, and either may have been added since. The
 * first there is sets the time, so nothing jumps as a page the server drew comes alive.
 */
export function inStep(element: HTMLElement): () => void {
	const align = () => {
		for (const each of element.getAnimations({ subtree: true })) {
			if (!('animationName' in each) || !String(each.animationName).startsWith('k-rail-') || typeof each.startTime !== 'number') continue;
			epoch ??= each.startTime;
			if (each.startTime !== epoch) each.startTime = epoch;
		}
	};
	align();
	// One that hasn't started has no start yet, and one may begin again, as when movement is allowed after all.
	element.addEventListener('animationstart', align);
	return () => element.removeEventListener('animationstart', align);
}
