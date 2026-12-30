import { getContext, setContext } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { RubberBand } from '../interaction/rubber-band.svelte.ts';
import type { Spring } from '../theme/generated/tokens.ts';
import type { Tween } from '../theme/motion.ts';
import { SpringValue } from '../theme/spring-value.ts';
import type { ThemeMotion } from '../theme/theme-motion.ts';
import type { DraggedSheet } from './sheet-drag.ts';
import { isHidden, partsId, peekId, SheetDetent } from './sheet-detent.ts';
import { aimedAnchor, nearestAnchor, resolveAnchors, type SheetAnchor } from './sheet-physics.ts';

export interface SheetStateOptions {
	/** Where it may rest, shortest first. Hidden, half and expanded, where this is left out. */
	detents?: readonly SheetDetent[];
	/** The first of them, where this is left out. */
	initialDetent?: SheetDetent;
	/** Answers whether it may go to a detent now. Where it says no, neither a finger nor `animateTo` takes it there. */
	confirmDetentChange?: (detent: SheetDetent) => boolean;
}

export const defaultDetents: readonly SheetDetent[] = [SheetDetent.hidden, SheetDetent.half, SheetDetent.expanded];

const noDetents =
	'SheetState was given no detents. A sheet needs at least one place to rest, and a list that was filtered may have nothing left in it. Keep SheetDetent.hidden if nothing else applies.';

/** What moving there by itself takes, which is Compose's own for a sheet that nobody threw. */
const slide: Tween = { duration: 300, easing: [0.4, 0, 0.2, 1] };
/** What share of a container a sheet pulled past its end can stretch by. */
const overshootShare = 1 / 12;
/** How near a detent, as a share of the way to the next, a drag has arrived at it. */
const arrivedShare = 0.03;

let inside: (state: SheetState) => InnerSheet;

/** A height that a sheet's drawing measures, and its state is told of. */
interface Measured {
	container: number;
	/** All of what is in it, from its top. */
	sheet: number;
	/** The same without the room its floating controls take. */
	bare: number;
	/** The foot of the peek anchor, or `NaN`. */
	peek: number;
	/** The pinned parts, or nothing. */
	parts: number;
	/** The most what is in it may take, and the top of a sheet that takes that much. */
	ceiling: number;
	fullTop: number;
}

export interface InnerSheet extends DraggedSheet {
	motion: ThemeMotion | undefined;
	/** The reader may send it away. */
	dismissible: boolean;
	scrollExpands: boolean;
	readonly measured: Measured;
	readonly anchors: readonly SheetAnchor[];
	readonly allowed: readonly SheetDetent[];
	/** Where it would rest with no room made in it for floating controls. */
	readonly bare: readonly SheetAnchor[];
	/** How far up what is in it is drawn from where it is laid out. */
	raised: number;
	readonly stretch: number;
	readonly lowest: number;
	readonly highest: number;
	/** Of its opacity, under reduced motion. */
	readonly presence: number;
	/** How far in it is, for a scrim behind it: whole at its lowest. */
	readonly arrived: number;
	/** The detent a finger has brought it to. */
	readonly arrivedAt: SheetDetent | undefined;
	/** What `peek` is measured to the foot of. */
	peekAnchor: HTMLElement | undefined;
	/** How much of what is below the bottom a list in it has room for already. */
	paddedBelow: number;
	/** Where a finger last threw it. */
	releasedTo: SheetDetent | undefined;
	/** How far toward its lowest from the next one up. */
	readonly collapse: number;
	/** The next place it may rest, up from where it is. */
	readonly above: SheetDetent | undefined;
	/** The next one down, of those that show. */
	readonly below: SheetDetent | undefined;
	offsetOf(detent: SheetDetent): number;
	willReach(detent: SheetDetent): boolean;
	/** The anchors, for something that watches them, have been heard of. */
	follow(anchors: readonly SheetAnchor[]): void;
	/** What draws it has gone. */
	forget(): void;
}

/**
 * Where a sheet is, and where it is going.
 *
 * ```svelte
 * const sheet = new SheetState({ detents: [SheetDetent.peek(140), SheetDetent.expanded] });
 *
 * <BottomSheet state={sheet}>…</BottomSheet>
 * ```
 */
export class SheetState {
	#detents = $state.raw<readonly SheetDetent[]>([]);
	#confirm: (detent: SheetDetent) => boolean;
	#settled = $state.raw<SheetDetent>(undefined!);
	#target = $state.raw<SheetDetent>(undefined!);
	#offset = $state(NaN);
	#moving = $state(false);
	#held = $state(false);
	#presence = $state(1);
	#releasedTo = $state.raw<SheetDetent>();
	#dismissible = $state(true);
	#scrollExpands = $state(true);
	#measured: Measured = $state({ container: 0, sheet: 0, bare: 0, peek: NaN, parts: 0, ceiling: NaN, fullTop: NaN });
	#peekAnchor = $state.raw<HTMLElement>();
	#paddedBelow = $state(0);
	#motion: ThemeMotion | undefined;
	#band = new RubberBand();
	#pending: { detent: SheetDetent; snap: boolean; done: () => void } | undefined;
	#backFrom = NaN;

	constructor({ detents = defaultDetents, initialDetent, confirmDetentChange = () => true }: SheetStateOptions = {}) {
		if (!detents.length) throw new Error(noDetents);
		const first = initialDetent ?? detents[0]!;
		if (!detents.some(({ id }) => id === first.id)) throw new Error(`initialDetent ${first.id} is not one of ${detents.map(({ id }) => id).join(', ')}`);
		this.#detents = detents;
		this.#confirm = confirmDetentChange;
		this.#settled = this.#target = first;
	}

	readonly #allowed = $derived(this.#detents.filter((each) => each.id === this.#settled.id || this.#confirm(each)));
	/** What `expanded` is worked out from: all the room there is, for something that has reached the most it may take. */
	readonly #resolving = $derived(this.#fullOf(this.#measured.sheet));
	#fullOf(sheet: number): number {
		const { ceiling, fullTop, container } = this.#measured;
		return ceiling > 0 && sheet >= ceiling - 0.5 ? Math.max(container - fullTop, sheet) : sheet;
	}
	readonly #bare = $derived.by(() => {
		const full = this.#fullOf(this.#measured.bare);
		return this.#allowed.filter((each) => !isHidden(each)).map((each) => ({ id: each.id, at: this.#resolve(each, full) }));
	});
	#raised = $state(0);
	readonly #anchors = $derived(this.#measured.container > 0 ? resolveAnchors(this.#allowed.map((each) => ({ id: each.id, at: this.#resolve(each) }))) : []);
	readonly #resting = $derived(this.#anchors.filter(({ id }) => id !== SheetDetent.hidden.id).map(({ at }) => at));
	readonly #lowest = $derived(this.#resting.length ? Math.max(...this.#resting) : NaN);
	readonly #highest = $derived(this.#resting.length ? Math.min(...this.#resting) : NaN);

	/** Where it may rest, shortest first. Set it for a sheet whose places depend on what is in it. */
	get detents(): readonly SheetDetent[] {
		return this.#detents;
	}
	set detents(detents) {
		if (!detents.length) throw new Error(noDetents);
		this.#detents = detents;
	}
	/** Where it last came to rest. */
	get currentDetent(): SheetDetent {
		return this.#settled;
	}
	/** Where it is going, or would go if it were let go of. */
	get targetDetent(): SheetDetent {
		if (!this.#held) return this.#target;
		return this.#named(nearestAnchor(this.#anchors, this.#offset)?.id) ?? this.#target;
	}
	/** Whether it is on its way somewhere by itself. */
	get isMoving(): boolean {
		return this.#moving;
	}
	get draggedByHand(): boolean {
		return this.#held;
	}
	get isVisible(): boolean {
		return !isHidden(this.#settled) || !isHidden(this.targetDetent);
	}
	/** Its top edge, from the top of what it is in, in pixels. `NaN` until it has been laid out. */
	get offset(): number {
		return this.#offset;
	}
	get visibleHeight(): number {
		return Number.isNaN(this.#offset) ? 0 : Math.max(0, this.#measured.container - this.#offset);
	}
	/** How much of it shows, from 0 to 1. */
	get visibleFraction(): number {
		const { sheet } = this.#measured;
		return sheet <= 0 ? 0 : Math.min(1, this.visibleHeight / sheet);
	}
	/** How far from the one it was at to the one it is going to, from 0 to 1. */
	get progress(): number {
		const [from, to] = [this.#at(this.#settled), this.#at(this.targetDetent)];
		if (from === undefined || to === undefined || from === to) return 1;
		return Math.min(1, Math.max(0, (this.#offset - from) / (to - from)));
	}

	/**
	 * Moves it there. Done when it has arrived, or been sent or taken somewhere else.
	 *
	 * @param detent Where to go. One that the sheet doesn't have, or isn't allowed, is ignored.
	 */
	async animateTo(detent: SheetDetent): Promise<void> {
		this.#backFrom = NaN;
		if (!this.#allowed.some(({ id }) => id === detent.id)) return;
		if (!this.#anchors.length) return this.#wait(detent, false);
		await this.#move(this.#anchored(detent));
	}
	/**
	 * Puts it there at once.
	 *
	 * @param detent Where to go. One that the sheet doesn't have, or isn't allowed, is ignored.
	 */
	async snapTo(detent: SheetDetent): Promise<void> {
		this.#backFrom = NaN;
		if (!this.#allowed.some(({ id }) => id === detent.id)) return;
		if (!this.#anchors.length) return this.#wait(detent, true);
		this.#snap(this.#anchored(detent));
	}
	/** Opens it, at the second of its places if there is one: half, and not a peek. */
	async show(): Promise<void> {
		const open = this.#allowed.filter((each) => !isHidden(each));
		const to = open[1] ?? open[0];
		if (to) await this.animateTo(to);
	}
	hide(): Promise<void> {
		return this.animateTo(SheetDetent.hidden);
	}
	/** To the last of its places. */
	async expand(): Promise<void> {
		const to = this.#allowed.findLast((each) => !isHidden(each));
		if (to) await this.animateTo(to);
	}
	/** To the first of its places that shows. */
	async partialExpand(): Promise<void> {
		const to = this.#allowed.find((each) => !isHidden(each));
		if (to) await this.animateTo(to);
	}
	/**
	 * Goes part of the way with a gesture that is still being made, `progress` from
	 * 0 to 1. End it with `animateTo` or `cancelBack`.
	 *
	 * @param towards Where the gesture is taking the sheet.
	 * @param progress How far through the gesture is, from 0 to 1.
	 * @param travel How much of the way a whole gesture takes it, from 0 to 1.
	 */
	followBack(towards: SheetDetent, progress: number, travel = 0.95): void {
		if (!this.#allowed.some(({ id }) => id === towards.id)) return;
		const to = this.#resolve(towards);
		if (Number.isNaN(this.#backFrom)) this.#backFrom = this.#offset;
		if (Number.isNaN(this.#backFrom) || !this.#anchors.length) return;
		const share = (value: number) => Math.min(1, Math.max(0, value));
		this.#place.stop();
		this.#moving = false;
		this.#offset = this.#backFrom + (to - this.#backFrom) * share(progress) * share(travel);
	}
	async cancelBack(): Promise<void> {
		this.#backFrom = NaN;
		await this.animateTo(this.#settled);
	}

	#named(id: string | undefined): SheetDetent | undefined {
		return this.#detents.find((each) => each.id === id);
	}
	#at(detent: SheetDetent): number | undefined {
		return this.#anchors.find(({ id }) => id === detent.id)?.at;
	}
	#resolve(detent: SheetDetent, sheet = this.#resolving): number {
		const { container, peek, parts } = this.#measured;
		const shown = detent.id === peekId && peek > 0 ? peek : detent.id === partsId && parts > 0 ? parts : detent.resolve(container, sheet);
		return container - Math.min(container, Math.max(0, shown));
	}
	/** Itself, or the one that is standing in for it because they are the same height. */
	#anchored(detent: SheetDetent): SheetDetent {
		if (this.#at(detent) !== undefined) return detent;
		return this.#named(nearestAnchor(this.#anchors, this.#resolve(detent))?.id) ?? detent;
	}
	/** Which a finger may leave it at. */
	readonly #landings = $derived(this.#anchors.filter(({ id }) => id !== SheetDetent.hidden.id || this.#dismissible || isHidden(this.#settled)));

	#wait(detent: SheetDetent, snap: boolean): Promise<void> {
		this.#pending?.done();
		return new Promise((done) => (this.#pending = { detent, snap, done }));
	}

	/** Where its movement started, and how far that was to go. Its end may move while it is on its way. */
	#way = { from: 0, span: 1 };
	#place = new SpringValue(0, {
		threshold: 0.5,
		onframe: () => {
			const { from, span } = this.#way;
			const to = this.#at(this.#target) ?? from + span;
			this.#offset = from + (this.#place.value - from) * ((to - from) / span);
		},
	});

	async #slide(target: SheetDetent, by: Spring | Tween, velocity = 0): Promise<void> {
		const to = this.#at(target);
		if (to === undefined) return;
		this.#target = target;
		const from = this.#offset;
		if (Math.abs(to - from) < 0.5) {
			this.#place.stop();
			this.#offset = to;
			this.#rest(target);
			return;
		}
		// Stopped first, which is what tells whoever was waiting that it isn't going there.
		this.#place.stop();
		this.#way = { from, span: to - from };
		this.#place.snapTo(from);
		this.#moving = true;
		if (await this.#place.animateTo(to, by, { velocity })) this.#rest(target);
	}
	#rest(detent: SheetDetent) {
		this.#moving = false;
		this.#settled = this.#target = detent;
	}
	#snap(detent: SheetDetent) {
		this.#place.stop();
		this.#offset = this.#at(detent) ?? this.#offset;
		this.#rest(detent);
	}

	#fade = new SpringValue(1, { onframe: () => (this.#presence = this.#fade.value) });
	async #move(target: SheetDetent): Promise<void> {
		this.#held = false;
		if (!this.#motion?.reduceMotion) {
			if (!isHidden(target)) this.#fade.snapTo(1);
			await this.#slide(target, slide);
			return;
		}
		// It goes nowhere under reduced motion, and comes and goes where it rests.
		if (isHidden(target)) {
			this.#target = target;
			this.#moving = true;
			if (!(await this.#fade.animateTo(0, this.#motion.tween('exit')))) return;
			this.#snap(target);
			this.#fade.snapTo(1);
			return;
		}
		if (isHidden(this.#settled)) this.#fade.snapTo(0);
		this.#snap(target);
		await this.#fade.animateTo(1, this.#motion.tween('fast'));
	}

	#follow(anchors: readonly SheetAnchor[]) {
		if (!anchors.length) return;
		const held = anchors.some(({ id }) => id === this.#target.id);
		if (Number.isNaN(this.#offset)) {
			const at = held ? this.#target : this.#anchored(this.#target);
			this.#offset = this.#at(at)!;
			this.#settled = this.#target = at;
		} else if (!held) {
			const at = this.#named(nearestAnchor(anchors, this.#moving ? this.#resolve(this.#target) : this.#offset)!.id)!;
			this.#target = at;
			if (!this.#moving && !this.#held) this.#snap(at);
		} else if (!this.#moving && !this.#held && Number.isNaN(this.#backFrom)) {
			this.#offset = this.#at(this.#target)!;
		}
		const pending = this.#pending;
		if (!pending) return;
		this.#pending = undefined;
		void (pending.snap ? this.snapTo(pending.detent) : this.animateTo(pending.detent)).then(pending.done);
	}

	#drag(by: number): number {
		const paid = this.#band.payBack(by);
		const offered = by - paid;
		const ats = this.#anchors.map(({ at }) => at);
		// Held up at its lowest, for one the reader may not close.
		const floor = this.#dismissible || isHidden(this.#settled) ? Math.max(...ats) : this.#lowest;
		const to = Math.min(Math.max(floor, this.#offset), Math.max(Math.min(...ats), this.#offset + offered));
		const used = to - this.#offset;
		this.#offset = to;
		const over = offered - used;
		return paid + used + (over === 0 ? 0 : this.#band.pull(over, this.#measured.container * overshootShare));
	}

	#release(velocity: number) {
		const motion = this.#motion!;
		this.#held = false;
		void this.#band.release(motion.spring('gentle'));
		const to = this.#named(aimedAnchor(this.#landings, this.#offset, velocity)?.id);
		if (!to) return;
		this.#releasedTo = to;
		void this.#slide(to, motion.spring('gentle'), velocity);
	}

	readonly #inner: InnerSheet = this.#makeInner();
	#makeInner(): InnerSheet {
		const state = this;
		return {
			get motion() {
				return state.#motion;
			},
			set motion(motion) {
				state.#motion = motion;
			},
			get dismissible() {
				return state.#dismissible;
			},
			set dismissible(dismissible) {
				state.#dismissible = dismissible;
			},
			get scrollExpands() {
				return state.#scrollExpands;
			},
			set scrollExpands(expands) {
				state.#scrollExpands = expands;
			},
			get peekAnchor() {
				return state.#peekAnchor;
			},
			set peekAnchor(element) {
				state.#peekAnchor = element;
			},
			get paddedBelow() {
				return state.#paddedBelow;
			},
			set paddedBelow(by) {
				state.#paddedBelow = by;
			},
			get releasedTo() {
				return state.#releasedTo;
			},
			set releasedTo(detent) {
				state.#releasedTo = detent;
			},
			get measured() {
				return state.#measured;
			},
			get anchors() {
				return state.#anchors;
			},
			get allowed() {
				return state.#allowed;
			},
			get bare() {
				return state.#bare;
			},
			get raised() {
				return state.#raised;
			},
			set raised(by) {
				state.#raised = by;
			},
			// One that fills what it is in has nothing under it to show, and gives without being seen to.
			get stretch() {
				return state.#highest > 0.5 ? state.#band.offset : 0;
			},
			get lowest() {
				return state.#lowest;
			},
			get highest() {
				return state.#highest;
			},
			get presence() {
				return state.#presence;
			},
			get arrived() {
				const { container } = state.#measured;
				const shown = container - state.#lowest;
				return (shown > 0 ? Math.min(1, state.visibleHeight / shown) : state.visibleFraction) * state.#presence;
			},
			get arrivedAt() {
				const at = state.#offset;
				const here = nearestAnchor(state.#anchors, at);
				if (!here || here.id === SheetDetent.hidden.id) return undefined;
				const others = state.#anchors.filter((each) => each !== here && (at === here.at || (each.at - here.at) * (at - here.at) > 0));
				const span = Math.min(...others.map((each) => Math.abs(each.at - here.at)));
				return Math.abs(here.at - at) <= span * arrivedShare ? state.#named(here.id) : undefined;
			},
			get collapse() {
				const [lowest, next] = state.#resting.toSorted((a, b) => b - a);
				if (lowest === undefined || next === undefined) return 0;
				return Math.min(1, Math.max(0, (state.#offset - next) / (lowest - next)));
			},
			get cutOff() {
				return state.#measured.sheet > state.visibleHeight + 0.5;
			},
			get above() {
				const above = state.#anchors.filter(({ at }) => at < state.#offset - 0.5);
				return state.#named(nearestAnchor(above, state.#offset)?.id);
			},
			get below() {
				const below = state.#anchors.filter(({ id, at }) => id !== SheetDetent.hidden.id && at > state.#offset + 0.5);
				return state.#named(nearestAnchor(below, state.#offset)?.id);
			},
			get steps() {
				return state.#resting.length > 1;
			},
			get scrollsInPlace() {
				return !state.#scrollExpands && state.#offset < state.#lowest - 0.5;
			},
			get landing() {
				return !state.#scrollExpands && state.#moving && !isHidden(state.#target) && (state.#at(state.#target) ?? NaN) < state.#lowest - 0.5;
			},
			get opening() {
				return state.#moving && !isHidden(state.#target) && (state.#at(state.#target) ?? NaN) <= state.#highest + 0.5;
			},
			get moving() {
				return state.#moving;
			},
			get expanded() {
				return state.#offset <= state.#highest + 0.5;
			},
			offsetOf: (detent) => (state.#measured.container > 0 ? state.#resolve(detent) : NaN),
			willReach: (detent) => state.#resolve(state.targetDetent) <= state.#resolve(detent) + 0.5,
			hold() {
				state.#backFrom = NaN;
				state.#place.stop();
				state.#fade.snapTo(1);
				state.#moving = false;
				state.#held = true;
				state.#releasedTo = undefined;
			},
			carryOn() {
				state.#held = false;
				void state.#slide(state.#target, state.#motion!.spring('gentle'));
			},
			drag: (by) => state.#drag(by),
			release: (velocity) => state.#release(velocity),
			follow: (anchors) => state.#follow(anchors),
			forget() {
				state.#pending?.done();
				state.#pending = undefined;
				state.#place.stop();
				state.#fade.snapTo(1);
				state.#moving = state.#held = false;
				state.#settled = state.#target;
				state.#offset = NaN;
				state.#measured = { container: 0, sheet: 0, bare: 0, peek: NaN, parts: 0, ceiling: NaN, fullTop: NaN };
			},
		};
	}

	static {
		inside = (state) => state.#inner;
	}
}

/** What the library's own sheets need of it, and an app doesn't. */
export const innerSheet = (state: SheetState): InnerSheet => inside(state);

/** What a sheet tells what is in it, besides its state. */
export interface SheetSurroundings {
	/** Whether a drag handle has made room above. */
	readonly banded: boolean;
	/** A header with buttons in it is there, and they reach up into the handle's band. Gives what to call when it goes. */
	reachUp(): () => void;
}

const key = Symbol('kontour-sheet');

export function provideSheet(sheet: SheetState | undefined, surroundings?: SheetSurroundings): void {
	setContext(key, sheet);
	setContext(surroundingsKey, surroundings);
}
const surroundingsKey = Symbol('kontour-sheet-surroundings');
export const sheetSurroundings = (): SheetSurroundings | undefined => getContext<SheetSurroundings | undefined>(surroundingsKey);

/** The sheet a component is in, if it is in one. */
export const enclosingSheet = (): SheetState | undefined => getContext<SheetState | undefined>(key);

/**
 * What closes the sheet a component is in, or nothing where it isn't in one, or
 * is in one that doesn't close. Call it while the component is being set up.
 */
export function closeEnclosingSheet(): (() => void) | undefined {
	const sheet = enclosingSheet();
	return sheet?.detents.some(isHidden) ? () => void sheet.hide() : undefined;
}

const widthKey = Symbol('kontour-sheet-width');
/** For a sheet that is the whole of what the reader is doing, which may be wider than one beside a page. */
export const provideSheetMaxWidth = (widest: () => number): void => void setContext(widthKey, widest);
export const sheetMaxWidth = (): (() => number) | undefined => getContext<(() => number) | undefined>(widthKey);

/**
 * What `SheetDetent.peek` shows down to the foot of, so that a peek is as tall as
 * the header, whatever that is at the reader's size of text.
 *
 * ```svelte
 * <SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
 * ```
 *
 * Not on what is `position: sticky`, or is in it: that is further down its list the
 * more the list is scrolled, and the peek would grow with it.
 *
 * @param state The state of the sheet it is in.
 */
export const sheetPeekAnchor =
	(state: SheetState): Attachment<HTMLElement> =>
	(element) => {
		const inner = innerSheet(state);
		inner.peekAnchor = element;
		return () => {
			if (inner.peekAnchor === element) inner.peekAnchor = undefined;
		};
	};

/**
 * Keeps something at the foot of what a sheet shows, wherever the sheet is: a
 * total under a list, in a sheet with `scrollExpands={false}`.
 *
 * @param state The state of the sheet it is in.
 */
export const atVisibleFoot =
	(state: SheetState): Attachment<HTMLElement> =>
	(element) => {
		const inner = innerSheet(state);
		$effect(() => {
			element.style.translate = `0 ${inner.paddedBelow - Math.max(0, inner.measured.sheet - state.visibleHeight) + inner.raised}px`;
		});
		return () => (element.style.translate = '');
	};
