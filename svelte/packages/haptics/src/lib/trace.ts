import type { HapticEffect } from './effect.ts';
import type { HapticCapability, Haptics, Rumble, RumbleOptions } from './haptics.ts';
import type { HapticPattern } from './pattern.ts';

/**
 * What a player has done, counted: for a diagnostics page, when a haptic that
 * should have been felt was not.
 *
 * No platform says whether a motor moved, so the only question that can be
 * answered is how far a request got. Read the counters before and after the
 * haptics go quiet: the first that stops rising is where they stopped.
 */
export class HapticsTrace {
	/** How many lines `log` keeps. */
	static readonly logLength: number = 50;

	readonly #counts = new Map<string, number>();
	readonly #lines: string[] = [];

	/** Every counter so far, in the order each was first counted. */
	get counters(): ReadonlyMap<string, number> {
		return new Map(this.#counts);
	}

	/** The last notable events, oldest first. */
	get log(): readonly string[] {
		return [...this.#lines];
	}

	/**
	 * Counts one `step`.
	 *
	 * @param step The name of the counter to add one to.
	 */
	count(step: string): void {
		this.#counts.set(step, (this.#counts.get(step) ?? 0) + 1);
	}

	/**
	 * Writes a notable event to `log`, and counts it under `step` if there is one.
	 *
	 * @param message What happened, as a line of the log.
	 * @param step The name of a counter to add one to as well.
	 */
	note(message: string, step?: string): void {
		if (step !== undefined) this.count(step);
		if (this.#lines.length === HapticsTrace.logLength) this.#lines.shift();
		this.#lines.push(message);
	}

	/** Forgets everything. */
	clear(): void {
		this.#counts.clear();
		this.#lines.length = 0;
	}

	/** The counters and the log as plain text, to copy into a report. */
	describe(): string {
		const counts = [...this.#counts].map(([step, times]) => `${step}: ${times}\n`);
		const lines = this.#lines.map((line) => `${line}\n`);
		return [...counts, ...(lines.length > 0 ? ['---\n', ...lines] : [])].join('');
	}
}

/**
 * Counts every call into `trace`, and passes it on.
 *
 * ```svelte
 * <KontourTheme haptics={new TracingHaptics(new WebHaptics())}>
 * ```
 */
export class TracingHaptics implements Haptics {
	readonly trace: HapticsTrace;
	readonly #delegate: Haptics;

	/**
	 * Give two of them one `trace` to count both into it.
	 *
	 * @param delegate What plays the haptics.
	 * @param trace Where to count them. One of its own, where it is left out.
	 */
	constructor(delegate: Haptics, trace: HapticsTrace = new HapticsTrace()) {
		this.#delegate = delegate;
		this.trace = trace;
	}

	/** What the player underneath counted, if it keeps a trace. */
	get platformTrace(): HapticsTrace | undefined {
		return this.#delegate.trace;
	}

	get capability(): HapticCapability {
		return this.#delegate.capability;
	}

	play(what: HapticEffect | HapticPattern): void {
		this.trace.count(`play ${'events' in what ? 'pattern' : what.kind}`);
		this.#delegate.play(what);
	}

	startRumble(options?: RumbleOptions): Rumble {
		this.trace.count('rumble start');
		return this.#delegate.startRumble(options);
	}

	cancel(): void {
		this.trace.count('cancel');
		this.#delegate.cancel();
	}
}
