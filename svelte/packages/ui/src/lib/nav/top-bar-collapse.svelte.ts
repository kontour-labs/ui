import { untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { holdStyle } from '../foundation/scroller.ts';

/** What a bar and the scroll behind it need of the state, and an app doesn't. */
interface InnerCollapse {
	/** The box `topBarCollapse` is on, or nothing where the bar finds its own. */
	scroller: HTMLElement | undefined;
	progress: number;
	openHeight: number;
}

let inside!: (state: TopBarCollapseState) => InnerCollapse;

/**
 * How far a `large` or a `hero` bar has collapsed, following the page's scroll.
 *
 * ```svelte
 * const collapse = new TopBarCollapseState();
 *
 * <TopBar barStyle="large" label="Departures" collapseState={collapse} />
 * ```
 *
 * The bar follows whatever scrolls it by itself: the document, or the box it is
 * in. Put `topBarCollapse(collapse)` on a list that scrolls beside the bar.
 */
export class TopBarCollapseState {
	#progress = $state(0);
	#openHeight = $state(0);
	#scroller = $state.raw<HTMLElement>();

	/** How far it has collapsed, from 0 open to 1. Reading it runs with every frame of a scroll, so read it for little. */
	get progress(): number {
		return this.#progress;
	}

	/** How tall the bar is open, in pixels, with what the system keeps above it. 0 until it is measured. */
	get openHeight(): number {
		return this.#openHeight;
	}

	static {
		inside = (state) => ({
			get scroller() {
				return state.#scroller;
			},
			set scroller(it) {
				state.#scroller = it;
			},
			get progress() {
				return state.#progress;
			},
			set progress(it) {
				state.#progress = it;
			},
			get openHeight() {
				return state.#openHeight;
			},
			set openHeight(it) {
				state.#openHeight = it;
			},
		});
	}
}

export const innerCollapse = (state: TopBarCollapseState): InnerCollapse => inside(state);

/**
 * Says that this is the list a bar collapses with, where the list scrolls by
 * itself and the bar is above it rather than in it:
 *
 * ```svelte
 * <TopBar barStyle="large" label="Departures" collapseState={collapse} />
 * <div class="list" {@attach topBarCollapse(collapse)}>…</div>
 * ```
 *
 * It has to come straight after the bar, in a column. It is then laid out from
 * the top of the bar, with as much padding as the bar is tall, so that it is as
 * big however far the bar has collapsed. One that grew as the bar shrank would
 * run out of scroll near its end, and shake there.
 *
 * @param state The bar's own, the one it has as its `collapseState`.
 */
export const topBarCollapse =
	(state: TopBarCollapseState): Attachment<HTMLElement> =>
	(element) => {
		const inner = innerCollapse(state);
		inner.scroller = element;
		const { marginTop, paddingTop } = getComputedStyle(element);
		$effect(() => {
			const open = state.openHeight;
			if (!open) return;
			return holdStyle(element, {
				marginTop: `${parseFloat(marginTop) - open}px`,
				paddingTop: `${parseFloat(paddingTop) + open}px`,
			});
		});
		return () => {
			if (untrack(() => inner.scroller) === element) inner.scroller = undefined;
		};
	};

/**
 * How far along a bar is, from 0 to 1, for one that is told with
 * `collapseProgress` rather than given a state: `scrolled` over the `distance` it
 * collapses in, which is what a `large` bar's own usually is.
 *
 * @param scrolled How far the content has scrolled, in pixels.
 * @param distance How much scrolling collapses the bar all the way, in pixels.
 */
export function collapseProgress(scrolled: number, distance = 56): number {
	return distance <= 0 ? 0 : Math.min(1, Math.max(0, scrolled / distance));
}
