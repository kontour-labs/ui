import { scaled, type HapticEffect, type Haptics } from '@kontour-labs/haptics';
import { clamp } from './clamp.ts';

/**
 * What just happened, from the reader's point of view.
 *
 * A component says an intent rather than an effect, so that what the whole app
 * feels like is decided in one place, and can be changed or silenced there.
 */
export type FeedbackIntent =
	/**
	 * A value was chosen. Nothing in the library says it: it is for a component of
	 * your own with a choice to report and no better word for it.
	 */
	| 'selection'
	/** A control answered a press. */
	| 'tap'
	/** A small step was crossed: a slider's notch, a picker's row. Use a `DetentTicker`. */
	| 'tick'
	/** A control without steps is being dragged. One grain of a texture that follows its speed. */
	| 'scrub'
	/** A drag passed a place the thing will come to rest: a sheet's height, a page, a row's new place. */
	| 'snap'
	/** A switch, a checkbox or a filter was turned on by a press. */
	| 'toggleOn'
	/** The same, turned off. Softer. */
	| 'toggleOff'
	/** An action succeeded. Sparingly, and not on every button. */
	| 'confirm'
	/** An action was refused. */
	| 'reject'
	/** Something with consequences is being asked, and hasn't happened yet. */
	| 'warn'
	/** A press was held long enough to become something else. */
	| 'longPress'
	/** A drag crossed a line, and letting go will now do something. */
	| 'dragThreshold'
	/** It came back out, and letting go no longer will. Softer. */
	| 'dragThresholdBack'
	/** A drag ran into the end of its range. */
	| 'limit'
	/** Two parts of one control met, such as a range's thumbs. Lighter than a wall. */
	| 'bump'
	/** A hold is under way, and holding on will do something. Use a `HoldFeedback`. */
	| 'hold'
	/** A gesture finished and the thing settled in its place. */
	| 'gestureEnd'
	/** A key was struck. */
	| 'keyPress';

/**
 * How much of the hand something is worth: three pulses, lightest first, and two
 * rhythms, which aren't on that scale. The theme plays `defaultEffects`, which are
 * finer than this; it is for a dispatcher of your own that only wants a weight.
 */
export type FeedbackFeel =
	/** A texture going past, or the softer half of a pair. */
	| 'light'
	/** A control answering, or what letting go will do changing. */
	| 'medium'
	/** A press held long enough to mean something. */
	| 'heavy'
	/** It worked. A rhythm. */
	| 'success'
	/** It was refused, or can't be undone. A rhythm. */
	| 'danger';

/** How hard each intent should feel. */
export const feedbackFeels: Readonly<Record<FeedbackIntent, FeedbackFeel>> = {
	selection: 'medium',
	tap: 'medium',
	tick: 'light',
	scrub: 'light',
	snap: 'medium',
	toggleOn: 'medium',
	toggleOff: 'light',
	confirm: 'success',
	reject: 'danger',
	warn: 'danger',
	longPress: 'heavy',
	dragThreshold: 'medium',
	dragThresholdBack: 'light',
	limit: 'medium',
	bump: 'light',
	hold: 'light',
	gestureEnd: 'light',
	keyPress: 'light',
};

/**
 * What the theme plays for each intent. A dispatcher of your own that changes one
 * of them can take the rest from here.
 *
 * The strengths were set by feel on phones, and are Compose's.
 */
export const defaultEffects: Readonly<Record<FeedbackIntent, HapticEffect>> = {
	selection: { kind: 'selection' },
	tap: { kind: 'impact', style: 'light' },
	tick: { kind: 'selection', fine: true },
	// The most a grain is. The drag's speed scales it down.
	scrub: { kind: 'lowTick', strength: 0.6 },
	snap: { kind: 'selection' },
	toggleOn: { kind: 'toggle', on: true },
	toggleOff: { kind: 'toggle', on: false },
	confirm: { kind: 'notification', type: 'success' },
	reject: { kind: 'notification', type: 'error' },
	warn: { kind: 'notification', type: 'warning' },
	longPress: { kind: 'longPress' },
	dragThreshold: { kind: 'threshold', activate: true },
	dragThresholdBack: { kind: 'threshold', activate: false },
	// A dull knock and not a click, because a wall isn't a choice.
	limit: { kind: 'thud', strength: 0.6 },
	bump: { kind: 'impact', style: 'soft', strength: 0.7 },
	// A hold is a rumble. This is for a dispatcher that can't sustain one.
	hold: { kind: 'selection', fine: true, strength: 0.4 },
	gestureEnd: { kind: 'impact', style: 'soft', strength: 0.6 },
	keyPress: { kind: 'keyPress' },
};

/** The one intent with a rumble: faint, and building to under half as the hold nears its end. */
const holdRumble = { from: 0.15, to: 0.45, sharpness: 0.2 };

/**
 * How much physical feedback the app gives: a real setting, and worth offering
 * to the reader. A slider ticking through forty steps is a delight once, and
 * wearing on a long form.
 */
export type HapticsLevel =
	/** Nothing. */
	| 'off'
	/** Outcomes only: a refusal, a threshold, an end stop, a long press. Nothing that reports progress. */
	| 'reduced'
	/** Everything a control does under a finger. */
	| 'standard'
	/** Every intent, `keyPress` included. */
	| 'full';

/** What reports progress rather than an outcome. */
const progress: ReadonlySet<FeedbackIntent> = new Set<FeedbackIntent>([
	'tap',
	'toggleOn',
	'toggleOff',
	'tick',
	'scrub',
	'snap',
	'selection',
	'keyPress',
	'hold',
	'gestureEnd',
	'bump',
]);

export function allows(level: HapticsLevel, intent: FeedbackIntent): boolean {
	switch (level) {
		case 'off':
			return false;
		case 'reduced':
			return !progress.has(intent);
		case 'standard':
			return intent !== 'keyPress';
		case 'full':
			return true;
	}
}

/** Feedback that lasts, started by a dispatcher's `sustain`. */
export interface SustainedFeedback {
	/** How far through it is, 0 to 1. A rumble builds with it. */
	update(progress: number): void;
	/** Ends it. Ending twice is fine. */
	stop(): void;
}

/**
 * What plays an intent. The theme has one, and `<KontourTheme feedback={…}>`
 * takes one of your own, which decides for itself what a `HapticsLevel` means:
 *
 * ```svelte
 * <KontourTheme feedback={{ perform: (intent) => engine.play(intent) }}>
 * ```
 */
export interface FeedbackDispatcher {
	/** Plays `intent` once, at `scale` times its usual strength where one is given, 0 to 1. */
	perform(intent: FeedbackIntent, scale?: number): void;
	/**
	 * Starts `intent` as feedback that lasts, a hold's rumble. One without this has
	 * the intent performed once, as the hold begins.
	 */
	sustain?(intent: FeedbackIntent): SustainedFeedback;
}

export const silence: SustainedFeedback = { update() {}, stop() {} };

/**
 * The theme's dispatcher: each intent's effect on `player`, if `level` allows it.
 * Both are asked for each time, because a theme's can change while it is open.
 */
export function defaultDispatcher(player: () => Haptics, level: () => HapticsLevel): Required<FeedbackDispatcher> {
	return {
		perform(intent, scale) {
			if (!allows(level(), intent)) return;
			const effect = defaultEffects[intent];
			player().play(scale === undefined ? effect : scaled(effect, clamp(scale)));
		},
		sustain(intent) {
			if (!allows(level(), intent)) return silence;
			if (intent !== 'hold') {
				this.perform(intent);
				return silence;
			}
			const { from, to, sharpness } = holdRumble;
			const rumble = player().startRumble({ intensity: from, sharpness });
			return {
				update: (progress) => rumble.update(from + (to - from) * clamp(progress), sharpness),
				stop: () => rumble.stop(),
			};
		},
	};
}
