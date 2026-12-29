import type { Spring } from '../../theme/generated/tokens.ts';
import type { Tween } from '../../theme/motion.ts';
import { SpringValue } from '../../theme/spring-value.ts';
import type { SwipeValue } from './swipe-actions.ts';

export interface SwipeActionsStateOptions {
	/** Where the row starts, with no movement to it: `end` for one that is drawn open. */
	initialValue?: SwipeValue;
}

/** Where the row rests for each value it can have, in pixels towards the trailing edge, and `NaN` for one that waits for its width. */
export type SwipeAnchors = Partial<Record<SwipeValue, number>>;

/** What `SwipeActions` needs of its state, and an app doesn't. */
export interface InnerSwipe {
	readonly target: SwipeValue;
	reduceMotion: () => boolean;
	/** Hears each new value the row has settled at. */
	onSettled: ((value: SwipeValue) => void) | undefined;
	anchor(anchors: SwipeAnchors): void;
	/** A finger moves it by this much, and it answers how much of that it went. */
	drag(by: number): number;
	/** Let go of. Answers whether it arrived, which takes it `atLeast` this many milliseconds. */
	settle(value: SwipeValue, by: Spring | Tween, velocity: number, atLeast?: number): Promise<boolean>;
	stop(): void;
	/** What draws it has gone. */
	forget(): void;
}

/** What a move that nobody threw takes, which is Compose's own. */
const slide: Tween = { duration: 300, easing: [0.4, 0, 0.2, 1] };

let inside: (state: SwipeActionsState) => InnerSwipe;

/**
 * Where a `SwipeActions` row is, for one that is opened or closed by something
 * other than a finger.
 *
 * ```svelte
 * const swipe = new SwipeActionsState();
 *
 * <SwipeActions state={swipe} end={[remove]}>…</SwipeActions>
 * <Button onclick={() => swipe.animateTo('end')}>Show me how</Button>
 * ```
 */
export class SwipeActionsState {
	#settled = $state<SwipeValue>('resting');
	#target = $state<SwipeValue>('resting');
	#offset = $state(0);
	/** None, until something draws it. */
	#anchors: SwipeAnchors | undefined;
	/** Whether a finger or a wheel has it. */
	#held = false;
	/** Counts what has moved it, so that one waiting to have arrived knows of another. */
	#moves = 0;
	#pending: { value: SwipeValue; done: () => void } | undefined;
	#reduceMotion = () => false;
	#onSettled: ((value: SwipeValue) => void) | undefined;
	#place = new SpringValue(0, { threshold: 0.5, onframe: () => (this.#offset = this.#place.value) });

	constructor({ initialValue = 'resting' }: SwipeActionsStateOptions = {}) {
		this.#settled = this.#target = initialValue;
	}

	/** Where it last settled. */
	get currentValue(): SwipeValue {
		return this.#settled;
	}
	/** How far the row is from rest, in pixels, and positive towards the trailing edge. */
	get offset(): number {
		return this.#offset;
	}

	/** Slides back to rest. */
	reset(): Promise<void> {
		return this.animateTo('resting');
	}
	/**
	 * Slides there, or under reduced motion is there at once. Asked before the row
	 * is on the page, it goes as soon as it is. Done when it has arrived, or been
	 * sent or taken somewhere else.
	 *
	 * @param value Where to slide the row to: closed, or open on one side.
	 */
	async animateTo(value: SwipeValue): Promise<void> {
		this.#pending?.done();
		this.#pending = undefined;
		if (!this.#anchors || Number.isNaN(this.#anchors[value])) return new Promise((done) => (this.#pending = { value, done }));
		if (this.#anchors[value] === undefined) return;
		if (this.#reduceMotion()) this.#snap(value);
		else await this.#move(value, slide, 0);
	}

	async #move(value: SwipeValue, by: Spring | Tween, velocity: number, atLeast = 0): Promise<boolean> {
		const to = this.#anchors?.[value];
		this.#held = false;
		if (to === undefined || Number.isNaN(to)) return false;
		this.#place.stop();
		this.#target = value;
		const move = ++this.#moves;
		const held = atLeast ? new Promise((done) => setTimeout(done, atLeast)) : undefined;
		// Let go where it rests, it stays there. A spring given the finger's speed would go out and come back.
		if (Math.abs(to - this.#offset) < 0.5) {
			if (held) await held;
			if (move !== this.#moves) return false;
			this.#snap(value);
			return true;
		}
		this.#place.snapTo(this.#offset);
		if (!(await this.#place.animateTo(to, by, { velocity }))) return false;
		if (held) await held;
		if (move !== this.#moves) return false;
		this.#rest(value);
		return true;
	}
	#snap(value: SwipeValue) {
		this.#moves++;
		this.#held = false;
		this.#place.snapTo(this.#anchors?.[value] || 0);
		this.#rest(value);
	}
	#rest(value: SwipeValue) {
		const before = this.#settled;
		this.#settled = this.#target = value;
		if (before !== value) this.#onSettled?.(value);
	}

	#anchor(anchors: SwipeAnchors) {
		this.#anchors = anchors;
		// A value whose actions have gone rests, and one that has moved goes with it.
		if (anchors[this.#target] === undefined) this.#snap('resting');
		else if (!this.#held && !this.#place.running) this.#offset = anchors[this.#target] || 0;
		const pending = this.#pending;
		if (!pending || Number.isNaN(anchors[pending.value])) return;
		this.#pending = undefined;
		void this.animateTo(pending.value).then(pending.done);
	}

	static {
		inside = (state) => ({
			get target() {
				return state.#target;
			},
			get reduceMotion() {
				return state.#reduceMotion;
			},
			set reduceMotion(reduce) {
				state.#reduceMotion = reduce;
			},
			get onSettled() {
				return state.#onSettled;
			},
			set onSettled(hear) {
				state.#onSettled = hear;
			},
			anchor: (anchors) => state.#anchor(anchors),
			drag(by) {
				const all = Object.values(state.#anchors ?? {}).filter((at) => !Number.isNaN(at));
				state.#held = true;
				state.#moves++;
				const to = Math.min(Math.max(...all, 0), Math.max(Math.min(...all, 0), state.#offset + by));
				const used = to - state.#offset;
				state.#offset = to;
				return used;
			},
			settle: (value, by, velocity, atLeast) => state.#move(value, by, velocity, atLeast),
			stop() {
				state.#moves++;
				state.#place.stop();
			},
			forget() {
				state.#pending?.done();
				state.#pending = undefined;
				state.#moves++;
				state.#place.stop();
				state.#onSettled = undefined;
				state.#settled = state.#target;
				state.#anchors = undefined;
				state.#held = false;
			},
		});
	}
}

export const innerSwipe = (state: SwipeActionsState): InnerSwipe => inside(state);
