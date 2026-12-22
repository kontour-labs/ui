import { focusFromPress } from '../interaction/press-focus.ts';

/** What the keys of a menu need to know of one of its rows. */
export interface MenuStop {
	/** What type-ahead finds it by. */
	name: string;
	enabled: boolean;
}

/** How long after a letter the next one still belongs to the same word. */
export const typeAheadPause = 750;

/** The first that can be chosen from `index` on in `direction`, or -1. */
export function nearestStop(stops: readonly MenuStop[], index: number, direction: 1 | -1): number {
	for (let at = index; at >= 0 && at < stops.length; at += direction) if (stops[at]!.enabled) return at;
	return -1;
}

/** The one after `from`, round the ends. From nowhere, it is the chosen one, or the end the arrow comes from. */
export function nextStop(stops: readonly MenuStop[], from: number, direction: 1 | -1, chosen = -1): number {
	if (from < 0) return stops[chosen]?.enabled ? chosen : nearestStop(stops, direction > 0 ? 0 : stops.length - 1, direction);
	for (let by = 1; by <= stops.length; by++) {
		const at = (from + direction * by + stops.length * 2) % stops.length;
		if (stops[at]!.enabled) return at;
	}
	return -1;
}

/** `page` rows on, stopping at the ends. */
export function pageStop(stops: readonly MenuStop[], from: number, direction: 1 | -1, page: number, chosen = -1): number {
	if (from < 0) return nextStop(stops, from, direction, chosen);
	const target = Math.min(stops.length - 1, Math.max(0, from + direction * page));
	const on = nearestStop(stops, target, direction);
	return on >= 0 ? on : nearestStop(stops, target, direction === 1 ? -1 : 1);
}

/**
 * The row whose words begin with what was typed. A letter pressed again goes on
 * to the next row that begins with it, and a longer word is looked for from the
 * row the focus is on, which may be the one it means.
 */
export function namedStop(stops: readonly MenuStop[], from: number, word: string, fold: (text: string) => string): number {
	const letters = [...word];
	const repeated = letters.every((letter) => letter === letters[0]);
	const prefix = fold(repeated ? letters[0]! : word);
	const start = from < 0 ? 0 : repeated ? from + 1 : from;
	for (let by = 0; by < stops.length; by++) {
		const at = (start + by) % stops.length;
		if (stops[at]!.enabled && fold(stops[at]!.name).startsWith(prefix)) return at;
	}
	return -1;
}

/** What a key types, or nothing for one that does something else. */
export const letterOf = ({ key }: Pick<KeyboardEvent, 'key'>): string | undefined => ([...key].length === 1 ? key : undefined);

/** On an element that the arrows stop at: a row, or a line of actions, which is one stop. */
export const menuStop = { 'data-k-menu-stop': '' } as const;

const refuses = ':disabled, [aria-disabled="true"]';

export interface MenuKeysOptions {
	fold: (text: string) => string;
	/** Where typing goes instead of to a row: a combobox's field. */
	typeInto?: (text: string) => void;
}

/**
 * A menu walked from the keyboard: the arrows between the rows that can be
 * chosen, Home and End to the ends, and typing to the row that begins with it.
 *
 * The rows are found as a key is pressed, in the order they are in, so nothing
 * has to be told of one that comes or goes.
 */
export class MenuKeys {
	#options: () => MenuKeysOptions;
	#typed = '';
	#forgetting: ReturnType<typeof setTimeout> | undefined;

	constructor(options: () => MenuKeysOptions) {
		this.#options = options;
	}

	/** Moves the focus in `list`, and answers whether the key was the menu's. */
	handle(event: KeyboardEvent, list: HTMLElement): boolean {
		if (event.ctrlKey || event.metaKey || event.altKey || event.isComposing) return false;
		const elements = stopsIn(list);
		const stops = elements.map(stopOf);
		const from = elements.findIndex((each) => each.contains(document.activeElement));
		const chosen = chosenIn(elements);
		const go = (index: number) => {
			const element = elements[index];
			if (element) focusStop(element, list);
			return true;
		};
		switch (event.key) {
			case 'ArrowDown':
				return go(nextStop(stops, from, 1, chosen));
			case 'ArrowUp':
				return go(nextStop(stops, from, -1, chosen));
			case 'Home':
				return go(nearestStop(stops, 0, 1));
			case 'End':
				return go(nearestStop(stops, stops.length - 1, -1));
			case 'PageDown':
				return go(pageStop(stops, from, 1, pageOf(elements, list), chosen));
			case 'PageUp':
				return go(pageStop(stops, from, -1, pageOf(elements, list), chosen));
		}
		const letter = letterOf(event);
		if (letter === undefined) return false;
		const { fold, typeInto } = this.#options();
		if (typeInto) {
			typeInto(letter);
			return true;
		}
		// A space starts no word: it picks the row.
		if (letter === ' ' && !this.#typed) return false;
		this.#typed += letter;
		clearTimeout(this.#forgetting);
		this.#forgetting = setTimeout(() => (this.#typed = ''), typeAheadPause);
		return go(namedStop(stops, from, this.#typed, fold));
	}

	/** Into the list, at what a select holds or at the first row. */
	enter(list: HTMLElement): void {
		const elements = stopsIn(list);
		const stops = elements.map(stopOf);
		const element = elements[nextStop(stops, -1, 1, chosenIn(elements))];
		if (element) focusStop(element, list);
	}

	stop(): void {
		clearTimeout(this.#forgetting);
	}
}

const stopsIn = (list: HTMLElement) => [...list.querySelectorAll<HTMLElement>('[data-k-menu-stop]')];
const chosenIn = (stops: readonly HTMLElement[]) => stops.findIndex((each) => each.matches('[role="option"][aria-selected="true"]'));

/** What of a stop takes the focus: itself, or the first of a line of actions that can be pressed. */
function focusable(stop: HTMLElement): HTMLElement | undefined {
	const all = stop.matches('a, button') ? [stop] : [...stop.querySelectorAll<HTMLElement>('a, button')];
	return all.find((each) => !each.matches(refuses));
}

const stopOf = (element: HTMLElement): MenuStop => ({
	name: element.getAttribute('aria-label') ?? element.querySelector('[data-k-menu-label]')?.textContent?.trim() ?? '',
	enabled: focusable(element) !== undefined,
});

function pageOf(stops: readonly HTMLElement[], list: HTMLElement): number {
	const row = stops.reduce((sum, each) => sum + each.offsetHeight, 0) / (stops.length || 1);
	return row > 0 ? Math.max(1, Math.trunc(list.clientHeight / row) - 1) : stops.length;
}

function focusStop(stop: HTMLElement, list: HTMLElement): void {
	focusable(stop)?.focus({ preventScroll: true });
	reveal(stop, list);
}

/** Scrolls the list by as little as shows the row, with the list's own padding beside it, and never the page. */
export function reveal(row: HTMLElement, list: HTMLElement): void {
	const [at, over] = [row.getBoundingClientRect(), list.getBoundingClientRect()];
	const room = parseFloat(getComputedStyle(list.firstElementChild ?? list).paddingTop) || 0;
	const above = at.top - room - over.top;
	const below = at.bottom + room - over.bottom;
	if (above < 0) list.scrollTop += above;
	else if (below > 0) list.scrollTop += Math.min(below, above);
}

/** Scrolls the list so that what a select holds is in the middle of it. */
export function showChosen(list: HTMLElement): void {
	const row = stopsIn(list).find((each) => each.matches('[role="option"][aria-selected="true"]'));
	if (!row) return;
	const [at, over] = [row.getBoundingClientRect(), list.getBoundingClientRect()];
	list.scrollTop += (at.top + at.bottom - over.top - over.bottom) / 2;
}

/** Takes the focus with nothing to show for it, so that the next key is the menu's. */
export const park = focusFromPress;
