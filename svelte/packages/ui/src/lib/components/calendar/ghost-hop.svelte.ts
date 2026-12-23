import type { Point } from '../../dragdrop/drag-maths.ts';
import { SpringValues } from '../../theme/spring-value.ts';

/** About a tenth of a second, and never past: a copy that trailed the finger, or ran back, would feel loose. */
const hop = { dampingRatio: 1, stiffness: 3600 };

/**
 * What is left of a carried event's hop from the step it was on to the one it is
 * on now. Within a step it goes with the pointer, in the same frame. As it
 * crosses into the next it is drawn where it was, and is there a moment later.
 */
export class GhostHop {
	#left = $state.raw<Point>({ x: 0, y: 0 });
	#key: string | undefined;
	#last: Point = { x: 0, y: 0 };
	readonly #spring = new SpringValues([0, 0], { threshold: 0.2, onframe: () => (this.#left = { x: this.#spring.values[0]!, y: this.#spring.values[1]! }) });

	get x(): number {
		return this.#left.x;
	}
	get y(): number {
		return this.#left.y;
	}

	/**
	 * It belongs at `to` now, for the step `key`. `cell` is a day's width: further
	 * than one and a half of those it has wrapped to another week, or another page,
	 * and comes in from beside, rather than all the way across.
	 */
	to(key: string, to: Point, cell: number, still: boolean): void {
		const [before, last] = [this.#key, this.#last];
		this.#key = key;
		this.#last = to;
		if (before === undefined || before === key || still) return;
		let [x, y] = [last.x + this.#left.x - to.x, last.y + this.#left.y - to.y];
		if (Math.abs(x) > cell * 1.5) [x, y] = [Math.sign(x) * cell, 0];
		this.#spring.snapTo([x, y]);
		void this.#spring.animateTo([0, 0], hop, { velocities: [0, 0] });
	}
	reset(): void {
		this.#key = undefined;
		this.#spring.snapTo([0, 0]);
	}
	stop(): void {
		this.#spring.stop();
	}
}
