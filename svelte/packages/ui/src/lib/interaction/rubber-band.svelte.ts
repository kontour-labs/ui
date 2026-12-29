import type { Spring } from '../theme/generated/tokens.ts';
import type { Tween } from '../theme/motion.ts';
import { SpringValue } from '../theme/spring-value.ts';

/** What a control that remembers how far past its end the finger is, or a list that ran into its end, asks of a band. */
interface Inner {
	follow(from: number, to: number, limit: number): void;
	carryOn(options: CarryOn): Promise<void>;
}

let inside: (band: RubberBand) => Inner;

/**
 * How far something has been pulled past its end, and how hard the end is
 * pushing back.
 *
 * A control that stops dead at its end feels broken rather than finished. This
 * lets it go a little further, makes each pixel of finger buy less than the
 * last, and springs it back. It only counts: whoever owns it draws `offset`, and
 * no value or position knows that the stretch happened.
 *
 * ```ts
 * const band = new RubberBand();
 * // In a drag: close what is open first, then move, then stretch by what is left.
 * delta -= band.payBack(delta);
 * band.pull(delta - moved, 48);
 * // Let go:
 * band.release({ dampingRatio: 0.9, stiffness: 1400 });
 * ```
 */
export class RubberBand {
	#offset = $state(0);
	#moving: SpringValue | undefined;

	/** The stretch now, in pixels, signed as the pull was. */
	get offset(): number {
		return this.#offset;
	}

	/** Whether there is anything to spring back. */
	get stretched(): boolean {
		return this.#offset !== 0;
	}

	/**
	 * Closes a stretch that is open, at full rate, and answers how much of `by`
	 * that took. Before anything else is offered it: a finger coming back closes
	 * the gap it opened, or one drag makes two movements.
	 *
	 * @param by How far the finger moved, in pixels.
	 */
	payBack(by: number): number {
		this.#stop();
		if (this.#offset === 0 || by === 0 || this.#offset > 0 === by > 0) return 0;
		const paid = Math.min(Math.abs(this.#offset), Math.abs(by)) * Math.sign(by);
		this.#offset += paid;
		return paid;
	}

	/**
	 * Takes `by` pixels of pull, and answers how much was given.
	 *
	 * `limit` is what the stretch approaches and never reaches. It is the scale of
	 * the pull too: a finger goes about `limit` past the end to get 63% of the way
	 * there, and twice that for 86%. The same stretch comes of the same pull,
	 * however many events it arrived in.
	 *
	 * @param by How far the finger moved past the end, in pixels.
	 * @param limit The stretch it gets closer to and never reaches, in pixels.
	 */
	pull(by: number, limit: number): number {
		this.#stop();
		if (limit <= 0 || by === 0) return 0;
		const gained = (Math.sign(by) * limit - this.#offset) * (1 - Math.exp(-Math.abs(by) / limit));
		this.#offset += gained;
		return gained;
	}

	/**
	 * Springs the stretch back to nothing, and never past it: a spring that
	 * swings would otherwise push the thing the other way, which nothing about
	 * letting go asked for.
	 *
	 * @param spec How it springs back.
	 */
	async release(spec: Spring | Tween): Promise<void> {
		this.#stop();
		if (this.#offset === 0) return;
		const sign = Math.sign(this.#offset);
		const back = this.#move(Math.abs(this.#offset), (value) => (this.#offset = sign * Math.max(0, value)));
		await back.animateTo(0, spec);
	}

	/**
	 * Throws the stretch out at `velocity`, in pixels a second, and springs it
	 * home: an end run into at speed rather than pulled past. However hard, it
	 * gives less than `limit`.
	 *
	 * @param velocity How fast it hit the end, in pixels a second.
	 * @param limit The stretch it gets closer to and never reaches, in pixels.
	 * @param spec How it springs back.
	 */
	bounce(velocity: number, limit: number, spec: Spring | Tween): Promise<void> {
		return this.#carryOn({ past: 0, velocity, limit, spec });
	}

	#stop() {
		this.#moving?.stop();
		this.#moving = undefined;
	}

	#move(from: number, draw: (value: number) => void): SpringValue {
		const value: SpringValue = new SpringValue(from, { threshold: 0.1, onframe: () => draw(value.value) });
		return (this.#moving = value);
	}

	#follow(from: number, to: number, limit: number) {
		if (limit <= 0 || from === to) return;
		const further = Math.abs(to) > Math.abs(from) && (from === 0 || from > 0 === to > 0);
		if (further) {
			this.pull(to - from, limit);
			return;
		}
		// Back toward the end, or across it: the stretch `to` would have from rest.
		this.#stop();
		this.#offset = Math.sign(to) * limit * (1 - Math.exp(-Math.abs(to) / limit));
	}

	async #carryOn({ past, velocity, limit, spec, since, back }: CarryOn): Promise<void> {
		this.#stop();
		if (limit <= 0 || (velocity === 0 && past <= 0)) return;
		const sign = velocity > 0 ? 1 : -1;
		const stretchTo = (raw: number) => (this.#offset = sign * limit * (1 - Math.exp(-Math.max(0, raw) / limit)));
		stretchTo(past);

		const out = this.#move(Math.max(0, past), (value) => {
			stretchTo(value);
			// Out as far as the spring carries it, and then `back` brings it home.
			// Without one, home is where it ends: *through* it, and not at it, since
			// the first frame of an end met exactly is at home as well.
			if (back ? out.velocity <= 0 : value < 0) out.stop();
		});
		await out.animateTo(0, spec, { velocity: Math.abs(velocity), since });
		// Taken over by a finger, or another movement, while it was on its way.
		if (this.#moving !== out) return;
		if (back && out.value > 0) {
			const home = this.#move(out.value, stretchTo);
			await home.animateTo(0, back, { since: out.drawnAt });
			if (this.#moving !== home) return;
		}
		this.#moving = undefined;
		this.#offset = 0;
	}

	static {
		inside = (band) => ({
			follow: (from, to, limit) => band.#follow(from, to, limit),
			carryOn: (options) => band.#carryOn(options),
		});
	}
}

export interface CarryOn {
	/** Pixels past the end already, in the frame the movement last drew. */
	past: number;
	/** Pixels a second. */
	velocity: number;
	limit: number;
	spec: Spring | Tween;
	/** When that frame was, so that there is no frame at rest between the two. */
	since?: number;
	/** What brings it home, once `spec` has spent its speed. An ease arrives when it says it will, where a spring only approaches. */
	back?: Spring | Tween;
}

/**
 * Follows a pull that is measured whole: the finger was `from` pixels past the
 * end and is now `to`. For a control that doesn't move again until the finger is
 * back level with it, such as a slider.
 */
export const followBand = (band: RubberBand, from: number, to: number, limit: number): void => inside(band).follow(from, to, limit);

/** `bounce`, taken up by a movement that has just run into the end. */
export const carryBandOn = (band: RubberBand, options: CarryOn): Promise<void> => inside(band).carryOn(options);

/**
 * How far a band lets something go when it is pulled `distance` towards a
 * `limit` it never quite reaches, for a pull that is known whole, such as a toast
 * dragged the wrong way: half of `limit` at a pull of one limit.
 */
export const banded = (distance: number, limit: number, rate = 1): number =>
	limit <= 0 || distance <= 0 ? 0 : limit * (1 - 1 / ((distance * rate) / limit + 1));
