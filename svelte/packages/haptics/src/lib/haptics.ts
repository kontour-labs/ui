import type { HapticEffect } from './effect.ts';
import type { HapticPattern } from './pattern.ts';
import type { HapticsTrace } from './trace.ts';

/** What a player can play on this device, and how. */
export interface HapticCapability {
	/**
	 * How rich its haptics are: `none` where nothing plays, `basic` for a handful
	 * of fixed kinds, which is the most a browser has, and `rich` for tuned ones.
	 * It isn't how much the reader asked for, which is a `HapticsLevel`.
	 */
	readonly richness: 'none' | 'basic' | 'rich';
	/** Whether an effect's strength is felt finely. In a browser it is only length. */
	readonly honoursStrength: boolean;
	/** What a rumble is: nothing, a run of short pulses, or a true vibration. */
	readonly rumble: 'none' | 'pulsed' | 'continuous';
	/** Lines for a person reading them, on what was found and why. Not for parsing. */
	readonly details?: readonly string[];
}

/** How a rumble feels. */
export interface RumbleOptions {
	/** How strong, 0 to 1. */
	intensity?: number;
	/** How buzzy rather than dull, 0 to 1. A browser can't say so, and ignores it. */
	sharpness?: number;
	/**
	 * How long it may go without an `update`, in milliseconds. It is a lease: a
	 * caller that forgets a rumble leaves a phone buzzing for this long at most.
	 */
	timeout?: number;
}

/** A continuous haptic, started by `Haptics.startRumble`. */
export interface Rumble {
	/** Whether it is still going: false once stopped, or once its time ran out. */
	readonly isActive: boolean;
	/** Changes how strong and how sharp it is, and renews its lease. Every frame is fine. */
	update(intensity: number, sharpness: number): void;
	/** Stops it. Stopping twice is fine. */
	stop(): void;
}

/**
 * Plays haptics. `WebHaptics` is the browser's, `noHaptics` plays nothing, and
 * `RecordingHaptics` writes down what it was asked, for a test.
 *
 * **Nothing here limits the rate.** Each new haptic cuts off the last, so one a
 * frame is a buzz, and which of a stream to drop depends on what the stream is.
 * `@kontour-labs/ui` keeps its own 80ms apart.
 */
export interface Haptics {
	/** What this device can play. */
	readonly capability: HapticCapability;
	/** What it has done, counted, where it keeps a record. A `TracingHaptics` does. */
	readonly trace?: HapticsTrace;
	/** Plays one effect, or a whole pattern, now. */
	play(what: HapticEffect | HapticPattern): void;
	/** Starts a rumble: `intensity` and `sharpness` are 0.3 and `timeout` ten seconds unless given. */
	startRumble(options?: RumbleOptions): Rumble;
	/** Stops anything this is playing: rumbles, and the rest of a pattern. */
	cancel(): void;
}

export const defaultRumble = { intensity: 0.3, sharpness: 0.3, timeout: 10_000 } as const;

/** A rumble that was never going to play. */
export const stoppedRumble: Rumble = { isActive: false, update() {}, stop() {} };

/** Plays nothing, and says so: for screenshots, and for a device kept quiet. */
export const noHaptics: Haptics = {
	capability: { richness: 'none', honoursStrength: false, rumble: 'none' },
	play() {},
	startRumble: () => stoppedRumble,
	cancel() {},
};
