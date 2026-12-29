import { tick, untrack } from 'svelte';
import { crosses, type Box, type KeyStep } from '../../dragdrop/drag-maths.ts';
import { EdgeScroll, ScrollRegion } from '../../dragdrop/scroll-region.ts';
import { focusAgain } from '../../input/input-kind.ts';
import { DetentTicker } from '../../interaction/detents.ts';
import type { Spring } from '../../theme/generated/tokens.ts';
import { SpringValue } from '../../theme/spring-value.ts';
import { useMotion, type ThemeMotion } from '../../theme/theme-motion.ts';

/** How a row makes way: Compose's own for a list, which is slower than any of the theme's. */
const aside: Spring = { dampingRatio: 1, stiffness: 400 };

/** A row in the page, for the state to move. */
export interface ReorderRow {
	readonly element: HTMLElement;
	index: () => number;
	/** How far down it is drawn from where the page has it. */
	readonly shift: SpringValue;
}

/** What only `ReorderableItem` may do with a state. */
interface Inner {
	register(row: ReorderRow): () => void;
	/** Moves a row a place, or as far as it goes, for a key or a button. Says whether it went anywhere. */
	step(row: ReorderRow, step: KeyStep, count: number): Promise<boolean>;
	/** The row a keyboard has picked up by its grip. It is in its place, and only looks held. */
	readonly keyed: ReorderRow | undefined;
	/** Picks a row up from a keyboard, where nothing else has one. */
	pickUp(row: ReorderRow): boolean;
	/** Puts it down, if it is that one that is held. */
	putDown(row: ReorderRow): boolean;
	/** Puts it down where it was picked up. */
	putBack(row: ReorderRow): Promise<boolean>;
	/** How many rows there are, for one that may not have been told. */
	total(count: number): number;
	/** Rows are being moved about in the page, which takes the focus from what is in them for a moment. */
	readonly travelling: boolean;
	/** Whether it has gone anywhere since it was picked up. */
	readonly crossed: boolean;
}
let inside: (state: ReorderableState) => Inner;

/** What a `ReorderableState` is given. */
export interface ReorderableStateOptions {
	/** A row has reached another's place: move the item at `from` to `to` in your own list. It happens during the drag, and not at the end of it. */
	onMove: (from: number, to: number) => void;
}

/**
 * Which row of a list is being dragged. Make it while the component is being set
 * up, and give it to each `ReorderableItem`.
 *
 * ```ts
 * const reorder = new ReorderableState({ onMove: (from, to) => stops.splice(to, 0, ...stops.splice(from, 1)) });
 * ```
 */
export class ReorderableState {
	readonly #options: ReorderableStateOptions;
	readonly #motion: ThemeMotion = useMotion();
	readonly #ticker = new DetentTicker({ intent: 'snap' });
	readonly #rows = new Set<ReorderRow>();
	#dragging = $state<number | null>(null);
	#held: { row: ReorderRow; top: number; size: number; region: ScrollRegion } | undefined;
	#keyed = $state.raw<{ row: ReorderRow; from: number }>();
	#travelling = false;
	/** Where each row is in what scrolls, until something moves it. */
	#places: Map<ReorderRow, { start: number; size: number }> | undefined;
	#crossings = 0;
	/** The page hasn't been drawn with the last move in it yet. */
	#moving = false;
	readonly #edges = new EdgeScroll(
		(now, frame) => this.#held?.region.scroll(this.#at(), now, frame) ?? false,
		() => this.#settle(),
	);

	static {
		inside = (state) => ({
			register(row) {
				state.#rows.add(row);
				state.#places = undefined;
				return () => {
					row.shift.stop();
					state.#rows.delete(row);
					state.#places = undefined;
					if (state.#held?.row === row || untrack(() => state.#keyed)?.row === row) state.stop();
				};
			},
			async step(row, step, count) {
				// Not while a pointer has a row, this one or another.
				if (state.#dragging !== null && state.#keyed?.row !== row) return false;
				const from = row.index();
				const last = this.total(count) - 1;
				const to = step === 'back' ? from - 1 : step === 'forward' ? from + 1 : step === 'first' ? 0 : last;
				if (to === from || to < 0 || to > last) return false;
				await state.#carry(row, to);
				return row.index() !== from;
			},
			get keyed() {
				return state.#keyed?.row;
			},
			pickUp(row) {
				if (state.#dragging !== null) return false;
				state.#dragging = row.index();
				state.#keyed = { row, from: row.index() };
				return true;
			},
			putDown(row) {
				if (state.#keyed?.row !== row) return false;
				state.stop();
				return true;
			},
			async putBack(row) {
				if (state.#keyed?.row !== row) return false;
				const { from } = state.#keyed;
				// Not if the list has changed under it so that its place has gone.
				if (row.index() !== from && from < this.total(Number.MAX_SAFE_INTEGER)) await state.#carry(row, from);
				state.stop();
				return true;
			},
			total: (count) => (count < Number.MAX_SAFE_INTEGER ? count : Math.max(-1, ...[...state.#rows].map((row) => row.index())) + 1),
			get travelling() {
				return state.#travelling;
			},
			get crossed() {
				return state.#crossings > 0;
			},
		});
	}

	constructor(options: ReorderableStateOptions) {
		this.#options = options;
	}

	/** The row that is held, as it is numbered now. `null` when none is. */
	get draggingIndex(): number | null {
		return this.#dragging;
	}

	/**
	 * Picks up the row at `index`. A `ReorderableItem` does this by itself.
	 *
	 * @param index Which row to pick up, by its place in the list.
	 */
	start(index: number): void {
		this.stop();
		this.#dragging = index;
		const row = [...this.#rows].find((each) => each.index() === index);
		if (!row) return;
		const { top, height } = row.element.getBoundingClientRect();
		this.#held = { row, top, size: height, region: new ScrollRegion(row.element.parentElement ?? row.element, () => 'vertical') };
		this.#places = undefined;
		this.#crossings = 0;
		this.#ticker.reset();
		this.#ticker.at(0);
		row.shift.stop();
		window.addEventListener('scroll', this.#scrolled, { capture: true });
		window.addEventListener('resize', this.#resized);
		// Beside an end already, or not, which decides whether it may scroll.
		this.#held.region.wants(this.#at());
		this.#settle();
	}

	/**
	 * Moves it by so many pixels down the window.
	 *
	 * @param delta How far to move it, in pixels. Negative goes back towards the start.
	 */
	drag(delta: number): void {
		if (!this.#held) return;
		this.#held.top += delta;
		this.#settle();
		if (this.#held?.region.wants(this.#at())) this.#edges.start();
	}

	/** Puts it down where it is. */
	stop(): void {
		const held = this.#held;
		this.#held = undefined;
		this.#keyed = undefined;
		this.#dragging = null;
		if (!held) return;
		this.#edges.stop();
		window.removeEventListener('scroll', this.#scrolled, { capture: true });
		window.removeEventListener('resize', this.#resized);
		if (!held.row.element.isConnected) return;
		if (this.#motion.reduceMotion) held.row.shift.snapTo(0);
		else void held.row.shift.animateTo(0, this.#motion.spring('snappy'));
	}

	readonly #scrolled = (): void => this.#settle();
	readonly #resized = (): void => {
		this.#places = undefined;
		this.#settle();
	};

	/** The middle of the held row, kept in what can be seen of the list. */
	#at(): { x: number; y: number } {
		const { top, size, region } = this.#held!;
		const box: Box = region.box();
		return { x: (box.left + box.right) / 2, y: Math.max(box.top, Math.min(top + size / 2, box.bottom - 1)) };
	}

	/** Keeps the held row where the pointer has it, whatever the list has done, and changes places with one it has reached. */
	#settle(): void {
		const held = this.#held;
		if (!held || this.#moving) return;
		const places = this.#measure();
		const down = this.#origin(held.region);
		const own = places.get(held.row);
		if (!own) return;
		held.row.shift.snapTo(held.top - down - own.start);

		const centre = this.#at().y - down;
		const [reached] = [...places].find(([row, place]) => row !== held.row && crosses(centre, own, place)) ?? [];
		const from = held.row.index();
		if (!reached) return;
		const to = reached.index();
		this.#ticker.at(++this.#crossings);
		this.#moving = true;
		void this.#travel(() => this.#options.onMove(from, to)).then(() => {
			this.#moving = false;
			if (this.#held !== held) return;
			const now = held.row.index();
			this.#dragging = now;
			// Not again until it has moved, where the app didn't want this one.
			if (now !== from) this.#settle();
		});
	}

	/** Moves a row for a key or a button, and scrolls no further than it takes to see all of it. */
	async #carry(row: ReorderRow, to: number): Promise<void> {
		await this.#travel(() => this.#options.onMove(row.index(), to), row);
		if (this.#keyed?.row === row) this.#dragging = row.index();
	}

	/** Has the app move rows about, and each spring from where it was to where it is now. */
	async #travel(change: () => void, shows?: ReorderRow): Promise<void> {
		this.#travelling = true;
		try {
			await this.#travels(change, shows);
		} finally {
			this.#travelling = false;
		}
	}

	async #travels(change: () => void, shows: ReorderRow | undefined): Promise<void> {
		const before = new Map([...this.#measure()].map(([row, { start }]) => [row, start + row.shift.value]));
		const focused = document.activeElement;
		const had = [...this.#rows].some((row) => row.element.contains(focused));
		change();
		await tick();
		this.#places = undefined;
		const held = this.#held;
		const places = this.#measure();
		if (shows?.element.isConnected) {
			// Where it will be, and not where it is drawn on its way there.
			const { element } = shows;
			const drawn = element.style.translate;
			element.style.translate = '';
			element.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: 'instant' });
			element.style.translate = drawn;
		}
		for (const [row, { start }] of places) {
			const was = before.get(row);
			if (row === held?.row) {
				row.shift.snapTo(held.top - this.#origin(held.region) - start);
				continue;
			}
			if (was === undefined || Math.abs(was - start - row.shift.value) < 0.1) continue;
			const { velocity } = row.shift;
			if (this.#motion.reduceMotion) {
				row.shift.snapTo(0);
				continue;
			}
			row.shift.snapTo(was - start);
			void row.shift.animateTo(0, aside, { velocity });
		}
		// Moving an element about in the page takes the focus from it.
		if (had && focused instanceof HTMLElement && document.activeElement !== focused) focusAgain(focused);
	}

	/** Where the top of what scrolls is in the window, counting what has been scrolled away. */
	#origin(region: ScrollRegion): number {
		const { scroller } = region;
		return scroller === document.documentElement ? -window.scrollY : scroller.getBoundingClientRect().top - scroller.scrollTop;
	}

	/** Kept until the page changes: a drag asks many times a second. */
	#measure(): Map<ReorderRow, { start: number; size: number }> {
		if (this.#places) return this.#places;
		const [any] = this.#rows;
		if (!any) return new Map();
		const origin = this.#origin(this.#held?.region ?? new ScrollRegion(any.element.parentElement ?? any.element, () => 'vertical'));
		this.#places = new Map(
			[...this.#rows].map((row) => {
				const { top, height } = row.element.getBoundingClientRect();
				return [row, { start: top - row.shift.value - origin, size: height }];
			}),
		);
		if (!this.#held) {
			const places = this.#places;
			this.#places = undefined;
			return places;
		}
		// Held past the last row it makes the list longer, which would then scroll
		// after it for ever. So the end is where it is without that.
		const { row, region } = this.#held;
		const { style } = row.element;
		const drawn = style.translate;
		style.translate = '';
		region.limit = region.scroller.scrollHeight - region.scroller.clientHeight;
		style.translate = drawn;
		return this.#places;
	}
}

export const innerReorderable = (state: ReorderableState): Inner => inside(state);
