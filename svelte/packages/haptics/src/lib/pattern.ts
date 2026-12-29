import type { HapticPrimitive } from './effect.ts';

/**
 * One primitive in a pattern, and when it starts, in milliseconds: `at` from the
 * start of the pattern, or `after` the end of the one before it.
 */
export type HapticPatternStep = HapticPrimitive &
	({ readonly at: number; readonly after?: never } | { readonly after: number; readonly at?: never });

/** How long each primitive lasts before the next can follow without overlapping it. */
const nominal: Record<HapticPrimitive['kind'], number> = {
	tick: 10,
	lowTick: 15,
	click: 15,
	thud: 80,
	spin: 150,
	quickRise: 120,
	slowRise: 400,
	quickFall: 80,
};

/**
 * Primitives on a timeline, played as one, so that the timing is the browser's
 * rather than a timer's.
 *
 * ```ts
 * const arrived = new HapticPattern([
 * 	{ at: 0, kind: 'tick', strength: 0.5 },
 * 	{ after: 60, kind: 'click', strength: 0.9 },
 * ]);
 * haptics.play(arrived);
 * ```
 *
 * It throws a `RangeError` for a negative time, for more than `maxEvents` steps,
 * and for one that starts after `maxDuration`.
 */
export class HapticPattern {
	/** The most steps a pattern holds. The browser's own limit is what bites first. */
	static readonly maxEvents: number = 64;
	/** The latest a step may start, in milliseconds. Anything longer is a rumble. */
	static readonly maxDuration: number = 5000;

	/** Each primitive and when it starts, in the order they do. */
	readonly events: readonly (HapticPrimitive & { readonly at: number })[];

	/**
	 * @param steps What to play and when. An `after` is counted from the step before it here.
	 */
	constructor(steps: readonly HapticPatternStep[]) {
		if (steps.length > HapticPattern.maxEvents) {
			throw new RangeError(`A pattern holds at most ${HapticPattern.maxEvents} steps, not ${steps.length}`);
		}
		let end = 0;
		const events = steps.map(({ at, after, ...primitive }) => {
			const time = at ?? after;
			if (time === undefined || !(time >= 0)) {
				throw new RangeError(`A step can't start before its pattern, or before the one it follows: ${time}`);
			}
			const start = at ?? end + time;
			if (start > HapticPattern.maxDuration) {
				throw new RangeError(`Every step has to start within ${HapticPattern.maxDuration}ms. Anything longer is a rumble`);
			}
			end = start + nominal[primitive.kind];
			return { ...primitive, at: start };
		});
		this.events = events.sort((a, b) => a.at - b.at);
	}

	/** From the start of the pattern to the end of its last step, in milliseconds. */
	get duration(): number {
		return Math.max(0, ...this.events.map((event) => event.at + nominal[event.kind]));
	}
}
