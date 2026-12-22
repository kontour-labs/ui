import type { Toast, ToastHostState } from './toast-host-state.svelte.ts';
import { innerToasts } from './toast-host-state.svelte.ts';

/** What one is topped up to when it comes to the front, as a share of its time: until then something else was being read. */
const promotedFloor = 0.6;
/** What each wins back when the reader sends one away, or reaching for the last would be what loses it. */
const clearedGrace = 0.4;
/** Between two that run out together, in milliseconds, so that they are seen to go one at a time. */
const stagger = 250;

interface Clock {
	left: number;
	/** When it last started, while it runs. */
	since: number | undefined;
	front: boolean;
	/** Run out, and waiting its turn to go. */
	out: boolean;
}

export interface Reading {
	/** The ones there is room for, oldest first. */
	visible: readonly Toast[];
	/** The reader has a hand, a pointer or the focus on them, or can't see them at all. */
	stopped: boolean;
}

/**
 * A clock for each toast, which runs wherever it is in the stack, and for one
 * there is no room for as well: a burst of them clears in one round and not in
 * as many as there are toasts.
 *
 * `sync` is told of anything that changed, and otherwise wakes when the next is due.
 */
export class ToastClocks {
	readonly #state: ToastHostState;
	readonly #clocks = new Map<Toast, Clock>();
	#reading: Reading = { visible: [], stopped: false };
	#clears: number;
	#lastExpiry = -Infinity;
	#timer: ReturnType<typeof setTimeout> | undefined;

	constructor(state: ToastHostState) {
		this.#state = state;
		this.#clears = innerToasts(state).clears;
	}

	sync(reading: Reading = this.#reading): void {
		this.#reading = reading;
		const { visible, stopped } = reading;
		const { toasts, clears } = innerToasts(this.#state);
		const now = performance.now();
		const cleared = clears !== this.#clears;
		this.#clears = clears;

		for (const toast of this.#clocks.keys()) if (!toasts.includes(toast)) this.#clocks.delete(toast);
		for (const toast of toasts) {
			if (toast.duration === 0) continue;
			const front = visible.at(-1) === toast;
			let clock = this.#clocks.get(toast);
			if (!clock) this.#clocks.set(toast, (clock = { left: toast.duration, since: undefined, front, out: false }));
			if (clock.out) continue;
			if (clock.since !== undefined) clock.left -= now - clock.since;
			clock.since = undefined;
			if (clock.left <= 0) {
				clock.out = true;
				continue;
			}
			if (cleared) clock.left = Math.min(clock.left + toast.duration * clearedGrace, toast.duration);
			if (front && !clock.front) clock.left = Math.max(clock.left, toast.duration * promotedFloor);
			clock.front = front;
			if (!stopped) clock.since = now;
		}

		clearTimeout(this.#timer);
		const next = this.#expire(now);
		if (next !== undefined) this.#timer = setTimeout(() => this.sync(), Math.max(0, Math.ceil(next)));
	}

	/** How much of its time is left, from 1 to 0. */
	remaining(toast: Toast): number {
		const clock = this.#clocks.get(toast);
		if (!clock) return 1;
		const spent = clock.since === undefined ? 0 : performance.now() - clock.since;
		return Math.min(1, Math.max(0, (clock.left - spent) / toast.duration));
	}

	stop(): void {
		clearTimeout(this.#timer);
	}

	/** Sends off what has run out, oldest first, and answers how long until there is something to do. */
	#expire(now: number): number | undefined {
		const { visible, stopped } = this.#reading;
		const { remove } = innerToasts(this.#state);
		let next: number | undefined;
		// Nothing goes while an older one with a clock is still there.
		let waiting = false;
		for (const [toast, clock] of this.#clocks) {
			if (!toast.showing) continue;
			if (clock.out && !waiting) {
				// With no room for it nobody saw it, and there is nothing to see leave.
				if (!visible.includes(toast)) {
					remove(toast);
					continue;
				}
				const wait = this.#lastExpiry + stagger - now;
				if (wait <= 0 && !stopped) {
					this.#lastExpiry = now;
					toast.showing = false;
					continue;
				}
				if (!stopped) next = Math.min(next ?? Infinity, wait);
			}
			if (clock.since !== undefined) next = Math.min(next ?? Infinity, clock.left);
			waiting = true;
		}
		return next;
	}
}
