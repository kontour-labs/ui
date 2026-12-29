import { getContext, setContext } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { SvelteMap } from 'svelte/reactivity';
import { topShift } from './sheet-geometry.ts';
import { planBelt, sideMargin, type BeltPlan } from './controls-belt.ts';

/**
 * Where a floating control goes once the sheet is at the top of the screen and
 * there is no room above it.
 *
 * - `ridesOff`: off the top with the sheet, for what means nothing once the sheet covers what is behind it.
 * - `top`: into the top of the sheet, for what says what the sheet is showing.
 * - `bottom`: round to the foot of the sheet, for what the reader still wants at hand.
 * - `beside`: out of the sheet's side and down its edge, or to `otherwise` where there is no room there.
 */
export type FloatingControlKind = 'ridesOff' | 'top' | 'bottom' | 'beside';

/** Where a sheet's floating control is, and what it does as the sheet moves: a kind alone, or one with its options. */
export type FloatingControlPlacement =
	| FloatingControlKind
	| { kind: 'ridesOff' | 'bottom' }
	| {
			kind: 'top';
			/** Whether it scrolls away with what is in the sheet. Yes, where it is left out. */
			scrolls?: boolean;
	  }
	| {
			kind: 'beside';
			/** Where it goes on a sheet as wide as its window. `bottom`, where it is left out. */
			otherwise?: Exclude<FloatingControlPlacement, 'beside' | { kind: 'beside' }>;
	  };

export interface PlacedControl {
	kind: FloatingControlKind;
	scrolls: boolean;
	x: number;
	y: number;
	width: number;
	height: number;
}

/** What the room is worked out from, which the sheet says. */
export interface ControlsAround {
	readonly offset: number;
	readonly resting: readonly { id: string; at: number }[];
	/** The same, without the room that is made for the controls. */
	readonly bare: readonly { id: string; at: number }[];
	readonly container: number;
	readonly width: number;
	readonly left: number;
	readonly across: number;
	readonly safeTop: number;
	readonly lift: number;
	readonly handle: number;
	/** What is kept clear at the foot of what is in it. */
	readonly foot: number;
	readonly reduceMotion: boolean;
	topAt(raw: number): number;
}

export const controlsGap = 8;
const clamp = (value: number, least: number, most: number) => Math.min(Math.max(value, least), most);

/** A page in the sheet that takes the room at the top for itself. */
interface Page {
	readonly element: HTMLElement;
	scrolled: number;
}

export class ControlsRoom {
	readonly around: ControlsAround;
	rowHeight = $state(0);
	/** How far what is in the sheet has been scrolled. */
	scrolled = $state(0);
	readonly placed = new SvelteMap<object, PlacedControl>();
	readonly pages = new SvelteMap<Page, true>();

	constructor(around: ControlsAround) {
		this.around = around;
	}

	#tallest(which: (control: PlacedControl) => boolean): number {
		const tallest = Math.max(0, ...[...this.placed.values()].filter(which).map(({ height }) => height));
		return tallest && tallest + controlsGap;
	}
	readonly span = $derived.by(() => this.rowHeight + controlsGap);
	readonly #full = $derived.by(() => this.#tallest(({ kind }) => kind === 'top'));
	readonly #foot = $derived.by(() => this.#tallest(({ kind }) => kind === 'bottom'));
	/** The first place it rests at which the row no longer fits above it. */
	readonly #entry = $derived.by(() => {
		const { around, rowHeight } = this;
		if (rowHeight <= 0 || Number.isNaN(around.offset)) return undefined;
		const { bare, resting, safeTop } = around;
		const short = bare.filter(({ at }) => around.topAt(at) <= safeTop + this.span + 0.5).toSorted((a, b) => b.at - a.at)[0];
		return short && (resting.find(({ id }) => id === short.id)?.at ?? NaN);
	});
	/** How far the controls are on their way, from riding above the sheet to where they go. */
	readonly progress = $derived.by(() => {
		const entry = this.#entry;
		return entry === undefined || Number.isNaN(entry) ? 0 : clamp(1 - (this.around.offset - entry) / this.span, 0, 1);
	});
	/** All of what is made at the top, for a sheet that gets there. It is counted from the start, so that it lands once. */
	readonly reserved = $derived.by(() => (this.#entry === undefined ? 0 : this.#full));
	/** The part of it that a control which stays put keeps from scrolling. */
	readonly fixed = $derived.by(() => (this.reserved ? this.#tallest(({ kind, scrolls }) => kind === 'top' && !scrolls) : 0));
	/** How much of it is made now: as fast as the content would rise without it, so that the content stands still. */
	readonly top = $derived.by(() => {
		const { reserved, around } = this;
		if (!reserved) return 0;
		const held = Math.max(around.topAt(this.#entry!), around.safeTop);
		return clamp(held + reserved - Math.max(around.topAt(around.offset), around.safeTop), 0, reserved);
	});
	readonly scrolledAway = $derived.by(() => {
		const page = [...this.pages.keys()].findLast(({ element }) => element.isConnected);
		return Math.min(page?.scrolled ?? this.scrolled, this.reserved - this.fixed) * this.progress;
	});
	readonly shownTop = $derived.by(() => Math.max(0, this.top - this.scrolledAway));
	readonly bottom = $derived.by(() => this.#foot * this.progress);
	readonly rowTop = $derived.by(() => this.around.topAt(this.around.offset) - this.span);

	readonly #toRight = $derived.by(() => this.around.width - this.around.left - this.around.across >= this.around.left);
	besideFits(width: number): boolean {
		const { width: all, left, across } = this.around;
		const widest = Math.max(width, ...[...this.placed.values()].filter(({ kind }) => kind === 'beside').map((each) => each.width));
		return all > 0 && Math.max(all - left - across, left) >= widest + sideMargin * 2;
	}
	readonly #belt = $derived.by(() => {
		const beside = [...this.placed].filter(([, { kind }]) => kind === 'beside');
		const { left, across, safeTop } = this.around;
		const plans = planBelt(
			beside.map(([, control]) => control),
			{ safe: safeTop, rowLeft: left, sheetLeft: left, sheetRight: left + across, toRight: this.#toRight },
		);
		return new Map(beside.map(([key], index) => [key, plans[index]!]));
	});
	plan(key: object): BeltPlan | undefined {
		return this.#belt.get(key);
	}
	/** Where a `top` control stands once it is in: under the handle. */
	inside(): number {
		const { around } = this;
		const now = around.topAt(around.offset);
		const top = this.#entry === undefined || Number.isNaN(this.#entry) ? now : Math.min(around.topAt(this.#entry), now);
		return top + topShift(around.safeTop, top) + around.handle;
	}
}

const key = Symbol('kontour-sheet-controls');
export const provideControlsRoom = (room: ControlsRoom): void => void setContext(key, room);
export const enclosingControlsRoom = (): ControlsRoom | undefined => getContext<ControlsRoom | undefined>(key);

const scroller = (element: HTMLElement): HTMLElement | undefined => {
	for (let each: HTMLElement | null = element; each && !each.hasAttribute('data-k-sheet'); each = each.parentElement) {
		if (/auto|scroll/.test(getComputedStyle(each).overflowY)) return each;
	}
	return undefined;
};

/**
 * For the outermost element of each page in a sheet that has several, or for a
 * list in it that scrolls by itself: the room a `top` control needs is then at the
 * top of that, and moves and scrolls with it, and not of the whole sheet.
 *
 * Call it while the component is being set up:
 *
 * ```svelte
 * const room = floatingControlsRoom();
 *
 * <div class="page" {@attach room}>…</div>
 * ```
 */
export function floatingControlsRoom(): Attachment<HTMLElement> {
	const room = enclosingControlsRoom();
	return (element) => {
		if (!room) return;
		const page: Page = $state({ element, scrolled: 0 });
		const own = parseFloat(getComputedStyle(element).paddingTop) || 0;
		const scrolls = scroller(element);
		const follow = () => (page.scrolled = scrolls?.scrollTop ?? 0);
		follow();
		scrolls?.addEventListener('scroll', follow, { passive: true });
		room.pages.set(page, true);
		$effect(() => {
			element.style.paddingTop = `${own + room.top}px`;
		});
		return () => {
			scrolls?.removeEventListener('scroll', follow);
			room.pages.delete(page);
			element.style.paddingTop = '';
		};
	};
}
