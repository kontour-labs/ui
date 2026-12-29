import { clamp } from '../../interaction/clamp.ts';
import type { DetentTicker } from '../../interaction/detents.ts';
import type { IconSource } from '../../icons/icon-data.ts';
import type { Colour } from '../../theme/css.ts';

/** One action revealed by swiping a row. */
export interface SwipeAction {
	/** What it is called, on the button and to a screen reader. */
	label: string;
	/** Its glyph. */
	icon: IconSource;
	/** What it does. */
	onAction: () => void;
	/** The button's ground. Its icon and label are in whichever ink reads on it. */
	containerColour: Colour;
	/**
	 * Whether a full swipe on its side runs an action without a tap: always the
	 * first of the side. `true` where it is left out. A side where every action says
	 * `false` has no full swipe.
	 */
	fullSwipe?: boolean;
	/** Whether a full swipe shows its tick before this runs. The row's own `fullSwipeConfirmation`, where it is left out. */
	fullSwipeConfirmation?: boolean;
	/** Whether a tap shows its tick before this runs. The row's own `tapConfirmation`, where it is left out. */
	tapConfirmation?: boolean;
}

/** Where a swiped row has settled: at rest, showing a side's actions, or swiped clear past them. */
export type SwipeValue = 'start' | 'resting' | 'end' | 'startCommitted' | 'endCommitted';

/** The most actions one side takes. */
export const maxActionsPerSide = 3;

// What follows is Compose's `SwipeActions` in numbers. Lengths are pixels, and an
// offset is a logical one: positive is towards the trailing edge.

/** How fast a release is a flick, a second. */
export const flickVelocity = 400;
/** How far a flick has gone for its direction to mean anything. */
export const flickTravel = 12;
/** The point of no return is at least this far past the actions, and never nearer to the far edge than the inset. */
const commitMargin = 48;
const commitInset = 24;
/** And at least this share of the row. */
const commitShare = 0.55;
/** How far back from it a finger comes to undo it. */
export const commitHysteresis = 16;
/** How far a row gives past the last place it rests, as a share of an action's width. */
export const bandShare = 0.5;

/** How far a row goes before letting go runs its action. */
export const commitAt = (reveal: number, width: number): number =>
	Math.min(Math.max(reveal + commitMargin, width * commitShare), Math.max(width - commitInset, reveal));

/** What a side offers a swipe. */
export interface SwipeSide {
	count: number;
	/** How far the row goes to show all of them. */
	reveal: number;
}

export interface SwipeRelease {
	offset: number;
	/** Pixels a second. */
	velocity: number;
	/** Where the row rested when the gesture began. */
	startedAt: SwipeValue;
	start: SwipeSide;
	end: SwipeSide;
	/** Whether it was past the point of no return. */
	committing: boolean;
	/** How far into the reveal a slow release opens it. */
	revealShare: number;
}

/** Where a released swipe goes. */
export function swipeTarget({ offset, velocity, startedAt, start, end, committing, revealShare }: SwipeRelease): SwipeValue {
	if (offset === 0) return 'resting';
	const onStart = offset > 0;
	if (committing) return onStart ? 'startCommitted' : 'endCommitted';
	const { count, reveal } = onStart ? start : end;
	if (!count || !reveal) return 'resting';
	const revealed = onStart ? 'start' : 'end';
	const gone = Math.abs(offset);
	const wasOpen = startedAt === revealed;

	// A flick goes the way it was thrown, and never commits.
	if (Math.abs(velocity) >= flickVelocity && Math.abs(gone - (wasOpen ? reveal : 0)) >= flickTravel) {
		return velocity > 0 === onStart ? revealed : 'resting';
	}
	if (gone >= reveal) return revealed;
	if (wasOpen) return gone <= reveal * (1 - revealShare) ? 'resting' : revealed;
	// Several open once the first is out in full, since they are dealt out one after the other.
	return gone >= (count >= 2 ? reveal / count : reveal * revealShare) ? revealed : 'resting';
}

export interface SwipeStrip {
	/** How much of the strip the row has uncovered. */
	live: number;
	count: number;
	reveal: number;
	gap: number;
	/** The point of no return, or `NaN` on a side with no full swipe. */
	commit: number;
	/** How far a committed row's first action holds the whole strip, 0 to 1. */
	takeover: number;
}

/** A button's width once it has all of it. */
export const fullWidth = ({ count, reveal, gap }: Pick<SwipeStrip, 'count' | 'reveal' | 'gap'>): number => (count ? Math.max(0, reveal / count - gap) : 0);

/** How far a side's other actions have folded away into the first, 0 to 1. */
export function swipeFold({ live, reveal, commit, takeover }: Pick<SwipeStrip, 'live' | 'reveal' | 'commit' | 'takeover'>): number {
	const held = clamp(takeover);
	if (Number.isNaN(commit) || live < reveal) return held;
	return Math.max(commit <= reveal ? 1 : clamp((live - reveal) / (commit - reveal)), held);
}

/**
 * How wide each button is, from the edge in. They are dealt out one after the
 * other up to the reveal. Past it the first takes every pixel the finger adds, and
 * the others shrink to nothing by the point of no return. With no full swipe they
 * share the extra evenly.
 */
export function swipeWidths(strip: SwipeStrip): number[] {
	const { live, count, reveal, gap, commit, takeover } = strip;
	const full = fullWidth(strip);
	const usable = Math.max(0, live - gap);
	return Array.from({ length: count }, (_, index) => {
		if (live < reveal || Number.isNaN(commit)) {
			const held = clamp(takeover);
			const grown = live >= reveal ? Math.max(0, live / count - gap) : clamp(live - index * (full + gap) - gap, 0, full);
			return index === 0 ? grown + (usable - grown) * held : grown * (1 - held);
		}
		const left = 1 - swipeFold(strip);
		return index === 0 ? Math.max(0, usable - (count - 1) * (full + gap) * left) : full * left;
	});
}

/** Ticks as each action reaches its full size under the finger, once each, and says nothing as they shrink. */
export class ActionsDealt {
	readonly #ticker: DetentTicker;
	readonly #counts: () => { each: number; start: number; end: number };
	#side = 0;
	#dealt = 0;
	#hits = 0;

	constructor(ticker: DetentTicker, counts: () => { each: number; start: number; end: number }) {
		this.#ticker = ticker;
		this.#counts = counts;
	}

	/** A gesture begins. What is showing already isn't news. */
	arm(offset: number): void {
		this.#ticker.reset();
		this.#hits = 0;
		this.#ticker.at(0);
		this.#side = Math.sign(offset);
		this.#dealt = this.#reached(offset);
	}
	at(offset: number): void {
		const side = Math.sign(offset);
		if (side !== this.#side) {
			this.#side = side;
			this.#dealt = 0;
		}
		const reached = this.#reached(offset);
		if (reached > this.#dealt) {
			this.#dealt = reached;
			this.#ticker.at(++this.#hits);
		} else if (reached < this.#dealt && Math.abs(offset) <= this.#dealt * this.#counts().each - commitHysteresis) {
			this.#dealt = reached;
		}
	}

	#reached(offset: number): number {
		const { each, start, end } = this.#counts();
		if (each <= 0) return 0;
		return clamp(Math.trunc((Math.abs(offset) + 0.5) / each), 0, offset > 0 ? start : offset < 0 ? end : 0);
	}
}
