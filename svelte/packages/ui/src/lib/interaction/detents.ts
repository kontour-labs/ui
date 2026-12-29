import { onDestroy } from 'svelte';
import { clamp } from './clamp.ts';
import type { FeedbackIntent, SustainedFeedback } from './feedback.ts';
import { minimumInterval, useFeedback, type Feedback } from './use-feedback.ts';

export interface DetentTickerOptions {
	/** What a crossing says. */
	intent?: FeedbackIntent;
	/** What a crossing to a lower index says: the same, unless it is given. */
	back?: FeedbackIntent;
	/**
	 * Where it plays. Left out, it is the theme's, and the ticker has to be made
	 * while a component is being set up. Give what `useFeedback()` returned to
	 * make one later.
	 */
	feedback?: Feedback;
}

/**
 * Says each detent a drag crosses, once. A drag sits between two notches for many
 * frames, so it is the index changing that counts, and not being on one.
 *
 * ```ts
 * const ticker = new DetentTicker();
 * // in the drag:
 * ticker.at(step);
 * // when it ends:
 * ticker.reset();
 * ```
 *
 * A threshold is a detent with two sides, 0 and 1:
 *
 * ```ts
 * const latch = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
 * latch.at(past ? 1 : 0);
 * ```
 */
export class DetentTicker {
	/**
	 * The shortest time between two ticks, in milliseconds. A tick is up to 20ms of
	 * motor, so closer than this a flung wheel is one long buzz. A crossing inside
	 * it is dropped and not queued: a tick says where the finger is now.
	 */
	static readonly minimumTickInterval: number = minimumInterval;

	readonly #feedback: Feedback;
	readonly #intent: FeedbackIntent;
	readonly #back: FeedbackIntent;
	#last: number | undefined;

	constructor({ intent = 'tick', back = intent, feedback = useFeedback() }: DetentTickerOptions = {}) {
		this.#feedback = feedback;
		this.#intent = intent;
		this.#back = back;
	}

	/**
	 * Which detent the drag is on now. The first after a `reset` says nothing: a
	 * drag that starts on a detent hasn't crossed one.
	 *
	 * @param index Which detent the gesture is on.
	 */
	at(index: number): void {
		const last = (this.#last ??= index);
		if (Math.abs(index - last) < 1) return;
		// Whether or not this one is felt. If a dropped crossing were still owed, the
		// next would play at once, and the limit would do nothing on a fast drag.
		this.#last = index;
		this.#feedback.perform(index < last ? this.#back : this.#intent);
	}

	/** The drag is over. */
	reset(): void {
		this.#last = undefined;
	}
}

export interface HoldFeedbackOptions {
	/** What the hold says. Only `hold` has a rumble of its own. */
	intent?: FeedbackIntent;
	/**
	 * Where it plays. Left out, it is the theme's, the hold has to be made while a
	 * component is being set up, and it stops when that component goes. One made
	 * later, with what `useFeedback()` returned, is yours to stop.
	 */
	feedback?: Feedback;
}

/**
 * A press held until something happens: a rumble that builds as it gets nearer.
 *
 * ```ts
 * const hold = new HoldFeedback();
 * hold.start();
 * hold.update(elapsed / total); // every frame is fine
 * hold.stop(); // before the outcome, which is its own report
 * ```
 */
export class HoldFeedback {
	readonly #feedback: Feedback;
	readonly #intent: FeedbackIntent;
	#held: SustainedFeedback | undefined;

	constructor({ intent = 'hold', feedback }: HoldFeedbackOptions = {}) {
		this.#feedback = feedback ?? useFeedback();
		this.#intent = intent;
		if (!feedback) onDestroy(() => this.stop());
	}

	/** Begins it, ending one that was already going. */
	start(): void {
		this.stop();
		this.#held = this.#feedback.sustain(this.#intent);
	}

	/**
	 * How far through the hold is, 0 to 1.
	 *
	 * @param fraction How far through it is, from 0 to 1.
	 */
	update(fraction: number): void {
		this.#held?.update(clamp(fraction));
	}

	/** Ends it. Ending one that isn't going does nothing. */
	stop(): void {
		this.#held?.stop();
		this.#held = undefined;
	}
}

// The rest is the library's own, for the controls that are dragged.

/**
 * How far past a boundary a drag goes before it has crossed it, in pixels: a few
 * times the wobble of a finger held still, and little beside anything it chooses
 * between.
 */
export const boundaryHysteresis = 4;

/**
 * Which of `count` equal stretches `position` is in, measured in stretches,
 * keeping to `current` until it is `margin` past the edge of that one.
 *
 * A finger resting on a boundary isn't still. Without the give it would cross
 * back and forth, with a change and a haptic each time.
 */
export function stickyStretch(position: number, current: number, count: number, margin: number): number {
	if (count <= 0) return 0;
	const at = clamp(position, 0, count);
	if (current >= 0 && current < count && at >= current - margin && at <= current + 1 + margin) return current;
	return clamp(Math.trunc(at), 0, count - 1);
}

/**
 * Which of a track's `stepCount + 1` detents `fraction` is nearest, with the same
 * give. A `current` of -1 has none, and this is plain rounding.
 */
export function stickyStep(fraction: number, current: number, stepCount: number, margin: number): number {
	return stickyStretch(clamp(fraction) * stepCount + 0.5, current, stepCount + 1, margin);
}

/** The same give for a lookup that isn't a row of equal stretches. A `current` below zero has none. */
export function stickyPick(current: number, at: number, margin: number, pick: (at: number) => number): number {
	const here = pick(at);
	if (current < 0 || here === current) return here;
	return pick(at - margin) === current || pick(at + margin) === current ? current : here;
}

/** How far apart a texture's grains are, as a share of the travel. */
export const grainSpacing = 0.025;
/** The speed a grain is at its firmest: the whole travel in half a second. */
const fullSpeed = 2;
/** How faint a grain is at a crawl. */
const slowestStrength = 0.25;

/** A grain's strength at `speed`, in travels a second. */
export const grainStrength = (speed: number): number => slowestStrength + (1 - slowestStrength) * clamp(speed / fullSpeed);

/**
 * The feel of a control without steps moving under a finger: faint grains, closer
 * and firmer the faster it goes, and nothing while it is still.
 *
 * Give it the position after it has been kept in range. A drag pushing against an
 * end isn't moving, and an `EndStopLatch` reports the end.
 */
export class DragTexture {
	readonly #feedback: Feedback;
	readonly #now: () => number;
	/** Where the last grain was felt, and nothing between gestures. */
	#grain: number | undefined;
	#last = 0;
	#lastAt = 0;
	#speed = 0;

	constructor(feedback: Feedback = useFeedback(), now: () => number = () => performance.now()) {
		this.#feedback = feedback;
		this.#now = now;
	}

	/** Where the control is now, as a share of its travel. */
	at(position: number): void {
		const now = this.#now();
		if (this.#grain === undefined) {
			this.#grain = this.#last = position;
			this.#lastAt = now;
			this.#speed = 0;
			return;
		}
		const seconds = (now - this.#lastAt) / 1000;
		// Two events nearer than this are one. The next measures both movements over
		// the time they really took.
		if (seconds >= 0.004) {
			const moving = Math.abs(position - this.#last) / seconds;
			this.#speed += (moving - this.#speed) * (1 - Math.exp(-seconds / 0.06));
			this.#last = position;
			this.#lastAt = now;
		}
		if (Math.abs(position - this.#grain) < grainSpacing) return;
		// One that was refused is still owed, and comes on the first event it may.
		if (this.#feedback.perform('scrub', grainStrength(this.#speed))) this.#grain = position;
	}

	/** The gesture is over. */
	reset(): void {
		this.#grain = undefined;
	}
}

/**
 * How far back from a stop a drag comes before meeting it again counts, as a
 * share of the travel. A finger held against the end trembles by a pixel or two,
 * and that isn't a second push.
 */
export const endStopRelease = 0.04;

/**
 * One report each time a drag runs into a stop, and none while it stays there or
 * backs off. Give it the position before it is kept in range.
 */
export class EndStopLatch {
	readonly #feedback: Feedback;
	readonly #intent: FeedbackIntent;
	/** The stop being rested against: -1 the start, 1 the end, 0 neither. */
	#against = 0;

	/** `limit` for the end of a range, and `bump` for another part of the same control. */
	constructor(intent: FeedbackIntent = 'limit', feedback: Feedback = useFeedback()) {
		this.#intent = intent;
		this.#feedback = feedback;
	}

	/**
	 * A gesture begins. `resting` is the stop it starts against, if it does: pushing
	 * on into one isn't meeting it, and leaving it and coming back is.
	 */
	arm(resting = 0): void {
		this.#against = resting;
	}

	/** Where the drag is, which may be past either end. */
	at(position: number, low = 0, high = 1): void {
		if (position > high) this.reached(1);
		else if (position < low) this.reached(-1);
		else if (this.#against === 1 && position <= high - endStopRelease) this.clear();
		else if (this.#against === -1 && position >= low + endStopRelease) this.clear();
	}

	/** How far short of a single stop the drag is. At 0 or less it has met it. */
	touching(clearance: number): void {
		if (clearance <= 0) this.reached(1);
		else if (clearance >= endStopRelease) this.clear();
	}

	/** A stop met by something other than a finger, such as a spin running out: 1 the end, -1 the start. */
	reached(end: number): void {
		if (this.#against === end) return;
		this.#against = end;
		this.#feedback.perform(this.#intent);
	}

	/** The drag has come clear of its stop, by a measure of the caller's. The next meeting counts. */
	clear(): void {
		this.#against = 0;
	}
}
