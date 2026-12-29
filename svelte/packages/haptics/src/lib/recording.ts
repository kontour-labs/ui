import { unit, type HapticEffect } from './effect.ts';
import { defaultRumble, type HapticCapability, type Haptics, type Rumble, type RumbleOptions } from './haptics.ts';
import type { HapticPattern } from './pattern.ts';

/** One thing a `RecordingHaptics` was asked to do. An `id` tells one rumble from another. */
export type HapticRecord =
	| { readonly kind: 'played'; readonly effect: HapticEffect }
	| { readonly kind: 'patternPlayed'; readonly pattern: HapticPattern }
	| { readonly kind: 'rumbleStarted'; readonly id: number; readonly intensity: number; readonly sharpness: number }
	| { readonly kind: 'rumbleUpdated'; readonly id: number; readonly intensity: number; readonly sharpness: number }
	| { readonly kind: 'rumbleStopped'; readonly id: number }
	| { readonly kind: 'cancelled' };

/**
 * Plays nothing and writes down everything it was asked to do, in order, for a
 * test to read back.
 *
 * ```ts
 * const player = new RecordingHaptics();
 * player.play({ kind: 'tick' });
 * expect(player.records).toEqual([{ kind: 'played', effect: { kind: 'tick' } }]);
 * ```
 *
 * `<KontourTheme haptics={player}>` reads back what a screen plays.
 *
 * An effect is recorded as it was passed. A rumble's strength is recorded as it
 * would play, and its lease isn't timed: a test that wants one stopped stops it.
 */
export class RecordingHaptics implements Haptics {
	readonly capability: HapticCapability;
	#records: HapticRecord[] = [];
	#nextRumble = 0;

	/**
	 * `capability` is what it says it can do: everything, unless told otherwise.
	 *
	 * @param capability What it answers for `capability`, for a test of what is done on a poorer device.
	 */
	constructor(capability: HapticCapability = { richness: 'rich', honoursStrength: true, rumble: 'continuous', details: ['recording'] }) {
		this.capability = capability;
	}

	/** Everything asked of it so far, oldest first. */
	get records(): readonly HapticRecord[] {
		return [...this.#records];
	}

	/** Forgets `records`. */
	clear(): void {
		this.#records = [];
	}

	play(what: HapticEffect | HapticPattern): void {
		this.#records.push('events' in what ? { kind: 'patternPlayed', pattern: what } : { kind: 'played', effect: what });
	}

	startRumble({ intensity = defaultRumble.intensity, sharpness = defaultRumble.sharpness }: RumbleOptions = {}): Rumble {
		const id = this.#nextRumble++;
		const record = (entry: HapticRecord) => this.#records.push(entry);
		record({ kind: 'rumbleStarted', id, intensity: unit(intensity), sharpness: unit(sharpness) });
		let isActive = true;
		return {
			get isActive() {
				return isActive;
			},
			update(intensity, sharpness) {
				if (isActive) record({ kind: 'rumbleUpdated', id, intensity: unit(intensity), sharpness: unit(sharpness) });
			},
			stop() {
				if (!isActive) return;
				isActive = false;
				record({ kind: 'rumbleStopped', id });
			},
		};
	}

	cancel(): void {
		this.#records.push({ kind: 'cancelled' });
	}
}
