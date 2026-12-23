import { SpringValue, type ThemeMotion } from '@kontour-labs/ui/internal';
import { blendInsets, type Insets } from './frame.ts';
import { collapsed, interpolate, isEmpty } from './interpolate.ts';
import { sameChart, type ResolvedChart } from './resolve.ts';

/**
 * The frames between one chart and the next. The one it is going to is kept as well
 * as the one it came from, so that new data on the way starts from what is on the
 * screen.
 */
export class ChartTransition {
	#from = $state.raw<ResolvedChart>()!;
	#to = $state.raw<ResolvedChart>()!;
	#progress = $state(1);
	#startInsets: Insets | undefined;
	readonly #spring = new SpringValue(1, { threshold: 0.0005, onframe: () => (this.#progress = this.#spring.value) });
	readonly #frame = $derived(interpolate(this.#from, this.#to, this.#progress));

	/** With `enters`, it begins flat, for `settle` to raise. */
	constructor(initial: ResolvedChart, enters: boolean) {
		this.#to = initial;
		this.#from = enters ? collapsed(initial) : initial;
		if (enters) this.#spring.snapTo(0);
	}

	/** What the chart will be, once it is still. */
	get to(): ResolvedChart {
		return this.#to;
	}
	get frame(): ResolvedChart {
		return this.#frame;
	}
	/** Where the plot's edges are on the way to these. */
	insets(target: Insets): Insets {
		return blendInsets(this.#startInsets, target, this.#progress);
	}

	/** Goes to `next`, from what is drawn now. `insets` is where the plot's edges are. */
	settle(next: ResolvedChart, motion: ThemeMotion | undefined, insets: Insets): void {
		if (next === this.#to) {
			if (!motion) this.#spring.snapTo(1);
			else if (this.#progress < 1 && !this.#spring.running) this.#spring.animateTo(1, motion.spring('gentle'));
			return;
		}
		if (motion && sameChart(next, this.#to)) {
			// The same numbers again: whatever move was on its way goes on to them.
			this.#to = next;
			return;
		}
		// Data arriving in a chart that had none rises into place, as it would have if it had been there from the start.
		this.#from = !motion ? next : isEmpty(this.#to) && !isEmpty(next) ? collapsed(next) : this.#frame;
		this.#startInsets = motion && insets;
		this.#to = next;
		if (motion) {
			this.#spring.snapTo(0);
			this.#spring.animateTo(1, motion.spring('gentle'), { velocity: 0 });
		} else this.#spring.snapTo(1);
	}

	stop(): void {
		this.#spring.stop();
	}
}
