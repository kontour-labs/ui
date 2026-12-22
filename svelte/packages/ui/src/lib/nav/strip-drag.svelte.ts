import type { Attachment } from 'svelte/attachments';
import { drags, dragSlop } from '../components/selection/drag.ts';
import { clamp } from '../interaction/clamp.ts';
import { DetentTicker } from '../interaction/detents.ts';
import { holds } from '../interaction/pressable.ts';
import { SpringValue } from '../theme/spring-value.ts';
import type { ThemeMotion } from '../theme/theme-motion.ts';
import { CarriedPlace } from './strip-places.ts';

/** What marks a strip's tabs, with which one each is. */
export const stripTab = 'data-k-strip-tab';

/** How far a finger held on a tab goes before it is moving it, and not only holding it still. */
const setsOff = 24;
/** How near a strip's end the pointer has to be to scroll it, and how fast it does at the very end, a second. */
const [scrollEdge, scrollSpeed] = [40, 700];

export interface StripDragOptions {
	/** Whether tabs can be moved at all. */
	moves: () => boolean;
	disabled: () => boolean;
	motion: ThemeMotion;
	/** The element that scrolls, which the tabs are placed in. */
	scroller: () => HTMLElement | undefined;
	/** A pointer has set off with a tab. */
	onPickUp: (key: string) => void;
	/** It was let go somewhere else, `index` along. Answers once the page has been drawn with it there, or not. */
	onDrop: (key: string, index: number) => Promise<void>;
	/** A finger is holding still on a tab, or a key asked for its menu. */
	onMenu: (key: string, at?: { x: number; y: number }) => void;
	/** Whether a hold on a tab opens a menu. */
	hasMenu: () => boolean;
	/** The finger that opened a menu has set off with the tab. */
	onMenuGone: () => void;
	longPressed: () => void;
}

interface Carried {
	key: string;
	place: CarriedPlace;
	/** Where in the list it was. */
	from: number;
	/** Where along the tab it is held, or nothing where a key has it. */
	grab: number | undefined;
	/** Where the pointer is in the window. */
	at: number;
}

/**
 * The tabs of a `DocumentTabs`, picked up and put down somewhere else along
 * their own strip, by a mouse, a held finger or the keyboard.
 *
 * Only as much of a drag as one strip needs. What carries a thing from one list
 * to another is another matter, and this isn't it.
 */
export class StripDrag {
	readonly #options: StripDragOptions;
	readonly #ticker = new DetentTicker({ intent: 'snap' });
	/** How far each tab is drawn from where the page has it, along the strip. */
	readonly #shifts = new WeakMap<HTMLElement, SpringValue>();
	#carried: Carried | undefined;
	#crossings = 0;
	#frame: number | undefined;
	#drawnAt = 0;

	/** Which tab is carried, for the strip to draw it over the others. */
	key = $state.raw<string>();
	/** Whether it is a key that has it, so that the arrows move it and not the focus. */
	byKeyboard = $state(false);

	constructor(options: StripDragOptions) {
		this.#options = options;
	}

	/** Where in the strip the carried tab would be put. */
	get index(): number | undefined {
		return this.#carried?.place.index;
	}

	/** For the element round the tabs. */
	row: Attachment<HTMLElement> = (row) => {
		const tabUnder = (target: EventTarget | null) =>
			target instanceof Element && !target.closest('[data-k-strip-close]') ? (target.closest<HTMLElement>(`[${stripTab}]:not([inert])`) ?? undefined) : undefined;
		const keyOf = (tab: HTMLElement) => tab.getAttribute(stripTab)!;
		/** What the pointer that is down went down on. */
		let pressed: HTMLElement | undefined;
		const down = (event: PointerEvent) => (pressed = tabUnder(event.target));
		row.addEventListener('pointerdown', down, { capture: true });

		const stopMouse = drags(row, {
			accepts: (event) => event.pointerType === 'mouse' && this.#options.moves() && !this.#options.disabled() && tabUnder(event.target) !== undefined,
			claims: (dx, dy) => (Math.hypot(dx, dy) < dragSlop ? undefined : pressed?.isConnected),
			start: (event) => {
				if (!pressed) return;
				this.#pickUp(pressed, event.clientX);
				this.#options.onPickUp(keyOf(pressed));
			},
			move: (_dx, _dy, event) => this.#carry(event.clientX),
			end: (lifted) => (lifted ? this.putDown() : this.cancel()),
		});

		// A finger scrolls the strip, so it has to hold a tab before it can move it.
		let finger: { id: number; x: number; y: number; off: boolean } | undefined;
		let last: Touch | undefined;
		const touched = (event: TouchEvent) => (last = event.changedTouches[0]);
		const touchMoved = (event: TouchEvent) => {
			const touch = [...event.changedTouches].find((each) => each.identifier === finger?.id);
			if (!finger || !touch) return;
			// Or the strip scrolls, and takes the finger away.
			event.preventDefault();
			if (!finger.off) {
				if (Math.hypot(touch.clientX - finger.x, touch.clientY - finger.y) <= (this.#options.hasMenu() ? setsOff : 0)) return;
				finger.off = true;
				this.#options.onMenuGone();
				if (this.key !== undefined) this.#options.onPickUp(this.key);
			}
			this.#carry(touch.clientX);
		};
		const touchEnded = (event: TouchEvent) => {
			if (!finger || ![...event.changedTouches].some((each) => each.identifier === finger?.id)) return;
			finger = undefined;
			if (event.type === 'touchend') this.putDown();
			else this.cancel();
		};
		row.addEventListener('touchstart', touched, { passive: true });
		row.addEventListener('touchmove', touchMoved, { passive: false });
		row.addEventListener('touchend', touchEnded);
		row.addEventListener('touchcancel', touchEnded);

		const stopHolds = holds(
			row,
			(at) => {
				const tab = at ? pressed : tabUnder(document.activeElement);
				if (!tab?.isConnected || this.#options.disabled()) return;
				if (at) {
					const movable = this.#options.moves() && last !== undefined;
					if (!movable && !this.#options.hasMenu()) return;
					this.#options.longPressed();
					if (movable) {
						finger = { id: last!.identifier, x: at.x, y: at.y, off: false };
						this.#pickUp(tab, at.x);
					}
				}
				if (this.#options.hasMenu()) this.#options.onMenu(keyOf(tab), at);
			},
			true,
		);

		return () => {
			row.removeEventListener('pointerdown', down, { capture: true });
			row.removeEventListener('touchstart', touched);
			row.removeEventListener('touchmove', touchMoved);
			row.removeEventListener('touchend', touchEnded);
			row.removeEventListener('touchcancel', touchEnded);
			stopMouse();
			stopHolds();
			this.#forget();
		};
	};

	/** Picks a tab up for the arrow keys to move. */
	pickUpByKey(key: string): boolean {
		const tab = this.#tabs().find((each) => each.getAttribute(stripTab) === key);
		if (!tab || !this.#options.moves() || this.#options.disabled() || this.#carried) return false;
		this.#pickUp(tab, undefined);
		return true;
	}

	/** Moves what a key has picked up to a place along the strip. Says whether it went. */
	moveTo(index: number): boolean {
		const carried = this.#carried;
		const to = clamp(index, 0, this.#tabs().length - 1);
		if (!carried || to === carried.place.index) return false;
		carried.place = new CarriedPlace(to);
		this.#ticker.at(++this.#crossings);
		this.#slide();
		this.#bringIntoView(carried);
		return true;
	}

	putDown(): void {
		const carried = this.#carried;
		if (!carried) return;
		this.#forget();
		if (carried.place.index === carried.from) this.#settle();
		else void this.travel(() => this.#options.onDrop(carried.key, carried.place.index));
	}

	cancel(): void {
		if (!this.#carried) return;
		this.#forget();
		this.#settle();
	}

	/** Runs something that moves tabs about in the page, and has each spring from where it was drawn to where it is now. */
	async travel(change: () => Promise<void>): Promise<void> {
		const before = new Map(this.#tabs().map((tab) => [tab, this.#start(tab) + this.#shift(tab).value]));
		await change();
		for (const tab of this.#tabs()) {
			const was = before.get(tab);
			if (was !== undefined) this.#shift(tab).snapTo(was - this.#start(tab));
		}
		this.#settle();
	}

	#pickUp(tab: HTMLElement, x: number | undefined): void {
		const from = this.#tabs().indexOf(tab);
		if (from < 0) return;
		const key = tab.getAttribute(stripTab)!;
		this.#shift(tab).stop();
		this.#carried = {
			key,
			place: new CarriedPlace(from),
			from,
			grab: x === undefined ? undefined : this.#along(x) - this.#start(tab) - this.#shift(tab).value,
			at: x ?? 0,
		};
		this.key = key;
		this.byKeyboard = x === undefined;
		this.#ticker.reset();
		this.#ticker.at(this.#crossings);
	}

	#carry(x: number): void {
		if (!this.#carried) return;
		this.#carried.at = x;
		this.#follow();
		if (this.#frame === undefined && this.#pace() !== 0) {
			this.#drawnAt = performance.now();
			this.#frame = requestAnimationFrame(this.#scroll);
		}
	}

	/** Puts the carried tab under the pointer, and the others out of its way. */
	#follow(): void {
		const carried = this.#carried;
		const tabs = this.#tabs();
		const tab = tabs.find((each) => each.getAttribute(stripTab) === carried?.key);
		if (!carried || carried.grab === undefined) return;
		// Closed while it was held.
		if (!tab) return this.#forget();
		const others = tabs.filter((each) => each !== tab);
		const [first, last] = [tabs[0]!, tabs.at(-1)!];
		const start = clamp(this.#along(carried.at) - carried.grab, this.#start(first), Math.max(this.#start(first), this.#start(last) + last.offsetWidth - tab.offsetWidth));
		this.#shift(tab).snapTo(start - this.#start(tab));
		const moved = carried.place.move(
			start,
			tab.offsetWidth,
			others.map((other, place) => ({ start: this.#start(other) + this.#aside(carried, tab, place), size: other.offsetWidth })),
		);
		if (!moved) return;
		this.#ticker.at(++this.#crossings);
		this.#slide();
	}

	/** How far a tab makes way for the carried one, which is in the page where it always was. */
	#aside(carried: Carried, tab: HTMLElement, place: number): number {
		return (place >= carried.place.index ? tab.offsetWidth : 0) - (place >= carried.from ? tab.offsetWidth : 0);
	}

	#slide(): void {
		const carried = this.#carried!;
		const tabs = this.#tabs();
		const tab = tabs[carried.from];
		if (!tab) return;
		const others = tabs.filter((each) => each !== tab);
		others.forEach((other, place) => this.#send(other, this.#aside(carried, tab, place)));
		if (carried.grab === undefined) {
			const passed = others.slice(Math.min(carried.from, carried.place.index), Math.max(carried.from, carried.place.index));
			const by = passed.reduce((total, other) => total + other.offsetWidth, 0);
			this.#send(tab, carried.place.index < carried.from ? -by : by);
		}
	}

	#settle(): void {
		for (const tab of this.#tabs()) this.#send(tab, 0);
	}

	#send(tab: HTMLElement, to: number): void {
		const shift = this.#shift(tab);
		if (shift.target === to && (shift.running || shift.value === to)) return;
		if (this.#options.motion.reduceMotion) shift.snapTo(to);
		else void shift.animateTo(to, this.#options.motion.spring('default'));
	}

	#shift(tab: HTMLElement): SpringValue {
		let shift = this.#shifts.get(tab);
		if (!shift) {
			const made = new SpringValue(0, {
				threshold: 0.1,
				onframe: () => (tab.style.translate = made.value === 0 ? '' : `${made.value * this.#direction()}px`),
			});
			this.#shifts.set(tab, (shift = made));
		}
		return shift;
	}

	#forget(): void {
		if (this.#frame !== undefined) cancelAnimationFrame(this.#frame);
		this.#frame = undefined;
		this.#carried = undefined;
		this.key = undefined;
		this.byKeyboard = false;
		this.#ticker.reset();
	}

	/** How fast the strip should be scrolling, for how near one of its ends the pointer is. */
	#pace(): number {
		const box = this.#options.scroller()?.getBoundingClientRect();
		const at = this.#carried?.at;
		if (!box || at === undefined || this.#carried?.grab === undefined) return 0;
		const [left, right] = [clamp((box.left + scrollEdge - at) / scrollEdge), clamp((at - box.right + scrollEdge) / scrollEdge)];
		return (right - left) * scrollSpeed;
	}
	readonly #scroll = (now: number): void => {
		const [scroller, pace] = [this.#options.scroller(), this.#pace()];
		if (!scroller || pace === 0) {
			this.#frame = undefined;
			return;
		}
		scroller.scrollLeft += (pace * Math.min(50, Math.max(0, now - this.#drawnAt))) / 1000;
		this.#drawnAt = now;
		this.#frame = requestAnimationFrame(this.#scroll);
		this.#follow();
	};

	#bringIntoView(carried: Carried): void {
		const scroller = this.#options.scroller();
		const tab = this.#tabs()[carried.from];
		if (!scroller || !tab) return;
		const start = this.#start(tab) + this.#shift(tab).target;
		const seen = this.#along(this.#direction() > 0 ? scroller.getBoundingClientRect().left : scroller.getBoundingClientRect().right);
		const over = start < seen ? start - seen : Math.max(0, start + tab.offsetWidth - seen - scroller.clientWidth);
		scroller.scrollLeft += over * this.#direction();
	}

	#tabs(): HTMLElement[] {
		return [...(this.#options.scroller()?.querySelectorAll<HTMLElement>(`[${stripTab}]:not([inert])`) ?? [])];
	}
	#direction(): 1 | -1 {
		const scroller = this.#options.scroller();
		return scroller && getComputedStyle(scroller).direction === 'rtl' ? -1 : 1;
	}
	/** Where a tab starts in what the strip scrolls, in the reading direction, wherever it is drawn. */
	#start(tab: HTMLElement): number {
		return this.#direction() > 0 ? tab.offsetLeft : -(tab.offsetLeft + tab.offsetWidth);
	}
	/** The same, for a place in the window. */
	#along(x: number): number {
		const scroller = this.#options.scroller()!;
		return (x - scroller.getBoundingClientRect().left + scroller.scrollLeft) * this.#direction();
	}
}
