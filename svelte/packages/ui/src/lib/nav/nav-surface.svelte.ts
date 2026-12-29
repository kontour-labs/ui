import { getContext, setContext, type Snippet } from 'svelte';
import { contentColour } from '../foundation/surface-colours.ts';
import { colourValue, type Colour } from '../theme/css.ts';
import type { MarkerDrag } from './marker-drag.svelte.ts';

/** What a bar, a rail and what is in them are drawn in. Give a part of it. */
export interface NavColours {
	/** The ground of the bar or the rail. */
	container: Colour;
	/** A destination's words and glyph. Muted, as secondary text is. */
	content: Colour;
	/** The marker behind the current one. */
	indicator: Colour;
	/** What is on the marker. Worked out from `indicator` where it is left out. */
	selectedContent: Colour;
	/** The words and glyph of a destination that can't be gone to. */
	contentDisabled: Colour;
}

/** The variables a surface sets for the destinations in it. */
export function navColourVariables(colours: Partial<NavColours> = {}): Record<string, string | undefined> {
	const indicator = colours.indicator ?? 'accent.container';
	return {
		'--k-nav-content': colourValue(colours.content ?? 'contentMuted'),
		'--k-nav-indicator': colourValue(indicator),
		'--k-nav-selected': colourValue(colours.selectedContent) ?? contentColour(indicator) ?? 'currentColor',
		'--k-nav-disabled': colourValue(colours.contentDisabled ?? 'contentDisabled'),
	};
}

/** Every key a surface has, so that two the same are found out. */
export class NavKeys {
	readonly #claimed = new Set<string>();

	/** Answers what gives it back. */
	claim(key: string): () => void {
		if (this.#claimed.has(key)) {
			throw new Error(`Two navigation destinations share the key ${key}. Each one needs its own: the selection marker travels between keys. It is the href unless you give a key.`);
		}
		this.#claimed.add(key);
		return () => void this.#claimed.delete(key);
	}
}

/** Where one destination is among a bar's, from 0. */
export interface BarPlace {
	index: number;
}

class Place implements BarPlace {
	index = $state(0);
	constructor(index: number) {
		this.index = index;
	}
}

/** The order of a bar's destinations, which says where its search goes. */
export class BarOrder {
	/** As they are written, which is the order they are set up in, and the server's only way to know. */
	#written = 0;
	readonly #places = new WeakMap<Element, Place>();
	#count = $state(0);

	get count(): number {
		return this.#count;
	}
	enter(): BarPlace {
		const place = new Place(this.#written++);
		this.#count = this.#written;
		return place;
	}
	/** The destination's element, once there is one. */
	is(place: BarPlace, element: Element): void {
		this.#places.set(element, place as Place);
	}
	/** Counts them again, as they are on the page now. */
	recount(row: Element): void {
		const cells = [...row.querySelectorAll('[data-k-nav-cell]')];
		cells.forEach((cell, index) => {
			const place = this.#places.get(cell);
			if (place && place.index !== index) place.index = index;
		});
		this.#count = cells.length;
	}
}

interface MarkedSurface {
	readonly keys: NavKeys;
	readonly drag: MarkerDrag;
}

/** A bar: destinations are circles, with their names under them or not. */
export interface BarNav extends MarkedSurface {
	readonly kind: 'bar';
	readonly labels: boolean;
	/** Whether the marker, and so the wash of a press, is the whole destination's and not only its glyph's. */
	readonly covers: boolean;
	readonly order: BarOrder;
	/** What goes after a destination, or before the first: the search. */
	readonly search: Snippet | undefined;
	readonly searchIndex: number | undefined;
}

/** A rail: a row each, whose words come and go with the room. */
export interface RailNav extends MarkedSurface {
	readonly kind: 'rail';
	readonly nest: number;
	/** Whether there is room for words, and for a group to open in place. */
	readonly room: boolean;
	/** Whether any of them is drawn, on its way in or out. */
	readonly words: boolean;
	/** Whether the words are all there, so that the lines that stood in for titles are not. */
	readonly settled: boolean;
	/** How much of a group's own rows is showing, 0 to 1. */
	readonly reveal: number;
	/** Whether what is here is in a group that isn't showing it. */
	readonly hidden: boolean;
	/** Runs after a destination has been pressed. */
	readonly afterClick: (() => void) | undefined;
}

/** A group's menu. */
export interface MenuNav {
	readonly kind: 'menu';
}

/** Destinations asked only whether one of them is current. Nothing is drawn. */
export interface ProbeNav {
	readonly kind: 'probe';
	readonly selection: GroupSelection;
}

export type NavSurface = BarNav | RailNav | MenuNav | ProbeNav;

/** Which of a group's destinations are current, for the group to carry the marker while they can't be seen. */
export class GroupSelection {
	#selected = $state.raw<readonly object[]>([]);
	get any(): boolean {
		return this.#selected.length > 0;
	}
	report(who: object, selected: boolean): void {
		if (this.#selected.includes(who) === selected) return;
		this.#selected = selected ? [...this.#selected, who] : this.#selected.filter((each) => each !== who);
	}
}

const key = Symbol('kontour-nav-surface');

export const provideNavSurface = (surface: NavSurface): void => void setContext(key, surface);

/** What a destination is being drawn by. */
export function useNavSurface(name: string): NavSurface {
	const surface = getContext<NavSurface | undefined>(key);
	if (!surface) throw new Error(`<${name}> is part of a navigation surface. Put it in a NavBar, a NavRail, a ModalNavRail or a NavigationSuiteScaffold.`);
	return surface;
}
