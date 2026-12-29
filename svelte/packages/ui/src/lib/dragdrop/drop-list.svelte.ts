import { tick, untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { focusAgain } from '../input/input-kind.ts';
import { CarriedPlace } from '../nav/strip-places.ts';
import type { Shape } from '../theme/css.ts';
import { SpringValues } from '../theme/spring-value.ts';
import { placeAt, type Along, type Box, type Point } from './drag-maths.ts';
import { enclosingDragHost, Target, type DragSession, type DragType, type DropPlaces, type DropStatus } from './drag-host.svelte.ts';
import { previewShape } from './drag-source.svelte.ts';
import { registers, takeOutside, type TakesOutside } from './drop-target.svelte.ts';
import type { ExternalDrops } from './external-drops.ts';
import { ScrollRegion, type DragOrientation } from './scroll-region.ts';

/** What was let go in a list, and where. */
export interface DropEvent<T> {
	/** What was being dragged, as its source gave it. */
	payload: T;
	/** Where it goes, counted as if it had been taken out of the list already. */
	index: number;
	/** Where it was in the list it came from, and `null` where it came from a `dragSource`. */
	fromIndex: number | null;
	/** The list it came from, which may be this one. */
	fromList: DropListState<T> | null;
}

/** What a list that things are dragged into and out of is given. */
export interface DropListOptions<T> {
	/** What kind of thing is in it. Lists of one type give to each other. */
	type: DragType<T>;
	/** What is in it, in order. The list never changes it. */
	items: () => readonly T[];
	/** Which one an item is, whatever its place. */
	key: (item: T) => string | number;
	/** What the list is called, to a screen reader: "To do". */
	label: string;
	/** What an item is called. */
	itemLabel: (item: T) => string;
	/** Something was let go in it. Take it out of `fromList`'s items at `fromIndex`, and put it in at `index`. */
	onDrop: (drop: DropEvent<T>) => void;
	/** Whether it would take this one. */
	accepts?: (item: T) => boolean;
	/** Whether this one can be picked up. */
	canDrag?: (item: T) => boolean;
	/** The shape of the shadow under what is carried: the item's own. */
	previewShape?: Shape;
	/** What it takes from outside the page. It can be a function, for terms that change. */
	external?: ExternalDrops | (() => ExternalDrops | undefined);
}

/** What the library's own lists say besides, and an app can't: `DocumentTabs` is one. */
export interface OwnTerms {
	/** How far an item is pulled from the list before it comes away, in pixels. Until then it slides along it, and `Infinity` is never. */
	tearOff?: number;
	/** Whether only its own items land in it, and they in nothing else. */
	ownOnly?: boolean;
}

/** An item as the page has it. */
export interface ItemElement {
	slot: HTMLElement;
	/** Where the focus goes for it. */
	focus: () => HTMLElement | undefined;
}

/** How far each item is drawn from where the page has it. */
const shifts = new WeakMap<HTMLElement, SpringValues>();

export function shiftOf(slot: HTMLElement): SpringValues {
	let shift = shifts.get(slot);
	if (!shift) {
		const made = new SpringValues([0, 0], {
			threshold: 0.1,
			onframe: () => (slot.style.translate = made.values.every((each) => each === 0) ? '' : `${made.values[0]}px ${made.values[1]}px`),
		});
		shifts.set(slot, (shift = made));
	}
	return shift;
}

/** Where the page has an item, wherever it is drawn. */
export function placeOf(slot: HTMLElement): Box {
	const { left, top, right, bottom } = slot.getBoundingClientRect();
	const [x, y] = shiftOf(slot).values;
	return { left: left - x!, top: top - y!, right: right - x!, bottom: bottom - y! };
}

interface Measured {
	/** Where each item starts along what the list scrolls, and how long it is, by its place in the list. */
	items: Along[];
	start: number;
	end: number;
}

/** A list's own side of a drag. */
export class ListTarget<T> extends Target implements DropPlaces {
	readonly #owner: DropListState<T>;
	readonly options: DropListOptions<T>;
	readonly own: OwnTerms;
	override readonly places: DropPlaces = this;

	/** Where the gap is, counted without what is carried. */
	gapIndex = $state<number>();
	gapSize = $state.raw({ width: 0, height: 0 });
	gapElement: HTMLElement | undefined;
	vertical = $state(true);
	rtl = $state(false);
	readonly elements = new Map<string | number, ItemElement>();

	outside = $state<DropStatus>('idle');
	/** Where something from outside the page would go. */
	outsideIndex = $state<number>();

	#measured: Measured | undefined;
	#ridden: CarriedPlace | undefined;
	/** Where its items are drawn, for whatever slides them. */
	picture: (() => Map<HTMLElement, Point>) | undefined;
	#still: Map<HTMLElement, Point> | undefined;

	constructor(owner: DropListState<T>, options: DropListOptions<T>, own: OwnTerms) {
		super(options.type as unknown as DragType<never>, () => options.label);
		this.#owner = owner;
		this.options = options;
		this.own = own;
	}

	get items(): readonly T[] {
		return this.options.items();
	}
	get size(): number {
		return this.items.length;
	}
	get ownOnly(): boolean {
		return this.own.ownOnly ?? false;
	}
	get tearOff(): number | undefined {
		return this.own.tearOff;
	}

	indexOf(payload: unknown): number | undefined {
		const wanted = this.options.key(payload as T);
		const at = this.items.findIndex((each) => this.options.key(each) === wanted);
		return at < 0 ? undefined : at;
	}

	accepts(payload: unknown, from?: DropPlaces): boolean {
		if (from && from !== this && (this.ownOnly || from.ownOnly)) return false;
		return this.options.accepts?.(payload as T) ?? true;
	}

	count(session: DragSession): number {
		return this.size + (session.spec.from === this ? 0 : 1);
	}

	place(session: DragSession, index: number): void {
		if (session.size.width) this.gapSize = session.size;
		this.gapIndex = index;
		session.index = index;
	}

	override over(session: DragSession): void {
		const from = session.spec.from === this ? session.fromIndex : undefined;
		if (!this.accepts(session.payload, session.spec.from?.places)) {
			// It makes no room for what it won't have, and one of its own is still in its place.
			this.#ridden = undefined;
			this.gapSize = session.size;
			this.gapIndex = from;
			session.index = from;
			return;
		}
		const { items } = this.#measure();
		const others = items.filter((each) => each.place !== from).map((each) => (from !== undefined && each.place > from ? { ...each, place: each.place - 1 } : each));
		const size = this.vertical ? session.size.height : session.size.width;
		const centre = this.#along(session.middle);
		const last = this.count(session) - 1;
		if (session.riding === this && this.gapIndex !== undefined) {
			this.#ridden ??= new CarriedPlace(this.gapIndex);
			this.#ridden.index = this.gapIndex;
			this.#ridden.move(centre - size / 2, size, others);
			return this.place(session, Math.min(last, this.#ridden.index));
		}
		this.#ridden = undefined;
		this.place(session, placeAt(centre, others, last, this.gapIndex));
	}

	override leave(): void {
		this.gapIndex = undefined;
		this.#ridden = undefined;
	}

	override changes(session: DragSession): boolean {
		return !(session.spec.from === this && this.gapIndex === session.fromIndex);
	}

	override landing(session: DragSession): Box | undefined {
		const own = session.spec.from === this && (this.gapIndex === undefined || this.gapIndex === session.fromIndex);
		const element = own ? this.elements.get(this.options.key(session.payload as T))?.slot : this.gapElement;
		if (!element?.isConnected) return undefined;
		const { left, top } = placeOf(element);
		return { left, top, right: left + session.size.width, bottom: top + session.size.height };
	}

	drop(session: DragSession): void {
		if (this.gapIndex === undefined) return;
		const from = session.spec.from as ListTarget<T> | undefined;
		this.options.onDrop({ payload: session.payload as T, index: this.gapIndex, fromIndex: session.fromIndex ?? null, fromList: from ? from.#owner : null });
	}

	run(): readonly [number, number] {
		const box = this.box()!;
		const { start, end } = this.#measure();
		const length = this.vertical ? box.bottom - box.top : box.right - box.left;
		const scrolled = this.#scrolled();
		const low = Math.max(0, Math.min(length, start - scrolled));
		const high = Math.max(low, Math.min(length, end - scrolled));
		if (this.vertical) return [box.top + low, box.top + high];
		return this.rtl ? [box.right - high, box.right - low] : [box.left + low, box.left + high];
	}

	remeasure(): void {
		this.#measured = undefined;
	}

	hold(): void {
		if (!this.box()) return;
		this.remeasure();
		this.#measure();
		const still = (this.#still = untrack(() => this.picture?.()));
		// Kept for the drawing that comes of this, and no other.
		void tick().then(() => still === this.#still && (this.#still = undefined));
	}
	takeStill(): Map<HTMLElement, Point> | undefined {
		const still = this.#still;
		this.#still = undefined;
		return still;
	}

	focus(payload: unknown): void {
		focusAgain(this.elements.get(this.options.key(payload as T))?.focus());
	}

	/** Which way it runs, by how its items are laid out. */
	orient(): void {
		const element = this.element;
		const inside = this.elements.values().next().value?.slot.parentElement ?? element;
		if (!element || !inside) return;
		const { display, flexDirection, gridAutoFlow } = getComputedStyle(inside);
		this.vertical = !((display.includes('flex') && flexDirection.startsWith('row')) || (display.includes('grid') && gridAutoFlow.startsWith('column')));
		this.rtl = getComputedStyle(element).direction === 'rtl';
	}

	/** Follows something from outside the page. */
	outsideOver(at: Point): void {
		const { items } = this.#measure();
		this.outsideIndex = placeAt(this.#along(at), items, this.size);
	}

	/** Half the room between an item and the one before, where the line goes. */
	halfGap(index: number): number {
		const { items } = this.#measure();
		const [before, after] = [items[index - 1], items[index]];
		return before && after ? (after.start - before.start - before.size) / 2 : 0;
	}

	#scrolled(): number {
		return this.vertical ? this.element!.scrollTop : Math.abs(this.element!.scrollLeft);
	}

	/** How far along what the list scrolls somewhere in the window is. */
	#along({ x, y }: Point): number {
		const box = this.box();
		if (!box) return 0;
		return (this.vertical ? y - box.top : this.rtl ? box.right - x : x - box.left) + this.#scrolled();
	}

	/** Kept until the list is drawn again: a drag asks many times a second, and what moves aside meanwhile only looks as if it has. */
	#measure(): Measured {
		if (this.#measured) return this.#measured;
		const items: Along[] = [];
		const stretch = (element: HTMLElement) => {
			const box = placeOf(element);
			const start = this.#along({ x: this.rtl ? box.right : box.left, y: box.top });
			return { start, size: this.vertical ? box.bottom - box.top : box.right - box.left };
		};
		this.items.forEach((item, place) => {
			const slot = this.elements.get(this.options.key(item))?.slot;
			if (slot?.isConnected) items.push({ place, ...stretch(slot) });
		});
		const all = this.gapElement?.isConnected ? [...items, stretch(this.gapElement)] : items;
		const lying = all.filter((each) => each.size > 0);
		return (this.#measured = {
			items,
			start: lying.length ? Math.min(...lying.map((each) => each.start)) : 0,
			end: lying.length ? Math.max(...lying.map((each) => each.start + each.size)) : 0,
		});
	}
}

let inside: <T>(state: DropListState<T>) => ListTarget<T>;
let terms: OwnTerms | undefined;

/**
 * A list whose items can be dragged: about it, and to another of the same type.
 * `dropList` joins it to the element that holds them, and `DragItems` draws them.
 *
 * ```ts
 * const lane = new DropListState({
 * 	type: taskType,
 * 	items: () => tasks,
 * 	key: (task) => task.id,
 * 	label: 'To do',
 * 	itemLabel: (task) => task.title,
 * 	onDrop: move,
 * });
 * ```
 *
 * ```svelte
 * <div class="lane" {@attach dropList(lane)}>
 * 	<DragItems state={lane}>
 * 		{#snippet children(task)}<ListItem label={task.title} />{/snippet}
 * 	</DragItems>
 * </div>
 * ```
 */
export class DropListState<T> {
	readonly #target: ListTarget<T>;

	static {
		inside = (state) => state.#target;
	}

	constructor(options: DropListOptions<T>) {
		this.#target = new ListTarget(this, options, terms ?? {});
	}

	get label(): string {
		return this.#target.label;
	}

	/** How what is being dragged stands with it. */
	get status(): DropStatus {
		return this.#target.outside === 'idle' ? this.#target.status : this.#target.outside;
	}

	/** Where what is over it would go, and `null` while nothing is. */
	get dropIndex(): number | null {
		return this.#target.gapIndex ?? this.#target.outsideIndex ?? null;
	}
}

export const targetOf = <T>(state: DropListState<T>): ListTarget<T> => inside(state);

/** A list of the library's own, with terms an app can't ask for. */
export function ownDropList<T>(options: DropListOptions<T>, own: OwnTerms): DropListState<T> {
	terms = own;
	try {
		return new DropListState(options);
	} finally {
		terms = undefined;
	}
}

export const shapeOf = <T>(target: ListTarget<T>): Shape => target.options.previewShape ?? previewShape;

/**
 * Makes an element the place a `DropListState`'s items are in, and are dropped in.
 * It scrolls as a drag comes near its ends. Give it a height that isn't its
 * items', so that an empty one can still be dropped on.
 *
 * @param state The list's own state, which has what it takes and what it does with it.
 */
export function dropList<T>(state: DropListState<T>, options: { /** Nothing can be dropped in it. */ disabled?: boolean } = {}): Attachment<HTMLElement> {
	return joinsList(state, options, enclosingDragHost);
}

/** The same, for a list that may have to look after what it carries by itself. */
export function joinsList<T>(state: DropListState<T>, options: { disabled?: boolean }, enclosing: typeof enclosingDragHost): Attachment<HTMLElement> {
	return (element) => {
		const target = inside(state);
		target.element = element;
		target.orient();
		if (options.disabled) return;
		element.setAttribute('data-k-drop-list', '');
		const found = enclosing();
		const stopInside = registers(target, element, found);
		const region = new ScrollRegion(element, () => (target.vertical ? 'vertical' : 'horizontal'));
		const regions = found?.host.regions;
		regions?.add(region);
		const { external } = target.options;
		const takes: TakesOutside = {
			external: typeof external === 'function' ? external : () => external,
			mark(status) {
				target.outside = status;
				if (status !== 'over') target.outsideIndex = undefined;
			},
			over(at) {
				target.outsideOver(at);
			},
			index: () => target.outsideIndex ?? null,
		};
		const stopOutside = external ? takeOutside(takes, element) : undefined;
		return () => {
			stopInside?.();
			stopOutside?.();
			regions?.delete(region);
			element.removeAttribute('data-k-drop-list');
		};
	};
}

/**
 * Scrolls an element, or what it is in where it doesn't scroll itself, as a drag
 * comes near one of its ends. A `dropList` does this by itself. Give it to
 * whatever else scrolls round one: a board of lanes, or the page.
 *
 * ```svelte
 * <div class="board" {@attach dragAutoScroll({ orientation: 'horizontal' })}>…</div>
 * ```
 */
export function dragAutoScroll({ orientation = 'vertical', disabled = false }: { /** Which way it scrolls. */ orientation?: DragOrientation; /** A drag held at its edge doesn't scroll it. */ disabled?: boolean } = {}): Attachment<HTMLElement> {
	return (element) => {
		const host = disabled ? undefined : enclosingDragHost()?.host;
		if (!host) return;
		const region = new ScrollRegion(element, () => orientation);
		host.regions.add(region);
		return () => host.regions.delete(region);
	};
}
