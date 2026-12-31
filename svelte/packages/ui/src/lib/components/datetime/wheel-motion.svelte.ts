import type { Attachment } from 'svelte/attachments';
import { clamp } from '../../interaction/clamp.ts';
import type { DetentTicker } from '../../interaction/detents.ts';
import { focusFromPress } from '../../interaction/press-focus.ts';
import { carryBandOn, RubberBand } from '../../interaction/rubber-band.svelte.ts';
import type { Spring } from '../../theme/generated/tokens.ts';
import { SpringValue } from '../../theme/spring-value.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { throwFriction, throwIt, throwLength } from '../selection/velocity.ts';
import { homeRow, roundsFor, shortestTurn, wrapped } from './wheel.ts';

/** What a wheel asks of whoever draws it, each time, because any of it can change. */
export interface WheelOwner {
	readonly size: number;
	readonly wraps: boolean;
	/** The row the caller has chosen. */
	readonly selected: number;
	readonly disabled: boolean;
	/** Whether a press on it gives it the focus. */
	readonly takesFocus: boolean;
	/** Whether it may come to rest on a row. */
	allows(index: number): boolean;
	/** A row came into the band. */
	passed(index: number): void;
	/** It came to rest after the reader turned it. */
	settled(): void;
	/** A press on the row already in the band. */
	pressedChosen?(): void;
}

/** Who is turning it: only the reader's turns are said to be finished, and the caller's own aren't reported to them. */
type Turner = 'reader' | 'caller' | 'asked';

/** How far past an end a drag may take it, in rows. */
const give = 1.5;
/** How long a bounce off an end takes to come home. */
const bounceHome = 220;
/** How far a mouse goes before it is dragging. */
const slop = 3;
/** How long after the last of its scrolling it has stopped, in a browser that doesn't say. */
const quiet = 150;

const tellsTheEnd = () => 'onscrollend' in window;
/** Whether CSS fades the rows by where they are. Where it can't, script does. */
let follows: boolean | undefined;
const followsScroll = () => (follows ??= CSS.supports('animation-timeline: view()'));

/**
 * Turns a wheel. The wheel is a scroller and the browser's own: a finger, a
 * trackpad and a mouse's wheel all scroll it, with their own momentum, and it
 * snaps to a row by itself. What is here is what the browser has no word for: a
 * mouse that takes hold of it, a turn to a row that was asked for, going round
 * without end, and telling who turned it and when it has stopped.
 *
 * One that goes round is a long run of the same rows over and over. Whenever it
 * comes to rest it is put back in the middle of the run, which looks the same.
 * It is never moved while a flick is carrying it, because that ends the flick in
 * Safari.
 */
export class WheelMotion {
	/** The row in the band, counted from the top of the run. */
	row = $state(0);
	/** The same between rows, for a browser that can't fade them by itself. */
	at = $state(0);
	moving = $state(false);
	/** Whether it is laid out and can be scrolled. Until then its rows are drawn where they would be. */
	ready = $state(false);
	/** How far it is pulled past an end, in pixels. */
	readonly band = new RubberBand();

	readonly #owner: WheelOwner;
	readonly #motion: ThemeMotion;
	readonly #ticker: DetentTicker;
	#element: HTMLElement | undefined;
	#height = 0;
	/** Where it was last put, or heard to be. */
	#seen = 0;
	#mover: 'browser' | 'drag' | 'turn' | undefined;
	#turner: Turner | undefined;
	#touching = false;
	/** Whether a hand is turning it, or what it threw: the only thing that is felt. */
	#felt = false;
	#spring: SpringValue | undefined;
	#aim = 0;
	#stopThrow: (() => void) | undefined;
	#arrived: ((arrived: boolean) => void) | undefined;
	#dragTop = 0;
	#timer: ReturnType<typeof setTimeout> | undefined;
	/** A turn of a mouse's wheel: the row it found, and how far it has turned, down being more than none. */
	#notch: { from: number; by: number; timer?: ReturnType<typeof setTimeout> } | undefined;

	constructor(owner: WheelOwner, motion: ThemeMotion, ticker: DetentTicker) {
		this.#owner = owner;
		this.#motion = motion;
		this.#ticker = ticker;
		this.at = this.row = homeRow(this.#chosen, Math.max(1, owner.size), owner.wraps);
	}

	/** Where in the list the row in the band is. */
	get index(): number {
		return this.indexOf(this.row);
	}
	indexOf(row: number): number {
		return this.#owner.wraps ? wrapped(row, this.#owner.size) : row;
	}
	/** How many rows the run has. */
	get length(): number {
		const { size, wraps } = this.#owner;
		return wraps ? size * roundsFor(size) : size;
	}
	/** Where in the list it is going, or is. */
	get heading(): number {
		return this.indexOf(this.#spring ? this.#aim : this.row);
	}

	get #chosen(): number {
		return clamp(this.#owner.selected, 0, Math.max(0, this.#owner.size - 1));
	}
	get #end(): number {
		return (this.length - 1) * this.#height;
	}

	/** Turns it to a place in the list, seen. Answers whether it got there before anything else took it. */
	turnTo(index: number, turner: Turner = 'reader'): Promise<boolean> {
		this.#forget();
		if (!this.#height) {
			this.at = this.row = homeRow(index, this.#owner.size, this.#owner.wraps);
			this.#owner.passed(index);
			return Promise.resolve(true);
		}
		const from = this.#spring ? this.#aim : this.row;
		const to = this.#owner.wraps ? from + shortestTurn(this.indexOf(from), index, this.#owner.size) : index;
		return this.#turn(to, turner);
	}

	/** Goes to what the caller has chosen, if it is still and somewhere else. */
	follow(): void {
		if (this.#mover || this.#owner.size === 0) return;
		const chosen = this.#chosen;
		if (chosen === this.index) return;
		if (!this.#height) {
			this.at = this.row = homeRow(chosen, this.#owner.size, this.#owner.wraps);
		} else if (this.#owner.wraps || !this.#owner.allows(this.index)) {
			void this.turnTo(chosen, 'caller');
		} else {
			this.#put(chosen * this.#height);
			this.at = this.row = chosen;
		}
	}

	/** The list has changed under it, and what was in the band is somewhere else in it. */
	relist(index: number): void {
		this.#forget();
		const row = homeRow(clamp(index, 0, Math.max(0, this.#owner.size - 1)), Math.max(1, this.#owner.size), this.#owner.wraps);
		const by = row - this.row;
		if (this.#height) {
			if (this.#mover) {
				this.#halt();
				this.#mover = 'browser';
				this.#rest(quiet);
			}
			this.#put((this.#element?.scrollTop ?? 0) + by * this.#height);
		}
		this.at = this.row = row;
	}

	// A drag that began somewhere else, or a mouse's.

	grab(): void {
		this.#forget();
		// It may have been drawn for this very drag, and not yet have been measured.
		if (!this.#height) this.#place();
		if (!this.#height) return;
		this.#halt();
		clearTimeout(this.#timer);
		this.#begin('drag', 'reader', true);
		this.#dragTop = this.#element?.scrollTop ?? 0;
	}
	/** The finger has moved, down being more than none. */
	pull(by: number): void {
		if (this.#mover !== 'drag') return;
		const offered = by - this.band.payBack(by);
		const asked = this.#dragTop - offered;
		const top = this.#owner.wraps ? asked : clamp(asked, 0, this.#end);
		if (top !== asked) this.band.pull(top - asked, give * this.#height);
		this.#dragTop = top;
		this.#put(top);
		this.#passed(top);
	}
	/** Let go of at a speed down, in pixels a second. Without one it turns to the nearest row. */
	letGo(velocity = 0): void {
		if (this.#mover !== 'drag') return;
		const snappy = this.#motion.spring('snappy');
		// Critically damped, or the last few pixels of the way home creep.
		void this.band.release('stiffness' in snappy ? { ...snappy, dampingRatio: 1 } : snappy);
		const top = this.#dragTop;
		const natural = throwLength(-velocity, throwFriction);
		const landing = Math.round((top + natural) / this.#height);
		const to = this.#owner.wraps ? landing : clamp(landing, 0, this.length - 1);
		const gap = to * this.#height - top;
		if (Math.abs(velocity) < 50 || Math.sign(gap) !== Math.sign(natural)) {
			void this.#turn(to, 'reader');
			return;
		}
		this.#mover = 'turn';
		// A hair faster or slower than it was thrown, to land on a row. One going past the end runs into it as fast as it is going.
		const over = to !== landing;
		this.#stopThrow = throwIt({
			velocity: over ? -velocity : gap * throwFriction,
			friction: throwFriction,
			threshold: 0.5,
			onframe: (gone, speed) => {
				const past = Math.abs(gone) - Math.abs(gap);
				this.#put(top + (past > 0 ? gap : gone));
				this.#passed(this.#seen);
				if (past < 0 || !over) return;
				if (!this.#motion.reduceMotion) this.#bounce(-speed, past);
				return false;
			},
			onend: () => {
				this.#stopThrow = undefined;
				this.#still();
			},
		});
	}

	#bounce(velocity: number, past: number) {
		void carryBandOn(this.band, {
			past,
			velocity,
			limit: give * this.#height,
			spec: { ...(this.#motion.spring('default') as Spring), dampingRatio: 1 },
			back: { duration: bounceHome, easing: this.#motion.tween('default').easing },
		});
	}

	#begin(mover: 'browser' | 'drag' | 'turn', turner: Turner, felt = false) {
		if (mover !== 'browser') this.#free(true);
		if (felt && !this.#felt) {
			this.#ticker.reset();
			this.#ticker.at(this.row);
		}
		this.#mover = mover;
		this.#turner = turner;
		this.#felt = felt;
		this.moving = true;
	}

	async #turn(to: number, turner: Turner): Promise<boolean> {
		const running = this.#spring;
		const pace = running?.running ? { velocity: running.velocity, since: running.drawnAt } : { velocity: 0 };
		this.#halt();
		clearTimeout(this.#timer);
		this.#begin('turn', turner);
		// Keys held down never let it rest, so it is put back in the middle on the way.
		if (this.#owner.wraps && Math.abs(to - this.length / 2) > this.length / 4) to += this.#recentre();
		const top = to * this.#height;
		if (this.#motion.reduceMotion && !this.#owner.wraps) {
			this.#put(top);
			this.#passed(top);
			this.#still();
			return true;
		}
		const spring: SpringValue = new SpringValue(this.#element!.scrollTop, {
			threshold: 0.5,
			onframe: () => {
				this.#put(spring.value);
				this.#passed(spring.value);
			},
		});
		[this.#spring, this.#aim] = [spring, to];
		const arrived = await new Promise<boolean>((resolve) => {
			this.#arrived = resolve;
			void spring.animateTo(top, this.#motion.spring('snappy'), pace).then((there) => {
				if (!there || this.#spring !== spring) return;
				this.#spring = undefined;
				this.#arrived = undefined;
				this.#still();
				resolve(true);
			});
		});
		return arrived;
	}

	/** Stops what script is doing to it, where it is. */
	#halt() {
		const [spring, arrived] = [this.#spring, this.#arrived];
		this.#spring = this.#arrived = undefined;
		spring?.stop();
		this.#stopThrow?.();
		this.#stopThrow = undefined;
		arrived?.(false);
	}

	/** Without snapping, which would put it on a row after everything script does. */
	#free(free: boolean) {
		this.#element?.toggleAttribute('data-free', free);
	}
	#put(top: number) {
		if (!this.#element) return;
		this.#element.scrollTop = top;
		// As the browser has it, which is to the nearest of the screen's own pixels.
		this.#seen = this.#element.scrollTop;
	}
	#recentre(): number {
		const by = homeRow(this.index, this.#owner.size, true) - this.row;
		if (by !== 0 && this.#element) {
			this.#put(this.#element.scrollTop + by * this.#height);
			this.row += by;
			this.at += by;
		}
		return by;
	}

	/** It has turned to here. */
	#passed(top: number) {
		const at = clamp(top / this.#height, 0, this.length - 1);
		if (!followsScroll()) this.at = at;
		const row = Math.round(at);
		if (row === this.row) return;
		this.row = row;
		if (this.#felt) this.#ticker.at(row);
		if (this.#turner !== 'caller') this.#owner.passed(this.index);
	}

	/** Nothing is moving it any more. */
	#still() {
		const element = this.#element;
		if (!element || !this.#height) return;
		clearTimeout(this.#timer);
		const onward = this.#onward();
		if (onward !== this.row) {
			void this.#turn(onward, 'reader');
			return;
		}
		const home = this.row * this.#height;
		if (Math.abs(element.scrollTop - home) > 1) {
			void this.#turn(this.row, this.#turner ?? 'reader');
			return;
		}
		const turner = this.#turner;
		this.#mover = this.#turner = undefined;
		this.#felt = false;
		this.#ticker.reset();
		this.#put(home);
		if (this.#owner.wraps) this.#recentre();
		this.at = this.row;
		this.moving = false;
		this.#free(false);
		if (turner === 'reader' && this.#owner.allows(this.index)) this.#owner.settled();
		// Chosen by the caller on the way, or not what they would have.
		this.follow();
	}

	/**
	 * A wheel can't be let go of on a row, as a finger can: it turns by notches, and one may
	 * be 4 pixels on a Mac. Chrome goes back to the nearest row after each, so a drum turned
	 * slowly never got anywhere. One that stops short goes on to the next row, the way it was turned.
	 */
	#onward(): number {
		const notch = this.#notch;
		this.#forget();
		if (!notch?.by) return this.row;
		const to = notch.by > 0 ? Math.max(this.row, notch.from + 1) : Math.min(this.row, notch.from - 1);
		return clamp(to, 0, this.length - 1);
	}
	#forget() {
		clearTimeout(this.#notch?.timer);
		this.#notch = undefined;
	}
	#wheeled(by: number) {
		const notch = (this.#notch ??= { from: this.#spring ? this.#aim : this.row, by: 0 });
		notch.by += by;
		clearTimeout(notch.timer);
		// So small a turn that the browser has already put it back, and said nothing.
		notch.timer = setTimeout(() => {
			if (this.#mover || this.#notch !== notch) return;
			this.#begin('browser', 'reader');
			this.#still();
		}, quiet);
	}

	#rest(after: number) {
		clearTimeout(this.#timer);
		this.#timer = setTimeout(() => {
			if (!this.#touching && this.#mover === 'browser') this.#still();
		}, after);
	}

	/** Puts it on its row once there is somewhere to put it: it may be in a panel that isn't showing. */
	#place = () => {
		const element = this.#element;
		const stop = element?.querySelector<HTMLElement>('[data-stop]');
		// Its own size, whatever a panel on its way in is scaled by.
		const height = stop ? parseFloat(getComputedStyle(stop).height) : 0;
		if (!element || !height) {
			this.#height = 0;
			return;
		}
		if (height === this.#height && this.#mover) {
			// A panel that is moved to where it is drawn loses its place on the way.
			if (this.#mover !== 'browser') this.#put(this.#seen);
			return;
		}
		const index = this.index;
		this.#halt();
		this.#mover = this.#turner = undefined;
		this.moving = false;
		this.#height = height;
		this.at = this.row = homeRow(clamp(index, 0, this.#owner.size - 1), this.#owner.size, this.#owner.wraps);
		this.#put(this.row * height);
		this.#free(false);
	};

	/** On the element that scrolls. */
	readonly attach: Attachment<HTMLElement> = (element) => {
		this.#element = element;
		const sizes = new ResizeObserver(this.#place);
		sizes.observe(element);
		if (element.firstElementChild) sizes.observe(element.firstElementChild);

		const scrolled = () => {
			if (!this.#height || Math.abs(element.scrollTop - this.#seen) < 1) return;
			// Anything else moving it has been taken over.
			if (this.#mover !== 'browser') {
				if (this.#mover === 'drag') return;
				this.#halt();
				this.#begin('browser', 'reader', this.#touching);
			}
			this.#seen = element.scrollTop;
			this.#passed(this.#seen);
			const edge = 2 * Math.ceil(element.clientHeight / this.#height);
			if (this.#owner.wraps && (this.row < edge || this.row > this.length - edge)) this.#recentre();
			// Even where it says when it ends, in case it doesn't.
			this.#rest(tellsTheEnd() ? 1000 : quiet);
		};
		const ended = () => {
			if (this.#mover === 'browser' && !this.#touching) this.#still();
		};

		// Whether it was turning when it was pressed: that catches it, and chooses nothing.
		let caught = false;
		const touched = () => {
			this.#touching = true;
			if (this.#mover !== 'turn') return;
			caught = true;
			this.#halt();
			this.#begin('browser', 'reader', true);
		};
		const lifted = (event: TouchEvent) => {
			if (event.touches.length) return;
			this.#touching = false;
			if (this.#mover === 'browser') this.#rest(tellsTheEnd() && !element.hasAttribute('data-free') ? 1000 : quiet);
		};

		let mouse: { id: number; y: number; dragging: boolean } | undefined;
		const down = (event: PointerEvent) => {
			caught = this.#mover !== undefined;
			this.#forget();
			if (event.pointerType !== 'mouse' || event.button !== 0 || this.#owner.disabled) return;
			mouse = { id: event.pointerId, y: event.clientY, dragging: false };
		};
		const moved = (event: PointerEvent) => {
			if (event.pointerId !== mouse?.id) return;
			const by = event.clientY - mouse.y;
			if (!mouse.dragging) {
				if (Math.abs(by) < slop) return;
				mouse.dragging = true;
				element.setPointerCapture(event.pointerId);
				this.grab();
			}
			mouse.y = event.clientY;
			this.pull(by);
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== mouse?.id) return;
			const { dragging } = mouse;
			mouse = undefined;
			if (!dragging) return;
			this.letGo();
			// The click that a drag ends in.
			swallow = event.type === 'pointerup';
			setTimeout(() => (swallow = false));
		};
		let swallow = false;
		const clicked = (event: MouseEvent) => {
			if (this.#owner.disabled || !this.#height) return;
			if (swallow) return;
			if (this.#owner.takesFocus) focusFromPress(element);
			const box = element.getBoundingClientRect();
			// By its own rows, whatever size it is drawn at.
			const rows = Math.round(((event.clientY - box.top) / box.height - 0.5) * (element.clientHeight / this.#height));
			if (caught) void this.#turn(this.row, 'reader');
			else if (rows === 0) this.#owner.pressedChosen?.();
			else {
				const to = this.#owner.wraps ? this.row + rows : clamp(this.row + rows, 0, this.length - 1);
				if (to !== this.row) void this.#turn(to, 'reader');
			}
		};
		// Or a drag would select the rows' words, and take the focus from a field this belongs to.
		const refuse = (event: MouseEvent) => event.preventDefault();

		const wheeled = (event: WheelEvent) => {
			if (this.#owner.disabled || event.ctrlKey || Math.abs(event.deltaY) < Math.abs(event.deltaX)) return;
			// One at its end has had enough of it, and so has the page: it isn't what is being turned.
			event.stopPropagation();
			const room = event.deltaY > 0 ? this.#end - element.scrollTop : element.scrollTop;
			if (room < 1) event.preventDefault();
			else if (event.deltaY) this.#wheeled(event.deltaY);
		};

		element.addEventListener('scroll', scrolled, { passive: true });
		element.addEventListener('scrollend', ended);
		element.addEventListener('touchstart', touched, { passive: true });
		element.addEventListener('touchend', lifted);
		element.addEventListener('touchcancel', lifted);
		element.addEventListener('pointerdown', down);
		element.addEventListener('pointermove', moved);
		element.addEventListener('pointerup', up);
		element.addEventListener('pointercancel', up);
		element.addEventListener('mousedown', refuse);
		element.addEventListener('click', clicked);
		element.addEventListener('wheel', wheeled, { passive: false });
		return () => {
			sizes.disconnect();
			this.#halt();
			this.#forget();
			clearTimeout(this.#timer);
			this.#element = undefined;
			this.#height = 0;
			element.removeEventListener('scroll', scrolled);
			element.removeEventListener('scrollend', ended);
			element.removeEventListener('touchstart', touched);
			element.removeEventListener('touchend', lifted);
			element.removeEventListener('touchcancel', lifted);
			element.removeEventListener('pointerdown', down);
			element.removeEventListener('pointermove', moved);
			element.removeEventListener('pointerup', up);
			element.removeEventListener('pointercancel', up);
			element.removeEventListener('mousedown', refuse);
			element.removeEventListener('click', clicked);
			element.removeEventListener('wheel', wheeled);
		};
	};
}
