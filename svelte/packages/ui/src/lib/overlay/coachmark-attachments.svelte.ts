import { getAllContexts, mount, unmount, untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import type { IconSource } from '../icons/icon-data.ts';
import { useTheme } from '../theme/context.svelte.ts';
import type { Shape } from '../theme/css.ts';
import type { Tone } from '../theme/tone.ts';
import { componentDefaults } from '../theme/generated/tokens.ts';
import type { OverlayAlignment, OverlaySide } from './anchoring.ts';
import CoachmarkOverlay from './CoachmarkOverlay.svelte';
import { registerStep, TourStep, type CoachmarkTour, type StepPlace, type StepWords } from './coachmark-tour.svelte.ts';
import { useOverlayHost } from './overlay-host-state.svelte.ts';
import type { OverlayQueue } from './overlay-queue.svelte.ts';

/** What a `coachmarkStep` can be given: one step of a tour. */
export interface CoachmarkStepOptions {
	/** Which of the tour's steps this is. */
	id: string;
	/** What the step is about, in a few words. */
	title: string;
	/** The tip itself, under the title. */
	message: string;
	/** A glyph before the title. */
	icon?: IconSource;
	/** Which way its bubble would rather be. The other, where there is no room. */
	side?: OverlaySide;
	/** How its bubble lines up with the control along that side. */
	alignment?: OverlayAlignment;
	/** How far the light reaches past the control, in pixels, so that it is seen to be about it. */
	padding?: number;
	/** The corner of the light. */
	shape?: Shape;
	/** The colour of its bubble. The accent where it is left out. */
	tone?: Tone;
	/** Off, the tour goes past it. */
	enabled?: boolean;
}

/**
 * Makes a control a step of a tour, and says what it is for. The tour lights it, dims
 * the rest of the page, and has this beside it.
 *
 * ```svelte
 * <IconButton icon={IconRoute} aria-label="Plan a trip" {@attach coachmarkStep(tour, { id: 'plan', title: 'Plan a trip', message: 'From here to anywhere on the network.' })} />
 * ```
 *
 * @param tour The tour it is a step of.
 */
export function coachmarkStep(
	tour: CoachmarkTour,
	{ id, title, message, icon, side = 'bottom', alignment = 'centre', padding = componentDefaults.coachmarkSpotlightPadding, shape = 'container', tone = 'accent', enabled = true }: CoachmarkStepOptions,
): Attachment<HTMLElement> {
	return (element) => {
		if (!enabled) return;
		return registerStep(tour, stepOn(tour, element, { id, title, message, icon, tone }, { side, alignment, padding, shape }));
	};
}

const made = new WeakMap<CoachmarkTour, WeakMap<Element, Map<string, TourStep>>>();

/** The same step for as long as the element has it: other words come as a new attachment, and the tour may be showing it. */
function stepOn(tour: CoachmarkTour, element: HTMLElement, words: StepWords, place: StepPlace): TourStep {
	return untrack(() => {
		const byElement = made.get(tour) ?? new WeakMap<Element, Map<string, TourStep>>();
		made.set(tour, byElement);
		const steps = byElement.get(element) ?? new Map<string, TourStep>();
		byElement.set(element, steps);
		const step = steps.get(words.id) ?? new TourStep(element, words, place);
		steps.set(words.id, step);
		step.words = words;
		step.place = place;
		return step;
	});
}

/** What a `coachmark` can be given: a tip on one thing, that comes when its turn does. */
export interface CoachmarkOptions {
	/** Its own in the queue, by which it is remembered as dismissed. */
	id: string;
	/** What the tip is about, in a few words. */
	title: string;
	/** The tip itself, under the title. */
	message: string;
	/** A glyph before the title. */
	icon?: IconSource;
	/** Which side of the control it is on. Another, where there is no room. */
	side?: OverlaySide;
	/** How it lines up with the control along that side. */
	alignment?: OverlayAlignment;
	/** The colour of its card. The accent where it is left out. */
	tone?: Tone;
	/** The highest in the queue goes first. */
	priority?: number;
	/** How many times the app must have been opened. */
	minSessions?: number;
	/** What must have been shown and dismissed before it. */
	prerequisites?: readonly string[];
	/** The button that closes it. "Got it", where it is left out. */
	dismissLabel?: string;
	/** Off, it isn't shown, and doesn't hold up what is behind it in the queue. */
	enabled?: boolean;
}

/**
 * One tip about a control, shown when its turn comes in a queue. The page isn't
 * dimmed: it is about something in it, which has to be seen where it is.
 *
 * ```svelte
 * <IconButton
 * 	icon={IconBookmark}
 * 	aria-label="Save this trip"
 * 	{@attach coachmark(queue, { id: 'save-trip', title: 'Save this trip', message: 'Saved trips show up on the home screen.', minSessions: 3 })}
 * />
 * ```
 *
 * It waits for the control to be in view, and goes with its button, Escape, a
 * press anywhere or a scroll, each of which is remembered as the reader being finished
 * with it. For several in a row that the reader asks for, there is `CoachmarkTour`.
 *
 * @param queue Decides when its turn comes, and remembers that it has been dismissed.
 */
export function coachmark(
	queue: OverlayQueue,
	{ id, title, message, icon, side = 'bottom', alignment = 'centre', tone = 'accent', priority = 0, minSessions = 0, prerequisites = [], dismissLabel, enabled = true }: CoachmarkOptions,
): Attachment<HTMLElement> {
	const options = { id, title, message, icon, side, alignment, tone, priority, minSessions, prerequisites, dismissLabel, enabled };
	return (element) => {
		const mark = marks.get(element) ?? untrack(() => new Mark(element));
		untrack(() => mark.give(queue, options));
		return () => mark.release();
	};
}

/** All that a mark is told, with nothing left to fill in but the words of its button, which are the theme's. */
export type TipOptions = Required<Omit<CoachmarkOptions, 'icon' | 'dismissLabel'>> & Pick<CoachmarkOptions, 'icon' | 'dismissLabel'>;

const marks = new WeakMap<Element, Mark>();

/** One for each element, kept while other words are given to it. */
class Mark {
	readonly #element: HTMLElement;
	readonly #contexts: Map<unknown, unknown>;
	readonly #theme = useTheme();
	#queue = $state.raw<OverlayQueue>(undefined!);
	#options = $state.raw<TipOptions>(undefined!);
	/** Whether the control is in view, without which there is nothing to point at. */
	#placed = $state(false);
	readonly #seen: IntersectionObserver;
	#mounted: { overlay: object; home: HTMLElement } | undefined;
	#held = true;

	constructor(element: HTMLElement) {
		this.#element = element;
		useOverlayHost();
		this.#contexts = getAllContexts();
		marks.set(element, this);
		this.#seen = new IntersectionObserver((entries) => {
			this.#placed = entries.at(-1)!.isIntersecting;
			if (this.#placed) this.#mounted ??= this.#mount();
		});
		this.#seen.observe(element);
	}

	give(queue: OverlayQueue, options: TipOptions) {
		if (this.#queue && (this.#queue !== queue || this.#options.id !== options.id)) this.#queue.withdraw(this.#options.id);
		this.#queue = queue;
		this.#options = options;
		this.#held = true;
		const { id, priority, minSessions, prerequisites } = options;
		queue.request({ id, priority, minSessions, prerequisites }, () => this.#placed && this.#options.enabled);
	}

	release() {
		this.#held = false;
		// The next attachment for the same element comes before this does.
		queueMicrotask(() => {
			if (this.#held) return;
			marks.delete(this.#element);
			this.#seen.disconnect();
			this.#queue.withdraw(this.#options.id);
			if (!this.#mounted) return;
			void unmount(this.#mounted.overlay);
			this.#mounted.home.remove();
		});
	}

	/** Not beside the element, whose neighbours are Svelte's to count, but in the same theme. */
	#mount() {
		const home = document.createElement('div');
		home.style.display = 'contents';
		home.dir = getComputedStyle(this.#element).direction;
		(this.#element.closest('.k-theme') ?? document.body).append(home);
		const mark = this;
		const overlay = mount(CoachmarkOverlay, {
			target: home,
			context: this.#contexts,
			props: {
				anchor: this.#element,
				// A mark is not what makes the host busy, so it goes while something else does.
				get visible() {
					return mark.#queue.current?.id === mark.#options.id && !mark.#queue.suppressed;
				},
				get options() {
					return mark.#options;
				},
				get dismissLabel() {
					return mark.#options.dismissLabel ?? mark.#theme.strings.gotIt;
				},
				onDismiss: () => mark.#queue.dismiss(mark.#options.id),
			},
		});
		return { overlay, home };
	}
}
