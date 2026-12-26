import { hapticSurface } from '@kontour-labs/haptics';
import { createAttachmentKey, type Attachment } from 'svelte/attachments';
import { drags, dragSlop } from '../components/selection/drag.ts';
import { indicatorParts, type SelectionIndicatorState } from '../foundation/selection-indicator.ts';
import { clamp } from '../interaction/clamp.ts';
import { boundaryHysteresis, DetentTicker } from '../interaction/detents.ts';
import { enclosingCurrentPage } from './current-page.ts';
import { pickTarget } from './marker-pick.ts';

/**
 * Whether the marker of a bar, a rail or a tab bar can be dragged from one
 * destination to another, and when the drag chooses:
 *
 * - `'off'`: it can't. A destination is chosen by a tap alone.
 * - `'selectOnRelease'`: the one under the finger as it lifts, once, so that the
 *   pages passed on the way aren't loaded and thrown away.
 * - `'selectWhileDragging'`: each, as the marker reaches it, for pages cheap
 *   enough to scrub across.
 */
export type NavMarkerDrag = 'off' | 'selectOnRelease' | 'selectWhileDragging';

export interface MarkerTarget {
	/** Whether it is where the app is. */
	selected: boolean;
	disabled?: boolean;
	/** A group, whose press opens a menu: it is never chosen on the way past. */
	opensMenu?: boolean;
}

export interface MarkerDragOptions {
	vertical?: boolean;
	mode: () => NavMarkerDrag;
	/** The row's marker, which leans toward the finger. */
	indicator: SelectionIndicatorState;
	/** What the row scrolls in, where it can. While it does, a finger's drag is the scroller's. */
	scroller?: () => HTMLElement | undefined;
	/** Runs once a drag has chosen: a modal rail closes. */
	afterChoice?: () => void;
}

/**
 * How long a link that was let go on waits to hear that the app is going there,
 * in milliseconds. A router looks the address up first, so it says so a moment
 * after the click, and the marker would set off home in between. One that never
 * says so was stopped, and the marker goes back.
 */
const setsOut = 250;

/** How far toward the finger the marker leans, as a share of the way there. */
const dragPull = 0.45;

/**
 * A row's marker, dragged: which destination it is over and where the finger is.
 * Made as a bar is set up. The row takes `row`, each destination spreads
 * `target(…)`, and is marked while `marks(…)` says so.
 *
 * A destination is chosen with a click of its own element, so that a link is
 * followed as a link and a button runs its `onclick`.
 */
export class MarkerDrag {
	readonly #options: MarkerDragOptions;
	readonly #ticker = new DetentTicker({ intent: 'snap' });
	readonly #page = enclosingCurrentPage();

	#over = $state<string>();
	#holding = $state<string>();
	/** What a drag chose, until the page it leads to is the current one. */
	#chosenLink = $state<string>();
	/** Whether that is an address, which takes the app a moment to set out for. A button's is chosen at once. */
	#waits = false;
	#dragging = $state(false);
	/** Whether a finger can drag it, or would scroll the row. */
	#draggable = $state(false);
	readonly #surface = createAttachmentKey();

	constructor(options: MarkerDragOptions) {
		this.#options = options;
		/** Whether the app has said that it is going where the marker was let go. */
		let going = false;
		$effect(() => {
			const pending = this.#page?.pending !== undefined;
			if (this.#chosenLink === undefined) {
				going = false;
			} else if (pending) {
				going = true;
			} else if (going || !this.#waits) {
				// The navigation is over, wherever it went, or there never was one.
				this.#chosenLink = undefined;
			} else {
				const waited = setTimeout(() => (this.#chosenLink = undefined), setsOut);
				return () => clearTimeout(waited);
			}
		});
	}

	get dragging(): boolean {
		return this.#dragging;
	}
	/** The group a drag was let go over, which keeps the marker while its menu is open. */
	get holding(): string | undefined {
		return this.#holding;
	}

	/** Whether the marker belongs on this one now. */
	marks(key: string, selected: boolean): boolean {
		const elsewhere = this.#over ?? this.#holding ?? this.#chosenLink;
		return elsewhere === undefined ? selected : elsewhere === key;
	}

	/** A group's menu has closed, so it gives the marker back. */
	letGo(key: string): void {
		if (this.#holding === key) this.#holding = undefined;
	}

	/** What says that an element is a destination to drag to. */
	target(key: string, { selected, disabled = false, opensMenu = false }: MarkerTarget): Record<string, unknown> {
		return {
			'data-k-marker-target': disabled ? undefined : key,
			'data-k-marker-chosen': selected ? '' : undefined,
			'data-k-marker-menu': opensMenu ? '' : undefined,
			// Each has its own, and not the row, which may have a field in it as well.
			[this.#surface]: this.#feels,
		};
	}

	readonly #feels: Attachment<HTMLElement> = (element) => {
		$effect(() => (this.#draggable ? hapticSurface(element) : undefined));
	};

	/** For the element round the destinations, which the marker moves in. */
	row: Attachment<HTMLElement> = (row) => {
		const { vertical = false, mode, indicator, scroller, afterChoice } = this.#options;
		const parts = indicatorParts(indicator);
		/** Where the finger is along the row, which its ends stop, and how far past them the rest is. */
		let at = 0;
		let owed = 0;
		/** The one last chosen in this drag, its own record because the attribute changes a moment later. */
		let chosen: string | undefined;
		let startedOn: string | undefined;

		const targets = () => [...row.querySelectorAll<HTMLElement>('[data-k-marker-target]')];
		const keyOf = (target: HTMLElement | undefined) => target?.dataset.kMarkerTarget;
		const fits = () => {
			const box = scroller?.();
			return !box || (vertical ? box.scrollHeight <= box.clientHeight : box.scrollWidth <= box.clientWidth);
		};
		const middle = (box: DOMRect) => (vertical ? box.top + box.height / 2 : box.left + box.width / 2);
		const ordered = (origin: number) =>
			targets()
				.map((element) => ({ element, middle: middle(element.getBoundingClientRect()) - origin }))
				.sort((one, other) => one.middle - other.middle);

		const place = () => {
			const box = row.getBoundingClientRect();
			const all = ordered(vertical ? box.top : box.left);
			const current = all.findIndex(({ element }) => keyOf(element) === this.#over);
			const index = pickTarget(all.map((each) => each.middle), at, current, 2 * boundaryHysteresis);
			const target = all[index]?.element;
			if (!target) return;
			this.#ticker.at(index);
			parts.reach(vertical ? { y: at, pull: dragPull } : { x: at, pull: dragPull }, 'drag');
			const key = keyOf(target)!;
			this.#over = key;
			if (mode() === 'selectWhileDragging' && key !== chosen && !('kMarkerMenu' in target.dataset)) {
				chosen = key;
				this.#waits = target.matches('a[href]');
				target.click();
			}
		};

		// A link is dragged away as a link, by default, and the marker with it.
		const keep = (event: DragEvent) => {
			if (mode() !== 'off') event.preventDefault();
		};
		row.addEventListener('dragstart', keep);

		// Said before the finger is down, which is when the browser reads it.
		$effect(() => {
			const say = () => {
				this.#draggable = mode() !== 'off' && fits();
				row.style.touchAction = !this.#draggable ? '' : vertical ? 'pan-x' : 'pan-y';
			};
			say();
			const box = scroller?.();
			if (!box) return;
			const sizes = new ResizeObserver(say);
			sizes.observe(box);
			sizes.observe(row);
			return () => sizes.disconnect();
		});

		const stop = drags(row, {
			accepts: (event) =>
				mode() !== 'off' && (event.pointerType === 'mouse' || fits()) && event.target instanceof Element && event.target.closest('[data-k-marker-target]') !== null,
			claims: (dx, dy) => {
				const [along, across] = vertical ? [Math.abs(dy), Math.abs(dx)] : [Math.abs(dx), Math.abs(dy)];
				if (Math.max(along, across) < dragSlop) return undefined;
				return along > across;
			},
			start: (event) => {
				const box = row.getBoundingClientRect();
				at = vertical ? clamp(event.clientY - box.top, 0, box.height) : clamp(event.clientX - box.left, 0, box.width);
				owed = 0;
				const all = ordered(0);
				const from = all.findIndex(({ element }) => 'kMarkerChosen' in element.dataset);
				chosen = startedOn = keyOf(all[from]?.element);
				this.#chosenLink = undefined;
				this.#dragging = true;
				// Armed on the marker's own destination: a drag that starts on another
				// has crossed to it already, and that jump is the first detent.
				this.#ticker.reset();
				if (from >= 0) this.#ticker.at(from);
				place();
			},
			move: (dx, dy) => {
				// What went past the end is owed: the marker waits until the finger is level with it again.
				const raw = at + owed + (vertical ? dy : dx);
				at = clamp(raw, 0, vertical ? row.clientHeight : row.clientWidth);
				owed = raw - at;
				place();
			},
			end: (lifted) => {
				const target = targets().find((each) => keyOf(each) === this.#over);
				const key = this.#over;
				this.#dragging = false;
				this.#over = undefined;
				this.#ticker.reset();
				parts.reach(undefined, 'drag');
				if (target && lifted && !('kMarkerChosen' in target.dataset) && 'kMarkerMenu' in target.dataset) {
					// The menu opens, and the marker stays on it while it is open.
					this.#holding = key;
					target.click();
				} else if (mode() === 'selectWhileDragging') {
					this.#chosenLink = target && chosen === key ? key : undefined;
					if (chosen !== startedOn) afterChoice?.();
				} else if (target && lifted && !('kMarkerChosen' in target.dataset)) {
					this.#waits = target.matches('a[href]');
					this.#chosenLink = key;
					target.click();
					afterChoice?.();
				}
			},
		});
		return () => {
			stop();
			row.removeEventListener('dragstart', keep);
		};
	};
}
