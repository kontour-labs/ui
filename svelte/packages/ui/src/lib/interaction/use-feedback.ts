import { getContext, setContext } from 'svelte';
import { WebHaptics, type Haptics } from '@kontour-labs/haptics';
import {
	defaultDispatcher,
	silence,
	type FeedbackDispatcher,
	type FeedbackIntent,
	type HapticsLevel,
	type SustainedFeedback,
} from './feedback.ts';

/**
 * The theme's physical feedback: what `useFeedback()` returns.
 *
 * Everything here keeps two rules, so that a component needn't:
 *
 * - **A hover plays nothing.** A pointer passing over something isn't the hand
 *   doing anything, so the same handler can serve a hover and a drag.
 * - **What comes in streams is thinned.** A tap, a toggle, a tick and a scrub
 *   wait their turn after whatever was last felt, anywhere in the app, because
 *   closer together they are one buzz. An outcome always plays.
 */
export interface Feedback {
	/** A press that changed something. */
	tap(): void;
	/** A switch, a checkbox or a filter pressed. Call it with the value it is changing to. */
	toggle(on: boolean): void;
	/**
	 * Anything else that happens once. `scale` is a share of its usual strength,
	 * 0 to 1. Says whether it was passed on to be played.
	 */
	perform(intent: FeedbackIntent, scale?: number): boolean;
	/** Starts feedback that lasts. A `HoldFeedback` does this, and is sure to stop it. */
	sustain(intent: FeedbackIntent): SustainedFeedback;
	/** The theme's `hapticsLevel`, for haptics an app plays itself, which it doesn't filter. */
	readonly level: HapticsLevel;
	/** The player underneath, for an effect with no intent. No level, rate or hover is asked there. */
	readonly haptics: Haptics;
}

/** The shortest time between two that come in streams, in milliseconds. `DetentTicker` says why. */
export const minimumInterval = 80;
/** A texture's grains may come closer: running together at speed is how a fast drag feels fast. */
export const minimumGrainInterval = 50;

const streams: ReadonlySet<FeedbackIntent> = new Set<FeedbackIntent>(['tap', 'tick', 'scrub', 'toggleOn', 'toggleOff']);

/** Whether the rate limit may drop an intent. Not the same as how light it feels: a tap isn't light. */
export const arrivesInStreams = (intent: FeedbackIntent): boolean => streams.has(intent);

/**
 * One limit for everything under a theme. A hand doesn't feel components: a
 * slider's tick and a chip's tap 40ms later are one rattle to it.
 */
export class FeedbackFloor {
	readonly #now: () => number;
	#last = -Infinity;

	constructor(now: () => number = () => performance.now()) {
		this.#now = now;
	}

	/**
	 * Whether `intent` may play now. An outcome always may, and is remembered like
	 * the rest: a tick a frame after a wall's knock would restart the motor, and
	 * cut the knock short.
	 */
	claim(intent: FeedbackIntent): boolean {
		const now = this.#now();
		if (arrivesInStreams(intent) && now - this.#last < (intent === 'scrub' ? minimumGrainInterval : minimumInterval)) return false;
		this.#last = now;
		return true;
	}
}

/**
 * Whether the event being handled now is a pointer passing over something, with
 * nothing pressed. A finger is always pressed; a mouse and a pen held over the
 * screen are not.
 *
 * `window.event` is what the browser is handling, whichever component's handler
 * it is in. Outside one (a timer, an animation landing) there is none, and the
 * haptic plays: one that can't be placed is better than a drag gone quiet.
 */
function hovering(): boolean {
	const event = typeof window === 'undefined' ? undefined : (window.event as Partial<PointerEvent> | undefined);
	// No `drag…` event: a file carried over a drop zone is held, whatever `buttons` says.
	return event?.buttons === 0 && /^(pointer|mouse)(move|over|out|enter|leave)$/.test(event.type ?? '');
}

/** What a theme was given, where `undefined` means "whatever is round it". */
export interface FeedbackChoices {
	hapticsLevel?: HapticsLevel;
	feedback?: FeedbackDispatcher;
	haptics?: Haptics;
}

export class FeedbackContext implements Feedback {
	readonly #choices: FeedbackChoices;
	readonly #outer: FeedbackContext | undefined;
	readonly #floor: FeedbackFloor;
	readonly #default = defaultDispatcher(
		() => this.haptics,
		() => this.level,
	);
	#own: Haptics | undefined;

	constructor(choices: FeedbackChoices = {}, outer?: FeedbackContext, floor?: FeedbackFloor) {
		this.#choices = choices;
		this.#outer = outer;
		// A theme inside a theme shares the limit: there is still only one hand.
		this.#floor = floor ?? (outer ? outer.#floor : new FeedbackFloor());
	}

	get level(): HapticsLevel {
		return this.#choices.hapticsLevel ?? this.#outer?.level ?? 'standard';
	}

	get haptics(): Haptics {
		return this.#choices.haptics ?? this.#outer?.haptics ?? (this.#own ??= new WebHaptics());
	}

	get #dispatcher(): FeedbackDispatcher {
		return this.#given ?? this.#default;
	}

	get #given(): FeedbackDispatcher | undefined {
		return this.#choices.feedback ?? (this.#outer ? this.#outer.#given : undefined);
	}

	tap(): void {
		this.perform('tap');
	}

	toggle(on: boolean): void {
		this.perform(on ? 'toggleOn' : 'toggleOff');
	}

	perform(intent: FeedbackIntent, scale?: number): boolean {
		if (hovering() || !this.#floor.claim(intent)) return false;
		this.#dispatcher.perform(intent, scale);
		return true;
	}

	sustain(intent: FeedbackIntent): SustainedFeedback {
		if (hovering()) return silence;
		const dispatcher = this.#dispatcher;
		if (dispatcher.sustain) return dispatcher.sustain(intent);
		dispatcher.perform(intent);
		return silence;
	}
}

const key = Symbol('kontour-feedback');

export function enclosingFeedback(): FeedbackContext | undefined {
	return getContext<FeedbackContext | undefined>(key);
}

export function provideFeedback(feedback: FeedbackContext): void {
	setContext(key, feedback);
}

/**
 * The theme's physical feedback, for a control to answer the hand with. Call it
 * while the component is being set up, as with any context.
 *
 * ```ts
 * const feedback = useFeedback();
 *
 * function change(on: boolean) {
 * 	feedback.toggle(on);
 * 	checked = on;
 * }
 * ```
 *
 * A plain press says nothing: a button is answered by what it does.
 */
export function useFeedback(): Feedback {
	const feedback = enclosingFeedback();
	if (!feedback) {
		throw new Error('No KontourTheme found. Wrap your app in <KontourTheme>, usually in the root +layout.svelte: haptics are played through it.');
	}
	return feedback;
}
