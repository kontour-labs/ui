/** How heavy an impact is. These are UIKit's five, by name. */
export type ImpactStyle =
	/** A small, light object. */
	| 'light'
	/** The default. */
	| 'medium'
	/** A large, heavy object. */
	| 'heavy'
	/** A collision with something that gives a little. */
	| 'soft'
	/** A collision with something that doesn't give at all. */
	| 'rigid';

/** What a notification reports. */
export type NotificationType =
	/** It worked. */
	| 'success'
	/** It needs care, or something with consequences is about to be asked. */
	| 'warning'
	/** It failed. */
	| 'error';

/**
 * One of the building blocks, named after Android's own. They are the only
 * effects a `HapticPattern` can hold, because they are the only ones every
 * platform Kontour runs on can put on a timeline.
 */
export interface HapticPrimitive {
	/** Which building block it is. */
	readonly kind:
		/** The shortest, crispest tap there is: a texture, a detent going past. */
		| 'tick'
		/** A tick with the treble taken out: deeper and softer. */
		| 'lowTick'
		/** A firm, short press: a button's click. */
		| 'click'
		/** A low, heavy knock, as of something hitting a wall. */
		| 'thud'
		/** A short whirl that rises and falls. */
		| 'spin'
		/** A quick swell, up to full. */
		| 'quickRise'
		/** A slow swell, up to a little under full. */
		| 'slowRise'
		/** A quick fade from full to nothing. */
		| 'quickFall';
	/** How strong, 0 to 1, and 1 where it is left out. */
	readonly strength?: number;
}

/**
 * One haptic, named by what it is rather than how it is made. It is plain data:
 *
 * ```ts
 * haptics.play({ kind: 'impact', style: 'soft', strength: 0.6 });
 * ```
 *
 * A primitive is a building block. The rest say what happened.
 *
 * **`strength` is 0 to 1**, and is clamped when the effect is played rather than
 * checked when it is made. At 0.001 or less nothing plays at all. A browser has
 * no strength, only length, so there a softer effect is a shorter one.
 */
export type HapticEffect =
	| HapticPrimitive
	/**
	 * A selection moved: a picker's row, a slider's step. `fine` is for a texture
	 * of many small steps, and is left out for a few large ones.
	 */
	| { readonly kind: 'selection'; readonly fine?: boolean; readonly strength?: number }
	/** Something struck, of the weight `style` names: `medium` where it is left out. */
	| { readonly kind: 'impact'; readonly style?: ImpactStyle; readonly strength?: number }
	/** An outcome: something succeeded, needs care, or failed. */
	| { readonly kind: 'notification'; readonly type: NotificationType; readonly strength?: number }
	/** A switch, a checkbox or a filter flipped. On and off feel different. */
	| { readonly kind: 'toggle'; readonly on: boolean; readonly strength?: number }
	/**
	 * A drag crossed a threshold. Going in, `activate`, is what letting go will
	 * now do; coming back out is softer.
	 */
	| { readonly kind: 'threshold'; readonly activate: boolean; readonly strength?: number }
	/** A press held long enough to become something else. */
	| { readonly kind: 'longPress'; readonly strength?: number }
	/** A key struck. */
	| { readonly kind: 'keyPress'; readonly strength?: number };

/**
 * The same effect at `factor` times its strength: a texture that follows how
 * fast a finger moves, say.
 *
 * ```ts
 * haptics.play(scaled({ kind: 'lowTick', strength: 0.6 }, speed));
 * ```
 *
 * @param effect The haptic to change. It is left as it was, and one with no strength counts as 1.
 * @param factor What to multiply the strength by.
 */
export function scaled<Effect extends HapticEffect>(effect: Effect, factor: number): Effect {
	return { ...effect, strength: (effect.strength ?? 1) * factor };
}

/** A 0 to 1 value as it is played: clamped, and `NaN` as 0. */
export const unit = (value: number): number => (Number.isNaN(value) ? 0 : Math.min(1, Math.max(0, value)));

/** An effect's strength as it is played. */
export const level = (effect: HapticEffect): number => unit(effect.strength ?? 1);

/** Whether an effect is strong enough to play at all: a slider at rest isn't. */
export const audible = (effect: HapticEffect): boolean => level(effect) > 0.001;
