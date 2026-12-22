import type { Spring } from './generated/tokens.ts';
import { ease, springFrom, type Tween } from './motion.ts';

export interface SpringOptions {
	/** Hears every frame, and every `snapTo`. Where to draw from. */
	onframe?: () => void;
	/** Near enough to have arrived, in the value's own unit: half a hundredth, for a fraction, and a tenth for pixels. */
	threshold?: number;
}

export interface SpringStart {
	/** How fast it is already going, a second. What it was doing where this is left out, so that a turn has no jolt in it. */
	velocity?: number;
	/** The frame it follows on from, for one that takes up another movement. */
	since?: number;
}

/**
 * Numbers that spring to where they are sent, together: the four sides of a
 * rectangle. For one, `SpringValue`.
 *
 * CSS's transitions do this for anything that only goes from one state to
 * another. This is for what they can't: carrying the speed a finger let go at,
 * and being sent somewhere else on the way without losing it.
 */
export class SpringValues {
	/** Where they are. A new list each time they move. */
	values: number[];
	velocities: number[];
	targets: number[];
	/** When the last frame was drawn. */
	drawnAt: number | undefined;

	#options: SpringOptions;
	#frame: number | undefined;
	#arrived: ((whole: boolean) => void) | undefined;

	constructor(initial: readonly number[], options: SpringOptions = {}) {
		this.values = [...initial];
		this.targets = [...initial];
		this.velocities = initial.map(() => 0);
		this.#options = options;
	}

	get running(): boolean {
		return this.#frame !== undefined;
	}

	/** Sends them there. Answers `true` when they arrive, or `false` as soon as they are sent elsewhere or stopped. */
	animateTo(targets: readonly number[], by: Spring | Tween, { velocities = this.velocities, since }: { velocities?: readonly number[]; since?: number } = {}): Promise<boolean> {
		// One on its way goes on from the frame it last drew, not from now, or every turn would cost it a frame.
		const start = since ?? (this.running ? this.drawnAt : undefined) ?? performance.now();
		const [from, speed] = [[...this.values], [...velocities]];
		const near = this.#options.threshold ?? 0.005;
		this.stop();
		this.targets = [...targets];

		const frame = (now: number) => {
			const elapsed = Math.max(0, now - start) / 1000;
			let done = true;
			if ('duration' in by) {
				const at = by.duration > 0 ? (elapsed * 1000) / by.duration : 1;
				const eased = ease(by.easing, at);
				done = at >= 1;
				this.values = from.map((value, index) => value + (this.targets[index]! - value) * eased);
				this.velocities = from.map(() => 0);
			} else {
				// A new list each frame, not the last one changed, so that a `$state.raw` given it sees that it has moved.
				const moving = from.map((value, index) => springFrom(by, value - this.targets[index]!, speed[index]!, elapsed));
				this.values = moving.map(([distance], index) => this.targets[index]! + distance);
				this.velocities = moving.map(([, velocity]) => velocity);
				moving.forEach(([distance, velocity]) => {
					// Its energy rather than its place: a spring is at rest for an instant each time it passes home.
					if (Math.hypot(distance, velocity / Math.sqrt(by.stiffness)) > near) done = false;
				});
			}
			this.drawnAt = now;
			if (done) {
				this.#frame = undefined;
				this.values = [...this.targets];
				this.velocities = from.map(() => 0);
			} else {
				this.#frame = requestAnimationFrame(frame);
			}
			// Taken before drawing, which may well send them somewhere else.
			const arrived = done ? this.#arrived : undefined;
			if (done) this.#arrived = undefined;
			this.#options.onframe?.();
			arrived?.(true);
		};
		return new Promise((resolve) => {
			this.#arrived = resolve;
			this.#frame = requestAnimationFrame(frame);
		});
	}

	/** Puts them there, at rest. */
	snapTo(values: readonly number[]): void {
		this.stop();
		this.values = [...values];
		this.targets = [...values];
		this.velocities = values.map(() => 0);
		this.#options.onframe?.();
	}

	/** Leaves them where they are, with the speed they had, for the next `animateTo` to take up. */
	stop(): void {
		if (this.#frame !== undefined) cancelAnimationFrame(this.#frame);
		this.#frame = undefined;
		const arrived = this.#arrived;
		this.#arrived = undefined;
		arrived?.(false);
	}
}

/**
 * A number that springs to where it is sent.
 *
 * ```ts
 * const offset = new SpringValue(0, { threshold: 0.1, onframe: () => (thumb.style.translate = `${offset.value}px`) });
 * offset.snapTo(finger);
 * await offset.animateTo(0, motion.spring('snappy'), { velocity });
 * ```
 */
export class SpringValue {
	#all: SpringValues;

	constructor(initial: number, options?: SpringOptions) {
		this.#all = new SpringValues([initial], options);
	}

	get value(): number {
		return this.#all.values[0]!;
	}
	/** A second. */
	get velocity(): number {
		return this.#all.velocities[0]!;
	}
	get target(): number {
		return this.#all.targets[0]!;
	}
	get running(): boolean {
		return this.#all.running;
	}
	/** When the last frame was drawn, for a movement that takes over from this one. */
	get drawnAt(): number | undefined {
		return this.#all.drawnAt;
	}

	/** Sends it there. Answers `true` when it arrives, or `false` as soon as it is sent elsewhere or stopped. */
	animateTo(target: number, by: Spring | Tween, { velocity, since }: SpringStart = {}): Promise<boolean> {
		return this.#all.animateTo([target], by, { velocities: velocity === undefined ? undefined : [velocity], since });
	}
	snapTo(value: number): void {
		this.#all.snapTo([value]);
	}
	stop(): void {
		this.#all.stop();
	}
}
