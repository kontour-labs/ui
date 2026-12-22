/** How far back a throw is measured over, in milliseconds. */
const window = 100;
/** A finger that hasn't moved for this long before it lifts was put down, and not thrown. */
const stillFor = 60;

/** How fast a finger is going, from where it has been. */
export class Velocity {
	#samples: { at: number; place: number }[] = [];

	/** Where it is at a time in milliseconds, which an event's `timeStamp` is. */
	add(place: number, at: number): void {
		this.#samples.push({ place, at });
		while (this.#samples.length > 2 && at - this.#samples[0]!.at > window) this.#samples.shift();
	}

	/** Units a second when it let go. */
	at(now: number): number {
		const [first, last] = [this.#samples[0], this.#samples.at(-1)];
		if (!first || !last || last.at - first.at <= 0 || now - last.at > stillFor) return 0;
		return ((last.place - first.place) / (last.at - first.at)) * 1000;
	}

	reset(): void {
		this.#samples = [];
	}
}

/** What is left of a speed after a second is e to minus this: Safari's own 0.998 a millisecond. */
export const throwFriction = 2;

export interface ThrowOptions {
	/** Units a second. */
	velocity: number;
	friction: number;
	/** Near enough to have stopped, in the same units. */
	threshold: number;
	/** How far it has gone since it was let go. `false` stops it there. */
	onframe(gone: number, velocity: number): boolean | void;
	/** It has stopped by itself, or `onframe` stopped it. */
	onend(): void;
}

/** How far a throw goes before friction has stopped it. */
export const throwLength = (velocity: number, friction: number): number => velocity / friction;

/** Something let go of at a speed, slowing down. Answers what stops it, after which `onend` isn't called. */
export function throwIt({ velocity, friction, threshold, onframe, onend }: ThrowOptions): () => void {
	const start = performance.now();
	const total = throwLength(velocity, friction);
	let next: number;
	const frame = (now: number) => {
		const left = Math.exp((-friction * Math.max(0, now - start)) / 1000);
		const done = Math.abs(total * left) < threshold;
		const stopped = onframe(done ? total : total * (1 - left), velocity * left) === false;
		if (done || stopped) onend();
		else next = requestAnimationFrame(frame);
	};
	next = requestAnimationFrame(frame);
	return () => cancelAnimationFrame(next);
}
