import { clamp } from '../../interaction/clamp.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { SpringValue } from '../../theme/spring-value.ts';

/**
 * How far a slider's thumb has grown under the finger that has it, from 0 to 1,
 * and a little over on the way.
 *
 * It springs open, which takes about a tenth of a second. A thumb flicked to the
 * end of its track gets there sooner than that, and went on growing against the
 * wall that should have been squashing it. So the wall finishes the growth: a
 * thumb that is pushed into one is grown already, and what is seen is the squash.
 */
export class ThumbGrip {
	#spring = $state(0);
	#met = $state(0);
	readonly #moving = new SpringValue(0, { onframe: () => (this.#spring = this.#moving.value) });

	get value(): number {
		return this.#spring + (1 - this.#spring) * this.#met;
	}

	/** Call it while the component is being set up. */
	constructor(held: () => boolean, motion: ThemeMotion) {
		$effect(() => {
			const open = held() && !motion.reduceMotion;
			if (open === (this.#moving.target === 1)) return;
			if (!open) {
				// From where it is drawn, wall and all.
				this.#moving.snapTo(this.value);
				this.#met = 0;
			}
			void this.#moving.animateTo(open ? 1 : 0, motion.spring(open ? 'bouncy' : 'snappy'));
		});
		$effect(() => () => this.#moving.stop());
	}

	/** Pushed into the end, by `share` of how far that goes. A third of it is enough. */
	meets(share: number): void {
		this.#met = Math.max(this.#met, clamp(Math.abs(share) * 3));
	}
}
