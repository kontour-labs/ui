import type { Attachment } from 'svelte/attachments';
import { enclosingTheme } from '../theme/context.svelte.ts';
import { radiusValue, type Shape } from '../theme/css.ts';
import { springTransition } from '../theme/motion.ts';
import { useMotion, type ThemeMotion } from '../theme/theme-motion.ts';
import { enclosingFlights, type Shared, type Timing } from './shared-flights.ts';

/** How the theme's own spring goes, as an animation takes it. */
export function sharedTiming(motion: ThemeMotion): Timing {
	const by = motion.spring('default');
	if ('duration' in by) return { duration: by.duration, easing: `cubic-bezier(${by.easing.join()})` };
	const [duration = '', ...easing] = springTransition(by).split(' ');
	return { duration: parseFloat(duration), easing: easing.join(' ') };
}

// --- The browser's own view transitions -------------------------------------

/** What `<html>` says while `ui-kit` is changing the page. */
const announced = 'data-k-page-motion';
const everything = new Set<Shared>();
const names = new Map<string, number>();
let sheet: CSSStyleSheet | undefined;
let watching: MutationObserver | undefined;

/**
 * An attribute, and a rule for it. Not an inline style, which Svelte would write
 * over if the element's own changed just before the browser looked.
 */
function nameOf({ key, kind }: Shared): string {
	const told = `${kind} ${key}`;
	let id = names.get(told);
	if (id === undefined) {
		names.set(told, (id = names.size));
		if (!sheet) document.adoptedStyleSheets.push((sheet = new CSSStyleSheet()));
		// By its key alone, so that one marked as an element here and as bounds there is still one thing.
		const same = [...names.keys()].findIndex((each) => each.slice(each.indexOf(' ') + 1) === key);
		sheet.insertRule(`[data-k-shared-name="${id}"] { view-transition-name: k-shared-${same}; view-transition-class: k-shared k-shared-${kind}; }`);
	}
	return String(id);
}

const seen = (element: HTMLElement) => element.getClientRects().length > 0 && getComputedStyle(element).visibility === 'visible';

/**
 * Names them for a view transition while one is announced, and not otherwise: a
 * named element is cut out of its page for every transition there is. Only one
 * may have a name, or the browser gives the whole thing up, so where a row and
 * the detail beside it are the same thing the one that came last has it.
 */
function name(): void {
	const root = document.documentElement;
	const running = !['none', null].includes(root.getAttribute(announced));
	const taken = new Set<string>();
	for (const shared of [...everything].reverse()) {
		const { element, key } = shared;
		if (running && !shared.motion?.reduceMotion && !taken.has(key) && seen(element)) {
			if (taken.size === 0 && shared.motion) {
				const { duration, easing } = sharedTiming(shared.motion);
				root.style.setProperty('--k-shared-duration', `${duration}ms`);
				root.style.setProperty('--k-shared-easing', easing);
			}
			taken.add(key);
			element.dataset.kSharedName = nameOf(shared);
		} else delete element.dataset.kSharedName;
	}
	if (taken.size > 0) return;
	root.style.removeProperty('--k-shared-duration');
	root.style.removeProperty('--k-shared-easing');
}

function share(shared: Shared): () => void {
	everything.add(shared);
	if (!watching) {
		watching = new MutationObserver(name);
		watching.observe(document.documentElement, { attributes: true, attributeFilter: [announced] });
	}
	if (document.documentElement.hasAttribute(announced)) name();
	return () => {
		everything.delete(shared);
		if (document.documentElement.hasAttribute(announced)) name();
		if (everything.size > 0) return;
		watching?.disconnect();
		watching = undefined;
	};
}

// --- Marking one ------------------------------------------------------------

const mark =
	(key: string, kind: Shared['kind'], clip?: string): Attachment<HTMLElement> =>
	(marked) => {
		// A card's or a row's attachments go on the control that is laid over it, and what travels is all of it.
		const element = marked.hasAttribute('data-k-covers') && marked.parentElement ? marked.parentElement : marked;
		// An attachment runs in the component it is written in, so these are what is round it.
		const flights = enclosingFlights();
		const motion = enclosingTheme() ? useMotion() : undefined;
		const shared: Shared = { element, key, kind, clip, motion };
		const land = flights?.hold(shared);
		const forget = share(shared);
		return () => {
			land?.();
			forget();
		};
	};

/**
 * Marks an element as the same thing as the one with this `key` on the other
 * page: a picture and the larger picture it becomes, a title and the larger
 * title. The one travels to where the other is, whole, instead of the two fading.
 *
 * ```svelte
 * <Text {@attach sharedElement(`stop-${stop.id}`)}>{stop.name}</Text>
 * ```
 *
 * The same call does for a `PageTransition` and for the pages of a SvelteKit app
 * with `ui-kit`. Outside both, and under reduced motion, it does nothing.
 *
 * A `key` says which thing it is and not where: `stop-${stop.id}`, never `card`.
 * For a container that holds something else on each page, `sharedBounds`.
 *
 * @param key What the two have in common, the same on both pages: a stop's id.
 */
export const sharedElement = (key: string): Attachment<HTMLElement> => mark(key, 'element');

/** What `sharedBounds` can be given. */
export interface SharedBoundsOptions {
	/** The corners to keep it within on the way, with room for its shadow. For one that grows to much more than it was, whose contents would otherwise be seen outside it. */
	clip?: Shape;
}

/**
 * The same, for a container whose contents differ: the card in a list, and the
 * header it becomes. The container travels, and what is in it crossfades.
 *
 * ```svelte
 * <Card {@attach sharedBounds(`stop-${stop.id}`, { clip: 'large' })}>…</Card>
 * ```
 *
 * @param key What the two have in common, the same on both pages: a stop's id.
 */
export const sharedBounds = (key: string, { clip }: SharedBoundsOptions = {}): Attachment<HTMLElement> => mark(key, 'bounds', radiusValue(clip));
