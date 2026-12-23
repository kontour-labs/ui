import { getContext, setContext } from 'svelte';
import type { ThemeMotion } from '../theme/theme-motion.ts';

/** An element that is on more than one page. */
export interface Shared {
	readonly element: HTMLElement;
	readonly key: string;
	readonly kind: 'element' | 'bounds';
	/** A CSS radius. */
	readonly clip?: string;
	readonly motion?: ThemeMotion;
}

export interface Timing {
	/** In milliseconds. */
	duration: number;
	easing: string;
}

/** How long the new contents of a container take to cover the old, and then the old to go. */
export interface Cover {
	over: number;
	gone: number;
}

interface Box {
	left: number;
	top: number;
	width: number;
	height: number;
}

interface Flight {
	to: HTMLElement;
	/** The copies in the air. The last is what it is becoming. */
	copies: HTMLElement[];
	box: HTMLElement;
	/** It is where it was going. */
	there?: boolean;
}

/** What a copy would have inherited where it was. Its own rules it still has. */
const inherited = [
	'color', 'cursor', 'direction', 'font-family', 'font-feature-settings', 'font-size', 'font-style', 'font-weight', 'letter-spacing',
	'line-height', 'text-align', 'text-transform', 'white-space', 'word-spacing', '--k-ground', '--k-icon-size', '--k-disabled-ink', '--k-text-box',
];
const surroundings = ['data-k-theme', 'data-k-contrast', 'data-k-tone'];

/** How much further out than the element its clip is, for the largest of the theme's shadows. */
const shadowRoom = 48;

/**
 * The shared elements of a `PageTransition`, and the ones on their way.
 *
 * What travels is a copy, over both pages. The element itself is in a page that
 * is faded, and nothing inside something faded can be less so.
 */
export class Flights {
	/** Where they fly: over the pages, and as large as they are. */
	layer: HTMLElement | undefined;
	readonly #held = new Set<Shared>();
	readonly #flying = new Map<string, Flight>();
	/** Whether the page they are going to is still fading in. What landed in it now would be as faint as it is. */
	#entering = false;
	#left = new Map<string, { shared: Shared; from: Box; size: Box }>();

	hold(shared: Shared): () => void {
		this.#held.add(shared);
		return () => this.#held.delete(shared);
	}

	/** Where everything on `page` is, before it goes. */
	leave(page: Element | undefined): void {
		this.#left = new Map();
		if (!page) return;
		for (const shared of this.#held) {
			if (!page.contains(shared.element)) continue;
			const size = shared.element.getBoundingClientRect();
			// One still in the air goes on from there.
			const from = this.#flying.get(shared.key)?.box.getBoundingClientRect() ?? size;
			if (size.width > 0) this.#left.set(shared.key, { shared, from, size });
		}
	}

	/** Sends each to where it is on `page`, which has just arrived. */
	arrive(page: Element, timing: Timing, cover: Cover): void {
		this.land();
		this.#entering = true;
		const layer = this.layer;
		if (!layer) return;
		const pairs = [...this.#held]
			.filter(({ element, key }) => page.contains(element) && this.#left.has(key) && element.getBoundingClientRect().width > 0)
			// What is inside another is over it.
			.sort((one, other) => (one.element.compareDocumentPosition(other.element) & Node.DOCUMENT_POSITION_FOLLOWING ? -1 : 1));
		// All of them before any is copied, so that a card's copy hasn't the title in it that travels by itself.
		for (const to of pairs) {
			this.#left.get(to.key)!.shared.element.setAttribute('data-k-in-flight', '');
			to.element.setAttribute('data-k-in-flight', '');
		}
		const at = layer.getBoundingClientRect();
		// Drawn smaller than it is laid out, behind a sheet.
		const scale = at.width / layer.offsetWidth || 1;
		const within = (box: Box): Box => ({ left: (box.left - at.left) / scale, top: (box.top - at.top) / scale, width: box.width / scale, height: box.height / scale });
		for (const to of pairs) {
			const { shared, from, size } = this.#left.get(to.key)!;
			this.#fly(layer, to, within(from), within(to.element.getBoundingClientRect()), shared, within(size), timing, cover);
		}
		this.#left = new Map();
	}

	#fly(layer: HTMLElement, to: Shared, start: Box, end: Box, from: Shared, size: Box, timing: Timing, cover: Cover): void {
		const options: KeyframeAnimationOptions = { ...timing, fill: 'both' };
		const window = layer.appendChild(document.createElement('div'));
		window.className = 'k-flight';
		// Its place on the way, for one that is sent somewhere else before it lands.
		const box = window.appendChild(document.createElement('div'));
		box.className = 'k-flight-box';
		const placed = ({ left, top, width, height }: Box) => ({ left: `${left}px`, top: `${top}px`, width: `${width}px`, height: `${height}px` });
		box.animate([placed(start), placed(end)], options);
		if (to.kind === 'bounds' && to.clip) {
			const { offsetWidth: across, offsetHeight: down } = layer;
			const inset = ({ left, top, width, height }: Box) =>
				`inset(${[top, across - left - width, down - top - height, left].map((edge) => `${edge - shadowRoom}px`).join(' ')} round ${to.clip})`;
			window.animate([{ clipPath: inset(start) }, { clipPath: inset(end) }], options);
		}
		// Each is as large as it is on its own page, and drawn at the width it has got to: words laid out again on every frame would wrap on the way.
		// A container's from the top, so that they stay where they are while its foot goes down.
		const anchor = to.kind === 'bounds' ? 0 : 0.5;
		const pose = (box: Box, own: Box) => {
			const scale = box.width / own.width;
			return `translate(${box.left}px, ${box.top + (box.height - own.height * scale) * anchor}px) scale(${scale})`;
		};
		const send = (shared: Shared, own: Box) => {
			const copy = window.appendChild(copyOf(shared.element, own, layer));
			if (to.kind === 'bounds') {
				// As tall as it has got to, so that the larger of the two has its foot, its corners and its shadow all the way.
				const tall = (box: Box) => ({ height: `${(box.height * own.width) / box.width}px` });
				copy.animate([tall(start), tall(end)], options);
				if (to.clip) copy.style.overflow = 'clip';
			}
			return [copy, copy.animate([{ transform: pose(start, own) }, { transform: pose(end, own) }], options)] as const;
		};
		const copies: HTMLElement[] = [];
		if (to.kind === 'bounds') {
			const [old] = send(from, size);
			// Solid until it is covered. Crossing, two halves of one white card let the page through.
			old.animate([{ opacity: 1 }, { opacity: 0 }], { ...timing, duration: cover.gone, delay: cover.over, fill: 'both' });
			copies.push(old);
		}
		const [copy, arrival] = send(to, end);
		if (to.kind === 'bounds') copy.animate([{ opacity: 0 }, { opacity: 1 }], { ...timing, duration: cover.over, fill: 'both' });
		copies.push(copy);
		const flight: Flight = { to: to.element, copies, box };
		this.#flying.set(to.key, flight);
		arrival.onfinish = () => {
			if (this.#flying.get(to.key) !== flight) return;
			if (this.#entering) flight.there = true;
			else this.#land(to.key);
		};
	}

	/** The page has come in, and what is waiting over it can land. */
	entered(): void {
		this.#entering = false;
		for (const [key, { there }] of [...this.#flying]) if (there) this.#land(key);
	}

	#land(key: string): void {
		const flight = this.#flying.get(key);
		flight?.box.parentElement?.remove();
		flight?.to.removeAttribute('data-k-in-flight');
		this.#flying.delete(key);
	}

	/** Puts every one of them down where it was going. */
	land(): void {
		for (const key of [...this.#flying.keys()]) this.#land(key);
		for (const { element } of this.#held) element.removeAttribute('data-k-in-flight');
	}
}

function copyOf(element: HTMLElement, { width, height }: Box, layer: HTMLElement): HTMLElement {
	const [copy, own] = [element.cloneNode(true) as HTMLElement, getComputedStyle(element)];
	for (const each of [copy, ...copy.querySelectorAll('[id], [name]')]) {
		// Two of one name would be one set of radio buttons, and only one of them is ever chosen.
		each.removeAttribute('id');
		each.removeAttribute('name');
	}
	copy.removeAttribute('data-k-in-flight');
	for (const property of inherited) copy.style.setProperty(property, own.getPropertyValue(property));
	for (const name of surroundings) {
		const round = element.closest(`[${name}]`);
		if (round && round !== element && layer.parentElement?.contains(round)) copy.setAttribute(name, round.getAttribute(name)!);
	}
	Object.assign(copy.style, {
		position: 'absolute', inset: '0 auto auto 0', boxSizing: 'border-box', margin: '0', transformOrigin: '0 0', animation: 'none', transition: 'none',
		// A hair wider, or a line that only just fits might not.
		width: `${width + 0.1}px`, height: `${height}px`, minWidth: '0', maxWidth: 'none', minHeight: '0', maxHeight: 'none',
	});
	return copy;
}

const key = Symbol('kontour-page-transition');

export function provideFlights(flights: Flights): void {
	setContext(key, flights);
}
export const enclosingFlights = (): Flights | undefined => getContext<Flights | undefined>(key);
