import { SvelteMap, SvelteSet } from 'svelte/reactivity';
import { useOverlayHost } from './overlay-host-state.svelte.ts';

/** One thing that wants the reader's attention, and when it may have it. */
export interface OverlayRequest {
	/** Its own among the requests, by which it is remembered as dismissed. */
	id: string;
	/** The highest goes first: a forced update before a welcome, before a request for a review. */
	priority: number;
	/** What must have been shown and dismissed before it. */
	prerequisites?: readonly string[];
	/** How many times the app must have been opened. */
	minSessions?: number;
	/** Whether it can come back once it has been dismissed. */
	repeatable?: boolean;
}

/**
 * Chooses which of several things to show, one at a time: an update, a welcome,
 * what's new. `OverlayHostState` is a stack, for things that go together, and this
 * is for things that never may.
 *
 * ```ts
 * const queue = useOverlayQueue({ sessionCount: visits });
 * queue.request({ id: 'update', priority: 100 }, () => updateRequired);
 * queue.request({ id: 'review', priority: 10, prerequisites: ['welcome'], minSessions: 5 }, () => !reviewed);
 * ```
 * ```svelte
 * <Dialog visible={queue.current?.id === 'review'} onDismissRequest={() => queue.dismiss('review')} …>
 * ```
 */
export class OverlayQueue {
	#requests = new SvelteMap<string, { request: OverlayRequest; condition: () => boolean }>();
	#dismissed = new SvelteSet<string>();
	#sessions: () => number;
	#suppressed: () => boolean;

	/**
	 * @param sessionCount How many times the app has been opened, for a request's `minSessions`.
	 * @param suppressed Whether something is in the way, so that nothing new is shown.
	 */
	constructor(sessionCount: () => number = () => 0, suppressed: () => boolean = () => false) {
		this.#sessions = sessionCount;
		this.#suppressed = suppressed;
	}

	/** Whether something is in the stack, so that nothing new is shown. */
	get suppressed(): boolean {
		return this.#suppressed();
	}

	/** What `current` last answered with nothing in the way. Not state: `suppressed` is what changes. */
	#showing: string | undefined;

	/**
	 * What should be showing: the highest whose condition holds and whose turn has
	 * come. Then it stays until it is dismissed or its condition goes, because a dialog
	 * or a sheet is itself what makes the stack busy.
	 */
	get current(): OverlayRequest | undefined {
		if (this.suppressed) {
			const showing = this.#showing === undefined ? undefined : this.#requests.get(this.#showing);
			return showing && this.#eligible(showing.request) && showing.condition() ? showing.request : undefined;
		}
		let first: OverlayRequest | undefined;
		for (const { request, condition } of this.#requests.values()) {
			if (first && first.priority >= request.priority) continue;
			if (this.#eligible(request) && condition()) first = request;
		}
		this.#showing = first?.id;
		return first;
	}

	#eligible({ id, prerequisites = [], minSessions = 0, repeatable = false }: OverlayRequest): boolean {
		if (!repeatable && this.#dismissed.has(id)) return false;
		return this.#sessions() >= minSessions && prerequisites.every((each) => this.#dismissed.has(each));
	}

	/**
	 * Asks for it to be shown while `condition` holds. Asking again with the same id replaces the first.
	 *
	 * @param request What wants to be shown, and when it may be.
	 * @param condition Whether it is wanted now.
	 */
	request(request: OverlayRequest, condition: () => boolean): void {
		this.#requests.set(request.id, { request, condition });
	}

	/**
	 * Takes a request back, whether or not it has been shown.
	 *
	 * @param id The request's own id.
	 */
	withdraw(id: string): void {
		this.#requests.delete(id);
	}

	/**
	 * The reader is finished with it, however it was closed, and the next can come.
	 *
	 * @param id The request's own id.
	 */
	dismiss(id: string): void {
		this.#dismissed.add(id);
	}

	/**
	 * Forgets that it was dismissed.
	 *
	 * @param id The request's own id.
	 */
	reset(id: string): void {
		this.#dismissed.delete(id);
	}

	/**
	 * @param id The request's own id.
	 */
	wasDismissed(id: string): boolean {
		return this.#dismissed.has(id);
	}
}

/**
 * A queue that waits while a sheet, a dialog or a menu is showing. Call it while
 * a component is being set up.
 *
 * `sessionCount` is how many times the app has been opened, for `minSessions`.
 */
export function useOverlayQueue({ sessionCount = 0 }: { /** How many times the app has been opened, for `minSessions`. */ sessionCount?: number } = {}): OverlayQueue {
	const host = useOverlayHost();
	return new OverlayQueue(
		() => sessionCount,
		() => host.isBusy,
	);
}
