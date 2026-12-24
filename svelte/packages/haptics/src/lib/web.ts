import { audible, unit, type HapticEffect } from './effect.ts';
import { defaultRumble, stoppedRumble, type HapticCapability, type Haptics, type Rumble, type RumbleOptions } from './haptics.ts';
import type { HapticPattern } from './pattern.ts';
import { effectVibration, mostEntries, patternVibration, rumblePeriod, rumbleVibration } from './vibration.ts';

/** The least time between two changes to a rumble, each of which restarts the motor. */
const rumbleStep = 100;
/** As long as a browser's array allows. */
const longestRumble = (mostEntries / 2) * rumblePeriod;

/**
 * The haptics of this browser: the Vibration API, where there is one.
 *
 * Chrome has it on Android. Safari never has, on any device, and Firefox took it out in
 * 129, so nothing plays in either, nor on the server. A desktop browser may have it and no motor to run. A
 * browser also ignores it until the reader has touched the page once.
 */
export class WebHaptics implements Haptics {
	readonly #available = typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function';
	readonly #rumbles = new Set<WebRumble>();

	get capability(): HapticCapability {
		return this.#available
			? {
					richness: 'basic',
					honoursStrength: false,
					rumble: 'pulsed',
					details: ['Vibration API: yes', 'Strength becomes length; a rumble is a run of short pulses'],
				}
			: { richness: 'none', honoursStrength: false, rumble: 'none', details: ['Vibration API: none (Safari and Firefox have none on any device)'] };
	}

	play(what: HapticEffect | HapticPattern): void {
		if (!this.#available) return;
		if ('events' in what) {
			const entries = patternVibration(what);
			if (entries.length > 0) vibrate(entries);
		} else if (audible(what)) {
			vibrate(effectVibration(what));
		}
	}

	startRumble({ intensity = defaultRumble.intensity, timeout = defaultRumble.timeout }: RumbleOptions = {}): Rumble {
		if (!this.#available) return stoppedRumble;
		// Those whose lease ran out with nobody stopping them, let go of here.
		for (const rumble of this.#rumbles) if (!rumble.isActive) this.#rumbles.delete(rumble);
		const rumble: WebRumble = new WebRumble(Math.min(longestRumble, Math.max(rumbleStep, timeout)), intensity, () => this.#rumbles.delete(rumble));
		this.#rumbles.add(rumble);
		return rumble;
	}

	cancel(): void {
		for (const rumble of [...this.#rumbles]) rumble.stop();
		if (this.#available) vibrate(0);
	}
}

/**
 * A run of pulses that ends by itself after its lease, with no timer: the browser
 * plays the whole array and stops. An update hands it a fresh one.
 */
class WebRumble implements Rumble {
	readonly #length: number;
	readonly #ended: () => void;
	#issuedAt = 0;
	#stopped = false;

	constructor(length: number, intensity: number, ended: () => void) {
		this.#length = length;
		this.#ended = ended;
		this.#issue(intensity);
	}

	get isActive(): boolean {
		return !this.#stopped && performance.now() - this.#issuedAt < this.#length;
	}

	update(intensity: number): void {
		// One whose lease has run out stays ended. Its own pulses are over, so what
		// is playing now, if anything is, is somebody else's.
		if (!this.isActive) this.#end();
		else if (performance.now() - this.#issuedAt >= rumbleStep) this.#issue(intensity);
	}

	stop(): void {
		if (this.isActive) vibrate(0);
		this.#end();
	}

	#issue(intensity: number): void {
		this.#issuedAt = performance.now();
		vibrate(rumbleVibration(unit(intensity), this.#length));
	}

	#end(): void {
		this.#stopped = true;
		this.#ended();
	}
}

/** `0` stops whatever is playing. A browser may refuse, which is nothing to report. */
function vibrate(pattern: number | number[]): void {
	try {
		navigator.vibrate(pattern);
	} catch {
		// As silent as a device without a motor.
	}
}
