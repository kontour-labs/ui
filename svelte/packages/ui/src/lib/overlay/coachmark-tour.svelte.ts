import { getAllContexts, mount, unmount, untrack } from 'svelte';
import { SvelteMap } from 'svelte/reactivity';
import type { IconSource } from '../icons/icon-data.ts';
import type { Shape } from '../theme/css.ts';
import type { Tone } from '../theme/tone.ts';
import type { OverlayAlignment, OverlaySide, Rect } from './anchoring.ts';
import CoachmarkSpotlight from './CoachmarkSpotlight.svelte';
import { useOverlayHost } from './overlay-host-state.svelte.ts';
import { boundsOf } from './written-in.ts';

/**
 * How a tour goes from one step to the next. The page is dimmed once, from the
 * first to the last, whichever it is.
 *
 * - `morph`: the mark shrinks into a ball, the ball goes to the next control, and
 *   grows into the next mark there.
 * - `fade`: one fades out as the other fades in. Every tour does this where the
 *   reader has asked for less motion.
 */
export type CoachmarkTransition = 'morph' | 'fade';

/**
 * Where Skip goes: given the step showing and the tour's steps in order, the step to
 * go to, or `null` to end the tour. `CoachmarkSkip.toLast`, `CoachmarkSkip.end` and
 * `CoachmarkSkip.to('saved')` are the usual ones.
 *
 * It only goes forwards. A rule that names the step showing, one before it, or one
 * the tour doesn't have, gives that step no Skip.
 */
export type CoachmarkSkip = (from: string, steps: readonly string[]) => string | null;

/** The ways out of a tour partway that most want. */
export const CoachmarkSkip = {
	/** On to the last step, whose Done is the tour's own way out. */
	toLast: ((_from, steps) => steps.at(-1) ?? null) as CoachmarkSkip,
	/** Ends the tour there and then. The last step has no Skip of its own, since its Done does that already. */
	end: (() => null) as CoachmarkSkip,
	/** On to `step`, offered only on the steps before it. */
	to: (step: string): CoachmarkSkip => () => step,
};

/** What a tour of coachmarks can be given. */
export interface CoachmarkTourOptions {
	/** How it goes from one step to the next. `morph` where it is left out. */
	transition?: CoachmarkTransition;
	/**
	 * Whether a press on the dimmed page, or Escape, ends the tour. The reader asked for
	 * it, and one stray press would lose the rest, so its way out is its own: Done, or Skip.
	 */
	dismissible?: boolean;
	/** Whether its marks offer Skip, which goes where `skipTo` says. */
	showSkip?: boolean;
	/** Where Skip goes. On to the last step where it is left out. */
	skipTo?: CoachmarkSkip;
	/**
	 * Takes the reader to where a step is, told each as the tour comes to it. A step is
	 * waited for until this has finished, and for a moment after. Leave it out for a tour of one page.
	 */
	navigate?: (step: string) => void | Promise<unknown>;
}

/** What a step says, and how. */
export interface StepWords {
	id: string;
	title: string;
	message: string;
	icon?: IconSource;
	tone: Tone;
}
/** Where a step's hole is, and its bubble by it. */
export interface StepPlace {
	side: OverlaySide;
	alignment: OverlayAlignment;
	padding: number;
	shape: Shape;
}

/** A step that is on the page. One without a `place` points at nothing. */
export class TourStep {
	readonly element: HTMLElement;
	words = $state.raw<StepWords>(undefined!);
	place = $state.raw<StepPlace>();
	/** Its bubble as it was last placed, and the light round its control, both in the host. */
	bubble: Rect | undefined;
	hole: Rect | undefined;

	constructor(element: HTMLElement, words: StepWords, place?: StepPlace) {
		this.element = element;
		this.words = words;
		this.place = place;
	}

	bounds(): Rect | undefined {
		return this.place && boundsOf(this.element);
	}
	/** One that is hidden, in a menu for a narrower window, is as good as not there. */
	get ready(): boolean {
		return this.element.isConnected && (!this.place || this.bounds() !== undefined);
	}
}

/** What only the tour's own parts may do with it. */
interface Inner {
	readonly order: readonly string[];
	readonly options: CoachmarkTourOptions;
	/** Whether `navigate` is still on its way. */
	readonly travelling: boolean;
	register(step: TourStep, contexts: Map<unknown, unknown>): () => void;
	/** The step that is on the page by that name, once there is one to be seen. */
	find(id: string): TourStep | undefined;
	has(step: TourStep): boolean;
	/** The index Skip goes to from the one at `at`: a later step's, the count for the end, or nothing. */
	skipsTo(at: number): number | undefined;
	/** Goes on from a step that didn't turn up, the way the reader was going. */
	passOver(id: string): void;
}
let inside: (tour: CoachmarkTour) => Inner;

/**
 * A walk through several steps, in order: controls with a `coachmarkStep`, and
 * `CoachmarkStep`s that point at nothing. Make it while a component is being set up,
 * above every page it visits, and start it from a button.
 *
 * ```ts
 * const tour = new CoachmarkTour(['welcome', 'plan', 'saved']);
 * ```
 * ```svelte
 * <CoachmarkStep {tour} id="welcome" title="Welcome aboard" message="A minute’s tour of the app." />
 * <IconButton
 * 	icon={IconBookmark}
 * 	aria-label="Saved trips"
 * 	{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.' })}
 * />
 * <Button onclick={() => tour.start()}>Show me around</Button>
 * ```
 *
 * The tour has only the order. Each step's words are where its control is, which is
 * where they are kept right when that changes. The page is out of reach while it runs,
 * the lit control as well.
 *
 * A step that isn't in view is scrolled to. One that isn't on the page is waited for,
 * a second and a half, and then passed over the way the reader was going.
 *
 * The options are read as they are needed: for ones that change, give an object
 * with getters.
 */
export class CoachmarkTour {
	readonly #order: readonly string[];
	readonly #options: CoachmarkTourOptions;
	readonly #steps = new SvelteMap<string, readonly TourStep[]>();
	#index = $state(-1);
	#finished = $state(false);
	#heading: 1 | -1 = 1;
	#trip: object | undefined;
	#contexts: Map<unknown, unknown> | undefined;
	#mounted: { spotlight: object; home: HTMLElement } | undefined;

	static {
		inside = (tour) => ({
			order: tour.#order,
			options: tour.#options,
			get travelling() {
				return tour.#trip !== undefined;
			},
			register(step, contexts) {
				const { id } = step.words;
				const others = () => (tour.#steps.get(id) ?? []).filter((each) => each !== step);
				tour.#steps.set(id, [...others(), step]);
				tour.#contexts = contexts;
				if (tour.isRunning) tour.#light(step);
				return () => {
					const left = others();
					if (left.length) tour.#steps.set(id, left);
					else tour.#steps.delete(id);
				};
			},
			find: (id) => tour.#steps.get(id)?.findLast((each) => each.ready),
			has: (step) => tour.#steps.get(step.words.id)?.includes(step) ?? false,
			skipsTo: (at) => tour.#skipsTo(at),
			passOver(id) {
				if (tour.current !== id) return;
				if (tour.#heading < 0 && tour.hasPrevious) tour.#go(tour.#index - 1, -1);
				else tour.next();
			},
		});
	}

	/**
	 * @param steps The id of each step, in the order they come. One that no control has is passed over.
	 */
	constructor(steps: readonly string[], options: CoachmarkTourOptions = {}) {
		this.#order = [...steps];
		this.#options = options;
		// It goes with the component that made it, and there is nothing left to walk it.
		$effect(() => () => {
			if (this.#mounted) void unmount(this.#mounted.spotlight);
			this.#mounted?.home.remove();
			this.#mounted = undefined;
		});
	}

	/** Which step is showing, or -1 while the tour isn't running. */
	get index(): number {
		return this.#index;
	}
	/** Whether it has been through to its end, which one that hasn't been started has not. */
	get isFinished(): boolean {
		return this.#finished;
	}
	/** Whether a step is showing, or on its way. */
	get isRunning(): boolean {
		return this.#index >= 0;
	}
	/** The step that is showing. */
	get current(): string | undefined {
		return this.#order[this.#index];
	}
	/** Counted from 1, for "2 of 4". */
	get position(): number {
		return this.#index + 1;
	}
	get count(): number {
		return this.#order.length;
	}
	get hasPrevious(): boolean {
		return this.#index > 0;
	}
	get hasNext(): boolean {
		return this.#index < this.#order.length - 1;
	}

	/** Starts it at the first step, finished or not. */
	start(): void {
		if (!this.#order.length) return;
		this.#finished = false;
		this.#go(0, 1);
	}

	/** On to the next, or from the last to the end. */
	next(): void {
		if (this.hasNext) this.#go(this.#index + 1, 1);
		else this.finish();
	}

	/** Back a step. Nothing on the first. */
	previous(): void {
		if (this.hasPrevious) this.#go(this.#index - 1, -1);
	}

	/** Past the rest, to where `skipTo` says. Nothing where that is nowhere further on. */
	skip(): void {
		const to = this.#skipsTo(this.#index);
		if (to === undefined) return;
		if (to === this.count) this.finish();
		else this.#go(to, 1);
	}

	/**
	 * On to `step`, past those between. Nothing for one that isn't further on.
	 *
	 * @param step The id of the step to go to.
	 */
	skipTo(step: string): void {
		const to = this.#order.indexOf(step);
		if (this.isRunning && to > this.#index) this.#go(to, 1);
	}

	/** Ends it, wherever it is. */
	finish(): void {
		this.#index = -1;
		this.#finished = true;
		this.#trip = undefined;
	}

	#skipsTo(at: number): number | undefined {
		const from = this.#order[at];
		if (from === undefined) return undefined;
		const target = (this.#options.skipTo ?? CoachmarkSkip.toLast)(from, this.#order);
		if (target === null) return this.count;
		const to = this.#order.indexOf(target);
		return to > at ? to : undefined;
	}

	#go(to: number, heading: 1 | -1) {
		this.#heading = heading;
		if (to === this.#index) return;
		this.#index = to;
		const gone = untrack(() => this.#options.navigate?.(this.#order[to]!));
		const trip = {};
		this.#trip = gone ? trip : undefined;
		const there = () => {
			if (this.#trip === trip) this.#trip = undefined;
		};
		// One that failed is reported as it would have been, and its step waited for no longer.
		if (gone) void gone.finally(there);
		const any = [...this.#steps.values()].flat()[0];
		if (any) this.#light(any);
	}

	/** One spotlight for the whole tour, in the theme of the first step there is, so that the dimming stays as the steps change. */
	#light(step: TourStep) {
		if (this.#mounted?.home.isConnected) return;
		if (this.#mounted) void unmount(this.#mounted.spotlight);
		const home = document.createElement('div');
		home.style.display = 'contents';
		home.dir = getComputedStyle(step.element).direction;
		(step.element.closest('.k-theme') ?? document.body).append(home);
		this.#mounted = { home, spotlight: untrack(() => mount(CoachmarkSpotlight, { target: home, context: this.#contexts, props: { tour: this } })) };
	}
}

/** What the tour's own parts need of it, and an app doesn't. */
export const innerTour = (tour: CoachmarkTour): Inner => inside(tour);

/** Puts a step on its tour, from the component it is in. Answers how to take it off. */
export function registerStep(tour: CoachmarkTour, step: TourStep): () => void {
	return untrack(() => {
		useOverlayHost();
		return innerTour(tour).register(step, getAllContexts());
	});
}
