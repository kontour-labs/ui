import { flushSync, tick, untrack } from 'svelte';
import { enclosingShown, enclosingOverlayHost, innerHost, type OverlayHostState, type Shown } from '../overlay/overlay-host-state.svelte.ts';
import { SpringValue, SpringValues } from '../theme/spring-value.ts';
import type { Strings } from '../theme/generated/strings.ts';
import type { LocaleFormats } from '../locale/locale-formats.ts';
import type { ThemeMotion } from '../theme/theme-motion.ts';
import type { Carried } from './carried.ts';
import DragLayer from './DragLayer.svelte';
import { EdgeScroll, type ScrollRegion } from './scroll-region.ts';
import { areaOf, beyond, keyStep, lean, pull, readingOrder, within, type Box, type KeyStep, type Point } from './drag-maths.ts';

/**
 * Where a target stands with what is being dragged: nothing is, something it
 * would take is, that is over it, or something is over it that it turns away.
 */
export type DropStatus = 'idle' | 'available' | 'over' | 'refused';

/**
 * What kind of thing is carried. Declared once, beside what it is the kind of:
 *
 * ```ts
 * export const taskType = new DragType<Task>('task');
 * ```
 *
 * It is this very object that a source and a target have in common, and not its
 * name, so two of one name are two kinds.
 */
export class DragType<T> {
	/** For whoever is debugging. */
	readonly name: string;
	declare private readonly carries: (payload: T) => T;

	/**
	 * @param name What to call it, for whoever is debugging.
	 */
	constructor(name: string) {
		this.name = name;
	}
}

/** What a list does besides, for the host. */
export interface DropPlaces {
	/** Only its own things land in it, and they in nothing else. */
	readonly ownOnly: boolean;
	/** How far outside it a thing is pulled before it comes away, in pixels. Until then it slides along it. Nothing where it is loose at once. */
	readonly tearOff: number | undefined;
	readonly vertical: boolean;
	readonly rtl: boolean;
	readonly size: number;
	/** How many places there are to put it. */
	count(session: DragSession): number;
	place(session: DragSession, index: number): void;
	/** Where the things in it begin and end, in the window. */
	run(): readonly [number, number];
	indexOf(payload: unknown): number | undefined;
	/** The last known positions are no longer so. */
	remeasure(): void;
	/** Remembers where everything in it is, as something is about to be lifted out of the page or put back, which closes or opens its place before the page is drawn again. */
	hold(): void;
	/** Puts the focus on something in it. */
	focus(payload: unknown): void;
}

/** Somewhere to put a thing down. */
export abstract class Target {
	readonly type: DragType<never> | undefined;
	readonly #label: () => string;
	element: HTMLElement | undefined;
	layer: () => number = () => 0;
	status = $state<DropStatus>('idle');
	readonly places: DropPlaces | undefined;

	constructor(type: DragType<never> | undefined, label: () => string) {
		this.type = type;
		this.#label = label;
	}

	get label(): string {
		return this.#label();
	}

	box(): Box | undefined {
		return this.element?.isConnected ? this.element.getBoundingClientRect() : undefined;
	}
	abstract accepts(payload: unknown, from?: DropPlaces): boolean;
	abstract drop(session: DragSession): void;
	over(_session: DragSession): void {}
	leave(): void {}
	/** Whether letting go here would change anything. */
	changes(_session: DragSession): boolean {
		return true;
	}
	/** Where what is let go would lie. */
	landing(_session: DragSession): Box | undefined {
		return undefined;
	}
}

/** What can be picked up. */
export interface Spec {
	type: DragType<never>;
	payload: unknown;
	label: string;
	from?: Target;
	index?: number;
}

/** The element it is picked up by. */
export interface Handle {
	readonly element: HTMLElement;
	spec(): Spec;
	/** Lifts it out of the page. */
	lift(grab: Point, size: { width: number; height: number }): Carried;
	/** Puts away what was left behind it. */
	settle(): void;
	/** Where it belongs. */
	home(): Box | undefined;
	/** The focus was in it as it was picked up. */
	hadFocus?: boolean;
	/** Tells a screen reader how its drag goes, where the host isn't to. */
	says?(words: string): void;
}

export type DragPhase = 'carrying' | 'landing' | 'returning' | 'dropped';

/** One thing being carried, from when it is picked up to when it lies still. */
export class DragSession {
	readonly spec: Spec;
	readonly handle: Handle | undefined;
	readonly byKeys: boolean;
	readonly grab: Point;
	readonly size: { width: number; height: number };
	phase = $state<DragPhase>('carrying');
	pointer: Point;
	target = $state.raw<Target>();
	index: number | undefined;
	landingOn: Target | undefined;

	/** The list it is sliding along, and how far across it it is held. */
	riding = $state.raw<Target>();
	line = 0;
	/** The list it has just been pulled away from, which doesn't pull at it until it is clear. */
	leftBehind: Target | undefined;
	nudge: Point = { x: 0, y: 0 };
	/** Where the ends of a list are judged from, for one that is riding along it. */
	scrollProbe: Point | undefined;

	constructor(spec: Spec, handle?: Handle, held?: { grab: Point; size: { width: number; height: number }; pointer: Point; byKeys: boolean }) {
		this.spec = spec;
		this.handle = handle;
		this.byKeys = held?.byKeys ?? true;
		this.grab = held?.grab ?? { x: 0, y: 0 };
		this.size = held?.size ?? { width: 0, height: 0 };
		this.pointer = held?.pointer ?? { x: 0, y: 0 };
	}

	get payload(): unknown {
		return this.spec.payload;
	}
	/** Where it is by the pointer alone. */
	get topLeft(): Point {
		return { x: this.pointer.x - this.grab.x, y: this.pointer.y - this.grab.y };
	}
	get middle(): Point {
		const { x, y } = this.topLeft;
		return { x: x + this.size.width / 2, y: y + this.size.height / 2 };
	}
	/** Where in its own list it is now, which may have changed since it was picked up. */
	get fromIndex(): number | undefined {
		const { from, index, payload } = this.spec;
		return index === undefined ? undefined : (from?.places?.indexOf(payload) ?? index);
	}
}

/** What the host's layer gives it: the theme there. */
export interface HostTheme {
	readonly strings: Strings;
	readonly formats: LocaleFormats;
	readonly motion: ThemeMotion;
	snap(): void;
	landed(): void;
	refused(): void;
	/** It came away from its list, or was taken by one. */
	torn(off: boolean): void;
	ended(): void;
}

/** How far across and along its list a thing is taken by it again, as a share of how far it is pulled to come away. */
const captureShare = 0.75;
/** How long an app has to show what was dropped where it was dropped, before it is taken not to want it. */
const shownWithin = 500;

const boxAt = (at: Point, size: { width: number; height: number }): Box => ({ left: at.x, top: at.y, right: at.x + size.width, bottom: at.y + size.height });

/** Everything there is to drag under one `OverlayHost`, and somewhere to put it. One thing is carried at a time. */
export class DragHost {
	#session = $state.raw<DragSession>();
	targets = $state.raw<readonly Target[]>([]);
	readonly regions = new Set<ScrollRegion>();
	/** What a screen reader is told. */
	said = $state('');
	theme: HostTheme | undefined;
	/** Below this a modal is in the way. */
	readonly #blockedBelow: () => number;
	#begin: ((drags: DragHost) => void) | undefined;

	#carried: Carried | undefined;
	#flying = false;
	#shownBy: ReturnType<typeof setTimeout> | undefined;
	readonly #flight = new SpringValues([0, 0], { threshold: 0.5, onframe: () => this.#flown() });
	readonly #ease = new SpringValues([0, 0], { threshold: 0.5, onframe: () => this.#draw() });
	readonly #lift = new SpringValue(0, { onframe: () => this.#draw() });
	readonly #shrink = new SpringValue(1, { onframe: () => this.#draw() });
	readonly #edges = new EdgeScroll(
		(now, frame) => this.#scrollEdges(now, frame),
		() => this.retarget(),
	);

	constructor({ blockedBelow = () => 0, begin }: { blockedBelow?: () => number; begin?: (drags: DragHost) => void } = {}) {
		this.#blockedBelow = blockedBelow;
		this.#begin = begin;
	}

	get session(): DragSession | undefined {
		return this.#session;
	}

	/** There is something here to drag, so the overlay host has to draw what a drag needs. */
	begin(): void {
		this.#begin?.(this);
		this.#begin = undefined;
	}

	register(target: Target): () => void {
		untrack(() => (this.targets = [...this.targets, target]));
		return () => {
			untrack(() => (this.targets = this.targets.filter((each) => each !== target)));
			target.status = 'idle';
			const { session } = this;
			if (session?.target !== target || session.phase !== 'carrying') return;
			target.leave();
			session.target = undefined;
			session.index = undefined;
		};
	}

	pickUp(handle: Handle, from?: Point): boolean {
		const { theme } = this;
		if (this.#session || !theme) return false;
		const box = handle.element.getBoundingClientRect();
		const size = { width: box.width, height: box.height };
		const grab = from ? { x: from.x - box.left, y: from.y - box.top } : { x: box.width / 2, y: box.height / 2 };
		const session = new DragSession(handle.spec(), handle, { grab, size, pointer: { x: box.left + grab.x, y: box.top + grab.y }, byKeys: !from });
		handle.hadFocus = handle.element.contains(document.activeElement);
		for (const target of this.targets) target.places?.remeasure();
		this.#flying = !from;
		this.#flight.snapTo([box.left, box.top]);
		this.#ease.snapTo([0, 0]);
		this.#lift.snapTo(0);
		this.#shrink.snapTo(1);
		session.spec.from?.places?.hold();
		this.#carried = handle.lift(grab, size);
		this.#session = session;
		this.#listen(true);
		this.#say(session, theme.strings.dragPickedUp(session.spec.label));

		const home = session.spec.from;
		if (session.byKeys) {
			const at = session.fromIndex;
			if (home && at !== undefined) {
				session.target = home;
				home.places?.place(session, at);
				this.#mark(home);
			} else {
				this.#mark(undefined);
			}
		} else {
			for (const region of this.regions) region.reset();
			if (home?.places?.tearOff !== undefined) this.#board(session, home, this.#across(home, session.pointer));
			this.retarget();
		}
		this.#raise(session);
		this.#draw();
		return true;
	}

	/** Takes it to where the pointer is. */
	carry(at: Point): void {
		const session = this.#carrying();
		if (!session || session.byKeys) return;
		const was = this.#drawn(session);
		const rode = session.riding;
		if (!rode) {
			const near = this.#boardable(session, at);
			if (near) {
				this.#board(session, near, near.places!.vertical ? session.grab.x : session.grab.y);
				session.leftBehind = undefined;
				this.theme?.torn(false);
			}
		}
		session.pointer = this.#ride(session, at);
		if (!session.riding) session.nudge = this.#magnet(session, at);
		if (session.riding !== rode) {
			this.#raise(session);
			if (!this.theme?.motion.reduceMotion) {
				const { topLeft, nudge } = session;
				const velocities = this.#ease.velocities;
				this.#ease.snapTo([was.x - topLeft.x - nudge.x, was.y - topLeft.y - nudge.y]);
				void this.#ease.animateTo([0, 0], this.theme!.motion.spring('snappy'), { velocities });
			}
		}
		this.retarget();
		this.#draw();
		if (this.#wantsToScroll()) this.#edges.start();
	}

	/** Works out what it is over, now that it or the page has moved. */
	retarget(): void {
		const session = this.#carrying();
		if (!session || session.byKeys) return;
		const at = session.pointer;
		const [hit] = this.#open(session)
			.map((target) => ({ target, box: target.box(), layer: target.layer() }))
			.filter(({ target, box }) => box && within(box, at) && this.#shows(target, at))
			.sort((a, b) => b.layer - a.layer || areaOf(a.box!) - areaOf(b.box!));
		const [before, wasAt] = [session.target, session.index];
		const target = hit?.target;
		if (target !== before) {
			before?.leave();
			session.target = target;
			session.index = undefined;
		}
		target?.over(session);
		if (target && (target !== before || session.index !== wasAt)) this.#tell(session, target);
		this.#mark(target);
	}

	putDown(): void {
		const session = this.#carrying();
		if (!session) return;
		const { target } = session;
		const { strings } = this.theme!;
		if (target && this.#takes(target, session) && target.changes(session)) {
			session.landingOn = target;
			this.#letGo(session, 'landing');
			return;
		}
		const refused = target !== undefined && !this.#takes(target, session);
		if (refused) {
			this.theme!.refused();
			this.#say(session, strings.dragRefused(target.label));
		} else {
			this.#say(session, strings.dragCancelled(session.spec.label));
		}
		this.#goHome(session);
	}

	cancel(): void {
		const session = this.#carrying();
		if (!session) return;
		this.#say(session, this.theme!.strings.dragCancelled(session.spec.label));
		this.#goHome(session);
	}

	/** What it was picked up by has gone out of the page, and what was carried with it. */
	abandon(handle: Handle): void {
		const session = this.#session;
		if (session?.handle !== handle || session.phase === 'dropped') return;
		if (session.phase === 'carrying') this.#say(session, this.theme!.strings.dragCancelled(session.spec.label));
		this.#finish(session);
	}

	/** A list has been drawn again with something else in it, perhaps because of what was dropped. */
	shown(): void {
		if (this.#session?.phase === 'dropped') this.#finish(this.#session);
	}

	/** Every other place something could go, for a screen reader that has neither a pointer nor the arrows. */
	elsewhere(spec: Spec): Target[] {
		if (spec.from?.places?.ownOnly) return [];
		return this.targets
			.filter((each) => each.type === spec.type && each !== spec.from && !each.places?.ownOnly && each.layer() >= this.#blockedBelow() && each.accepts(spec.payload, spec.from?.places))
			.sort((a, b) => (a.element && b.element && a.element.compareDocumentPosition(b.element) & 2 ? 1 : -1));
	}

	/** Does the whole of a drag at once. */
	dropAt(spec: Spec, target: Target, index?: number): boolean {
		return dropAt(spec, target, index, (label) => (this.said = this.theme?.strings.dragDropped(spec.label, label) ?? ''));
	}

	/** Has what was let go be where it is going at once, for something else to be picked up. Says whether anything can be. */
	hurry(): boolean {
		const session = this.#session;
		if (session?.phase === 'carrying') return false;
		if (session?.phase === 'landing') {
			this.#arrive(session);
			// The app has it, and has only to draw it.
			flushSync();
		}
		if (session) this.#finish(session);
		return true;
	}

	#say(session: DragSession, words: string): void {
		if (session.handle?.says) session.handle.says(words);
		else this.said = words;
	}

	#carrying(): DragSession | undefined {
		return this.#session?.phase === 'carrying' ? this.#session : undefined;
	}

	#takes(target: Target, session: DragSession): boolean {
		return target.accepts(session.payload, session.spec.from?.places);
	}

	/** Every target it could go to that isn't behind a modal. */
	#open(session: DragSession): Target[] {
		const lowest = this.#blockedBelow();
		return this.targets.filter((each) => each.type === session.spec.type && each.layer() >= lowest);
	}

	/** Whether a target can be seen at a point, and hasn't been scrolled out from under it. */
	#shows(target: Target, { x, y }: Point): boolean {
		const { element } = target;
		if (!element) return false;
		return document.elementsFromPoint(x, y).some((each) => element.contains(each));
	}

	#mark(hit: Target | undefined): void {
		const session = this.#session;
		for (const each of this.targets) {
			const takes = session !== undefined && each.type === session.spec.type && this.#takes(each, session);
			each.status = each === hit ? (takes ? 'over' : 'refused') : takes ? 'available' : 'idle';
		}
		if (session && !session.byKeys) document.documentElement.setAttribute('data-k-dragging', hit?.status === 'refused' ? 'refused' : '');
	}

	#tell(session: DragSession, target: Target): void {
		this.theme?.snap();
		this.#say(session, this.#position(session, target));
	}

	#position(session: DragSession, target: Target): string {
		const { places, label } = target;
		if (!places || session.index === undefined || !this.theme) return label;
		const { strings, formats } = this.theme;
		return strings.dragPosition(label, strings.itemOfCount(formats.quantity(session.index + 1), formats.quantity(places.count(session))));
	}

	// Along a list, and off it.

	#across(target: Target, { x, y }: Point): number {
		const box = target.box();
		return !box ? 0 : target.places!.vertical ? x - box.left : y - box.top;
	}

	#board(session: DragSession, target: Target, across: number): void {
		const box = target.box();
		if (!box) return;
		const depth = target.places!.vertical ? box.right - box.left : box.bottom - box.top;
		session.riding = target;
		session.line = Math.max(0, Math.min(across, depth - 1));
	}

	/** Where the pointer is taken to be: on its list's own line, until it has been pulled far enough away. */
	#ride(session: DragSession, at: Point): Point {
		const target = session.riding;
		const box = target?.box();
		const places = target?.places;
		const reach = places?.tearOff;
		if (!target || !box || !places || reach === undefined) return at;
		if (!within({ left: box.left - reach, top: box.top - reach, right: box.right + reach, bottom: box.bottom + reach }, at)) {
			session.riding = undefined;
			session.scrollProbe = undefined;
			session.leftBehind = target;
			session.nudge = { x: 0, y: 0 };
			this.theme?.torn(true);
			return at;
		}
		const [first, last] = places.run();
		const give = Number.isFinite(reach) ? lean(places.vertical ? beyond(at.x, box.left, box.right) : beyond(at.y, box.top, box.bottom)) : 0;
		const along = (value: number, grab: number, size: number) => Math.max(first, Math.min(value - grab, Math.max(first, last - size))) + grab;
		if (places.vertical) {
			const x = box.left + session.line;
			session.scrollProbe = { x, y: Math.max(box.top, Math.min(at.y, box.bottom - 1)) };
			session.nudge = { x: give, y: 0 };
			return { x, y: along(at.y, session.grab.y, session.size.height) };
		}
		const y = box.top + session.line;
		session.scrollProbe = { x: Math.max(box.left, Math.min(at.x, box.right - 1)), y };
		session.nudge = { x: 0, y: give };
		return { x: along(at.x, session.grab.x, session.size.width), y };
	}

	/** The lists a thing can ride along, nearest first. */
	#nearby(session: DragSession, at: Point) {
		return this.#open(session)
			.filter((each) => each.places?.tearOff !== undefined && this.#takes(each, session))
			.flatMap((target) => {
				const box = target.box();
				const places = target.places!;
				if (!box) return [];
				const [x, y] = [Math.abs(beyond(at.x, box.left, box.right)), Math.abs(beyond(at.y, box.top, box.bottom))];
				const depth = places.vertical ? box.right - box.left : box.bottom - box.top;
				return [{ target, places, box, depth, capture: Math.min(depth, places.tearOff! * captureShare), across: places.vertical ? x : y, along: places.vertical ? y : x }];
			})
			.sort((a, b) => Math.max(a.across, a.along) - Math.max(b.across, b.along) || b.target.layer() - a.target.layer());
	}

	#boardable(session: DragSession, at: Point): Target | undefined {
		const [near] = this.#nearby(session, at);
		if (!near) return undefined;
		if (near.across === 0 && near.along === 0) return near.target;
		if (near.across > near.capture || near.along > near.capture) return undefined;
		// Something else is right under it, and that is what is meant.
		const { box } = near;
		const middle = { x: (box.left + box.right) / 2, y: (box.top + box.bottom) / 2 };
		const elsewhere = this.#open(session).some((other) => {
			const own = other.places?.tearOff === undefined ? other.box() : undefined;
			return own && within(own, at) && !within(own, middle);
		});
		return elsewhere ? undefined : near.target;
	}

	/** How far it leans toward a list it is close to. */
	#magnet(session: DragSession, at: Point): Point {
		for (const { target, places, box, depth, capture, across, along } of this.#nearby(session, at)) {
			const close = along <= capture && across <= capture + depth;
			if (target === session.leftBehind) {
				if (close) continue;
				session.leftBehind = undefined;
			}
			if (!close || depth <= 0) break;
			const share = pull(across, capture, depth);
			const line = Math.max(0, Math.min(places.vertical ? session.grab.x : session.grab.y, depth - 1));
			return places.vertical ? { x: (box.left + line - at.x) * share, y: 0 } : { x: 0, y: (box.top + line - at.y) * share };
		}
		return { x: 0, y: 0 };
	}

	// Scrolling.

	/** Those under a point, the innermost first. */
	#regionsAt(at: Point): ScrollRegion[] {
		return [...this.regions]
			.map((region) => ({ region, box: region.box() }))
			.filter(({ box }) => within(box, at))
			.sort((a, b) => areaOf(a.box) - areaOf(b.box))
			.map(({ region }) => region);
	}

	#wantsToScroll(): boolean {
		const session = this.#carrying();
		if (!session || session.byKeys) return false;
		const at = session.scrollProbe ?? session.pointer;
		// Every one of them is asked, because being asked is what arms it.
		return [...this.regions].filter((each) => each.wants(at)).length > 0;
	}

	#scrollEdges(now: number, frame: number): boolean {
		const session = this.#carrying();
		if (!session) return false;
		const at = session.scrollProbe ?? session.pointer;
		return this.#regionsAt(at).some((each) => each.scroll(at, now, frame));
	}

	// Drawing it.

	#drawn(session: DragSession): Point {
		const { topLeft, nudge } = session;
		const [x, y] = this.#ease.values;
		return { x: topLeft.x + nudge.x + x!, y: topLeft.y + nudge.y + y! };
	}

	#draw(): void {
		const session = this.#session;
		if (!session || !this.#carried) return;
		const [x, y] = this.#flight.values;
		const at = this.#flying ? { x: x!, y: y! } : this.#drawn(session);
		this.#carried.draw({ ...at, lift: this.#lift.value, grows: !this.theme?.motion.reduceMotion, shrink: this.#shrink.value });
	}

	#raise(session: DragSession): void {
		void this.#lift.animateTo(session.riding ? 0 : 1, this.theme!.motion.spring('snappy'));
	}

	/** Where it is on its way to, which may itself be moving. */
	#aim(session: DragSession): Box | undefined {
		if (session.phase === 'landing') return session.landingOn?.landing(session);
		if (session.phase === 'returning') return session.handle?.home();
		return undefined;
	}

	#flown(): void {
		const session = this.#session;
		if (session && (session.phase === 'landing' || session.phase === 'returning')) {
			const to = this.#aim(session);
			const [x, y] = this.#flight.targets;
			if (to && Math.hypot(to.left - x!, to.top - y!) > 0.5) this.#send(session, to);
		}
		this.#draw();
	}

	#send(session: DragSession, to: Box): void {
		void this.#flight.animateTo([to.left, to.top], this.theme!.motion.spring('snappy')).then((arrived) => {
			if (arrived && !this.#flight.running && this.#session === session) this.#arrive(session);
		});
	}

	#goHome(session: DragSession): void {
		session.target?.leave();
		session.target = undefined;
		session.index = undefined;
		this.#letGo(session, 'returning');
	}

	#letGo(session: DragSession, phase: 'landing' | 'returning'): void {
		this.#edges.stop();
		const { motion } = this.theme!;
		const at = this.#drawn(session);
		session.phase = phase;
		if (phase === 'returning') this.#mark(undefined);
		document.documentElement.removeAttribute('data-k-dragging');
		// Once the page has been drawn with the gap where it is now.
		void tick().then(() => {
			if (this.#session !== session) return;
			if (!this.#flying) this.#flight.snapTo([at.x, at.y]);
			this.#flying = true;
			const to = this.#aim(session);
			if (motion.reduceMotion) {
				if (to) this.#flight.snapTo([to.left, to.top]);
				this.#lift.snapTo(0);
				this.#arrive(session);
				return;
			}
			void this.#lift.animateTo(0, motion.spring('snappy'));
			if (to) this.#send(session, to);
			else void this.#shrink.animateTo(0.6, motion.tween('fast')).then((whole) => whole && this.#arrive(session));
		});
	}

	#arrive(session: DragSession): void {
		if (this.#session !== session) return;
		const target = session.landingOn;
		if (session.phase !== 'landing' || !target) return this.#finish(session);
		session.phase = 'dropped';
		target.drop(session);
		this.theme!.landed();
		this.#say(session, this.theme!.strings.dragDropped(session.spec.label, target.label));
		// It is the app that moves it, and until it has, it lies where it was put.
		if (!target.places && !session.spec.from) return this.#finish(session);
		this.#shownBy = setTimeout(() => this.#finish(session), shownWithin);
	}

	#finish(session: DragSession): void {
		if (this.#session !== session) return;
		clearTimeout(this.#shownBy);
		this.#edges.stop();
		this.#listen(false);
		for (const each of [this.#flight, this.#ease, this.#lift, this.#shrink]) each.stop();
		session.target?.leave();
		session.landingOn?.leave();
		for (const each of this.targets) each.status = 'idle';
		for (const each of new Set([session.spec.from, session.landingOn])) each?.places?.hold();
		this.#carried?.release();
		this.#carried = undefined;
		session.handle?.settle();
		document.documentElement.removeAttribute('data-k-dragging');
		this.#session = undefined;
		this.theme?.ended();
		const { landingOn, handle, byKeys } = session;
		// It has been drawn anew where it went, and what had the focus in it has gone.
		if (landingOn?.places && (byKeys || handle?.hadFocus)) void tick().then(() => landingOn.places!.focus(session.payload));
	}

	// The keyboard.

	#listen(on: boolean): void {
		const change = on ? 'addEventListener' : 'removeEventListener';
		window[change]('keydown', this.#key as EventListener, { capture: true });
		window[change]('scroll', this.#scrolled, { capture: true });
		window[change]('resize', this.#resized);
	}

	readonly #scrolled = (): void => {
		if (this.#session?.byKeys) this.#follow(this.#session);
		else this.retarget();
	};
	readonly #resized = (): void => {
		for (const target of this.targets) target.places?.remeasure();
		this.#scrolled();
	};

	readonly #key = (event: KeyboardEvent): void => {
		const session = this.#carrying();
		if (!session || event.ctrlKey || event.metaKey || event.isComposing) return;
		const take = () => {
			event.preventDefault();
			event.stopImmediatePropagation();
		};
		if (event.key === 'Escape') {
			take();
			return this.cancel();
		}
		if (!session.byKeys) return;
		if (event.key === 'Enter' || event.key === ' ') {
			take();
			if (event.repeat) return;
			ignoreKeyUp(event);
			return this.putDown();
		}
		const rtl = session.target?.places?.rtl ?? getComputedStyle(session.handle?.element ?? document.documentElement).direction === 'rtl';
		const step = keyStep(event.key, session.target?.places?.vertical ?? true, rtl);
		if (!step) return;
		take();
		this.#step(session, step, rtl);
	};

	#step(session: DragSession, step: KeyStep, rtl: boolean): void {
		const { target } = session;
		if (step === 'previousTarget' || step === 'nextTarget' || !target?.places) {
			return this.#toTarget(session, step === 'back' || step === 'first' || step === 'previousTarget' ? -1 : 1, rtl);
		}
		const last = target.places.count(session) - 1;
		const at = session.index ?? 0;
		const to = Math.max(0, Math.min(last, step === 'back' ? at - 1 : step === 'forward' ? at + 1 : step === 'first' ? 0 : last));
		if (to !== at || session.index === undefined) this.#put(session, target, to);
	}

	#toTarget(session: DragSession, by: 1 | -1, rtl: boolean): void {
		const [own, from] = [session.spec.from, session.spec.from?.places];
		const order = this.#open(session)
			.map((target) => ({ target, box: target.box() }))
			.filter(({ target, box }) => box && (target === own || (!from?.ownOnly && !target.places?.ownOnly)))
			.sort((a, b) => readingOrder(a.box!, b.box!, rtl))
			.map(({ target }) => target);
		if (!order.length) return;
		const here = session.target ? order.indexOf(session.target) : -1;
		const next = order[here < 0 ? (by > 0 ? 0 : order.length - 1) : Math.max(0, Math.min(order.length - 1, here + by))]!;
		if (next === session.target) return;
		const keep = session.index;
		session.target?.leave();
		session.target = next;
		session.index = undefined;
		const last = next.places ? next.places.count(session) - 1 : undefined;
		this.#put(session, next, last === undefined ? undefined : Math.min(keep ?? last, last));
	}

	#put(session: DragSession, target: Target, index: number | undefined): void {
		if (index !== undefined) target.places?.place(session, index);
		this.#mark(target);
		this.#tell(session, target);
		void tick().then(() => {
			if (this.#carrying() !== session) return;
			const { left = 0, top = 0, right = 0, bottom = 0 } = target.landing(session) ?? target.box() ?? {};
			const scroller = target.element;
			if (scroller && target.places) {
				// A list scrolls to show the place, as it would to show what has the focus.
				const box = scroller.getBoundingClientRect();
				const by = (from: number, to: number, low: number, high: number) => (from < low ? from - low : to > high ? Math.min(to - high, from - low) : 0);
				scroller.scrollBy({ left: by(left, right, box.left, box.right), top: by(top, bottom, box.top, box.bottom), behavior: 'instant' });
			}
			this.#follow(session);
		});
	}

	/** Moves what a key has to where it would be put. */
	#follow(session: DragSession): void {
		if (session.phase !== 'carrying') return;
		const { target, size } = session;
		const middle = target?.box();
		const landing = target?.landing(session);
		const to =
			landing ? { x: landing.left, y: landing.top }
			: middle ? { x: (middle.left + middle.right - size.width) / 2, y: (middle.top + middle.bottom - size.height) / 2 }
			: undefined;
		if (!to || !this.theme) return;
		session.pointer = { x: to.x + session.grab.x, y: to.y + session.grab.y };
		const box = boxAt(to, size);
		if (this.theme.motion.reduceMotion) this.#flight.snapTo([box.left, box.top]);
		else void this.#flight.animateTo([box.left, box.top], this.theme.motion.spring('snappy'));
	}
}

/** Does the whole of a drag at once, with or without a host to say so. */
export function dropAt(spec: Spec, target: Target, index: number | undefined, said?: (label: string) => void): boolean {
	const session = new DragSession(spec);
	if (!target.accepts(spec.payload, spec.from?.places)) return false;
	if (target.places) {
		const last = target.places.count(session) - 1;
		target.places.place(session, Math.max(0, Math.min(index ?? last, last)));
	}
	const changes = target.changes(session);
	if (changes) target.drop(session);
	target.leave();
	if (changes) said?.(target.label);
	return changes;
}

/** Firefox presses a button as Space comes up, whatever was made of its going down. */
export function ignoreKeyUp(event: KeyboardEvent): void {
	if (event.key === ' ') window.addEventListener('keyup', (up) => up.key === ' ' && up.preventDefault(), { capture: true, once: true });
}

const hosts = new WeakMap<OverlayHostState, DragHost>();

/**
 * The host for whatever a component drags, and which overlay the component is
 * in, counted from the page at 0. Ask for it while the component is being set up,
 * or in an attachment. Outside an `OverlayHost` there is none, and nothing can be
 * dragged.
 */
export function enclosingDragHost(): { host: DragHost; layer: () => number } | undefined {
	const state = enclosingOverlayHost();
	if (!state) return undefined;
	const shown: (() => Shown | undefined) | undefined = enclosingShown();
	const inner = innerHost(state);
	let host = hosts.get(state);
	if (!host) {
		host = new DragHost({
			blockedBelow: () => inner.rendered.findLastIndex((each) => each.shuts && !each.going) + 1,
			// Not before there is something to drag, because most apps have nothing.
			begin: (drags) => (inner.drags = { layer: DragLayer, drags }),
		});
		hosts.set(state, host);
	}
	return {
		host,
		layer() {
			const own = shown?.();
			return own ? inner.rendered.indexOf(own) + 1 : 0;
		},
	};
}

let warned = false;
export function warnNoHost(): void {
	if (warned) return;
	warned = true;
	console.warn('kui: something that can be dragged has no OverlayHost round it, which looks after what is being carried, so it stays where it is. Put your app inside an <OverlayHost>.');
}
