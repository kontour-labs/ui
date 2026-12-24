import { untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { clamp } from '../../interaction/clamp.ts';
import type { DetentTicker } from '../../interaction/detents.ts';
import { takesDrags } from '../../nav/tab-swipe.ts';
import { SpringValue } from '../../theme/spring-value.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { drags, dragSlop } from '../selection/drag.ts';
import { Velocity } from '../selection/velocity.ts';
import type { CarouselMover, InnerCarousel } from './carousel-state.svelte.ts';
import { flickSpeed, pageWithin, settledPage } from './carousel.ts';

/** What a carousel is asked each time, because any of it can change. */
export interface CarouselOwner {
	readonly state: InnerCarousel;
	readonly count: number;
	readonly disabled: boolean;
}

/** How long after the last of its scrolling it has stopped, in a browser that doesn't say. */
const quiet = 150;
/** How long a browser may go on taking back a page that script has taken from it. */
const snapsBack = 500;
/** How long after a finger is lifted a browser may begin to coast. */
const coasts = 100;
/** How long after a wheel has turned a scroll the same way is still that wheel's. */
const wheelLasts = 100;
/** And the first of them, which a busy page hears of late. */
const wheelBegins = 1000;

/**
 * Turns the pages. They are in a scroller and the browser's own: a finger, a
 * trackpad and a wheel scroll it with their own momentum, and it snaps to a page
 * by itself. What is here is what the browser has no word for: a mouse that takes
 * hold of a page, a page that was asked for, and a page that turns once a quarter
 * of it has been dragged in, where a browser waits for half.
 *
 * For the last it lets the browser do as it likes until it is seen to be going
 * back over a page that was turned, and takes the scroller from it there.
 */
export class CarouselMotion implements CarouselMover {
	/** The page it is on its way to by itself. */
	aim: number | undefined;

	readonly #owner: CarouselOwner;
	readonly #motion: ThemeMotion;
	readonly #ticker: DetentTicker;
	#element: HTMLElement | undefined;
	/** From one page to the next, in pixels. */
	#pitch = 0;
	/** How wide it was when that was measured. */
	#width = 0;
	/** How far along it was last put, or heard to be. */
	#seen = 0;
	#mover: 'browser' | 'hold' | 'turn' | undefined;
	/** Whether what it is doing has to be seen through, whatever a trackpad's momentum goes on saying. */
	#taken = false;
	#touching = false;
	/** Whether a hand is on it, or has just let go: the only thing that is felt. */
	#felt = false;
	#forward = true;
	/** Whether a hand has moved it since it last came to rest, so that the browser going back is worth a look. */
	#handled = false;
	#wheel = { way: 0, at: -Infinity, lasts: wheelLasts };
	#velocity = new Velocity();
	#spring: SpringValue | undefined;
	#arrived: (() => void) | undefined;
	#timer: ReturnType<typeof setTimeout> | undefined;
	/** Whether script has it from a finger that was lifted, and when it may snap again after that. */
	#lifted = false;
	#snaps: ReturnType<typeof setTimeout> | undefined;
	#stopped: ReturnType<typeof setTimeout> | undefined;

	constructor(owner: CarouselOwner, motion: ThemeMotion, ticker: DetentTicker) {
		this.#owner = owner;
		this.#motion = motion;
		this.#ticker = ticker;
	}

	hold(position: number): void {
		if (!this.#pitch) {
			this.#owner.state.position = position;
			return;
		}
		this.#halt();
		this.#mover = 'hold';
		this.#free(true);
		this.#put(position * this.#pitch);
	}

	turnTo(page: number, seen: boolean): Promise<void> {
		if (!this.#pitch) {
			this.#owner.state.position = page;
			return Promise.resolve();
		}
		if (seen && !this.#motion.reduceMotion) return this.#turn(page);
		this.#halt();
		this.#free(true);
		this.#put(page * this.#pitch);
		this.#still();
		return Promise.resolve();
	}

	/** Right to left, a scroller counts down from 0. */
	get #way(): number {
		return this.#element && getComputedStyle(this.#element).direction === 'rtl' ? -1 : 1;
	}
	get #along(): number {
		return this.#element ? this.#way * this.#element.scrollLeft : 0;
	}
	get #end(): number {
		return Math.max(0, this.#owner.count - 1) * this.#pitch;
	}

	/** Without snapping, which would put it on a page after everything script does. */
	#free(free: boolean) {
		clearTimeout(this.#snaps);
		this.#element?.toggleAttribute('data-free', free);
	}
	/**
	 * Leaves it nowhere to stop but the page a finger has and those beside it, or anywhere
	 * again. Chromium sends a quick flick two pages on, whatever `scroll-snap-stop` says,
	 * and goes on with that over anything script does once it has begun.
	 */
	#within(page?: number) {
		this.#element?.querySelectorAll(':scope > * > [data-stop]').forEach((stop, at) => stop.toggleAttribute('data-far', page !== undefined && Math.abs(at - page) > 1));
	}
	#put(along: number) {
		if (!this.#element) return;
		const to = clamp(along, 0, this.#end);
		this.#element.scrollLeft = this.#way * to;
		// As the browser has it, which is to the nearest of the screen's own pixels.
		this.#seen = this.#along;
		this.#at(to);
	}
	#at(along: number) {
		const { state } = this.#owner;
		const at = along / this.#pitch;
		// Within a pixel of a page it is on it, or what is drawn by where it is never quite comes to rest.
		state.position = Math.abs(at - Math.round(at)) * this.#pitch < 0.75 ? Math.round(at) : at;
		if (this.#felt) this.#ticker.at(Math.round(state.position));
	}
	#feel() {
		if (this.#felt) return;
		this.#felt = true;
		this.#ticker.reset();
		this.#ticker.at(Math.round(this.#owner.state.position));
	}

	/** Stops what script is doing to it, where it is. */
	#halt() {
		const [spring, arrived] = [this.#spring, this.#arrived];
		this.#spring = this.#arrived = this.aim = undefined;
		this.#taken = false;
		clearTimeout(this.#timer);
		spring?.stop();
		arrived?.();
	}

	#turn(page: number, { velocity, taken = false }: { velocity?: number; taken?: boolean } = {}): Promise<void> {
		const running = this.#spring;
		const pace = running?.running ? { velocity: running.velocity, since: running.drawnAt } : { velocity: velocity ?? 0 };
		this.#halt();
		this.#mover = 'turn';
		this.#taken = taken;
		this.#handled = false;
		this.aim = page;
		this.#free(true);
		const spring: SpringValue = new SpringValue(this.#along, { threshold: 0.5, onframe: () => this.#put(spring.value) });
		this.#spring = spring;
		return new Promise((resolve) => {
			this.#arrived = resolve;
			void spring.animateTo(page * this.#pitch, this.#motion.spring('snappy'), pace).then((there) => {
				if (there && this.#spring === spring) this.#still();
			});
		});
	}

	/** Goes where being let go here takes it. */
	#settle(velocity = 0, taken = false) {
		void this.#turn(this.#landing(velocity), { velocity, taken });
	}
	#landing(velocity: number): number {
		return pageWithin(settledPage(this.#along / this.#pitch, this.#forward, velocity), this.#owner.count);
	}

	/** Nothing is moving it any more. */
	#still() {
		if (!this.#element || !this.#pitch) return;
		const along = this.#along;
		const home = Math.round(along / this.#pitch) * this.#pitch;
		if (Math.abs(along - home) > 1.5) {
			this.#settle();
			return;
		}
		this.#halt();
		this.#put(home);
		this.#mover = undefined;
		this.#felt = this.#handled = false;
		this.#within();
		this.#ticker.reset();
		if (!this.#lifted) this.#free(false);
		// Until Chromium's own way back from there is over, or it goes on with that as soon as
		// it may snap again. A hand on it meanwhile ends that.
		else if (this.#element.hasAttribute('data-free')) this.#snaps = setTimeout(() => this.#free(false), snapsBack);
		this.#lifted = false;
	}

	#rest(after: number) {
		clearTimeout(this.#timer);
		this.#timer = setTimeout(() => {
			if (!this.#touching && this.#mover === 'browser') this.#still();
		}, after);
	}

	/** Puts it on its page once there is somewhere to put it, and again when it is another size. */
	#place = () => {
		const element = this.#element;
		if (!element) return;
		const [first, second] = element.querySelectorAll(':scope > * > [data-stop]');
		// By its own pixels, whatever a panel on its way in is scaled by.
		const scale = element.getBoundingClientRect().width / element.offsetWidth || 1;
		const pitch = !first ? 0 : second ? Math.abs(second.getBoundingClientRect().left - first.getBoundingClientRect().left) / scale : element.clientWidth;
		if (!pitch) {
			this.#pitch = 0;
			return;
		}
		const turned = this.#pitch !== 0 && Math.abs(pitch - this.#pitch) < 0.1;
		this.#pitch = pitch;
		this.#width = element.clientWidth;
		// More or fewer pages, while it is being turned: that goes on.
		if (turned && this.#mover) return;
		const page = this.aim ?? Math.round(this.#owner.state.position);
		this.#halt();
		this.#mover = undefined;
		this.#felt = false;
		this.#put(page * pitch);
		this.#free(false);
	};

	/** On the element that scrolls. */
	readonly attach: Attachment<HTMLElement> = (element) => {
		// Again for another state, and not each time that this one is somewhere else.
		const { state } = this.#owner;
		return untrack(() => this.#listen(element, state));
	};

	#listen(element: HTMLElement, state: InnerCarousel): () => void {
		this.#element = element;
		state.mover = this;
		// Somebody may have turned a page before there was any script to hear it.
		const early = this.#along;
		this.#place();
		if (early > 1 && state.position === 0 && this.#pitch) {
			this.#put(Math.round(early / this.#pitch) * this.#pitch);
		}
		const sizes = new ResizeObserver(this.#place);
		sizes.observe(element);
		if (element.firstElementChild) sizes.observe(element.firstElementChild);

		const scrolled = () => {
			// Moved by being made another size, which Safari says before it says that it is.
			if (element.clientWidth !== this.#width) {
				this.#place();
				return;
			}
			const along = this.#along;
			const by = along - this.#seen;
			if (!this.#pitch || Math.abs(by) < 1 || this.#mover === 'hold' || this.#taken) return;
			if (this.#mover !== 'browser') {
				// Anything else moving it has been taken over.
				this.#halt();
				this.#mover = 'browser';
			}
			this.#seen = along;
			this.#at(along);
			const forward = by > 0;
			const wheeled = performance.now() - this.#wheel.at < this.#wheel.lasts && this.#wheel.way === Math.sign(by);
			if (wheeled && this.#wheel.lasts !== wheelLasts) this.#wheel = { ...this.#wheel, at: performance.now(), lasts: wheelLasts };
			if (this.#touching || wheeled) {
				this.#forward = forward;
				this.#handled = true;
			} else if (this.#handled && forward !== this.#forward) {
				this.#handled = false;
				// Let go, and on its way back. A browser wants half a page, and this was turned by a quarter.
				const page = this.#landing(0);
				if (forward ? page * this.#pitch < along : page * this.#pitch > along) {
					void this.#turn(page, { taken: true });
					this.#lifted = true;
					return;
				}
			}
			// Even where it says when it ends, in case it doesn't.
			this.#rest('onscrollend' in window ? 1000 : quiet);
		};
		const ended = () => {
			if (this.#mover === 'browser' && !this.#touching) this.#still();
		};

		// By the finger, since a busy page hears of few of the scrolls it makes.
		const moved = ({ touches, timeStamp }: TouchEvent) => {
			if (touches.length === 1) this.#velocity.add(-this.#way * touches[0]!.clientX, timeStamp);
		};
		const touched = (event: TouchEvent) => {
			this.#touching = true;
			if (this.#pitch) this.#within(Math.round(this.#along / this.#pitch));
			// Not in the middle of this. One at rest is the browser's again, whose way back a finger ends.
			if (this.#mover) clearTimeout(this.#snaps);
			else this.#free(false);
			this.#velocity.reset();
			moved(event);
			this.#feel();
			if (this.#mover !== 'turn') return;
			this.#halt();
			this.#mover = 'browser';
		};
		const lifted = (event: TouchEvent) => {
			if (event.touches.length) return;
			this.#touching = false;
			if (this.#mover !== 'browser') {
				if (!this.#mover) {
					this.#felt = false;
					this.#free(false);
				}
				return;
			}
			const speed = this.#velocity.at(event.timeStamp);
			// The browser can't snap one that was caught on its way, and takes back one that was turned by a quarter.
			const caught = element.hasAttribute('data-free');
			const slow = Math.abs(speed) < flickSpeed && this.#handled;
			const at = this.#along / this.#pitch;
			if (caught || (slow && this.#landing(0) !== Math.round(at))) {
				this.#settle(speed, true);
				// Or Chromium would go on with the flick as well, over what script does. It begins
				// that after this, and a finger may be back to catch it before long.
				element.toggleAttribute('data-stopped', true);
				clearTimeout(this.#stopped);
				this.#stopped = setTimeout(() => element.removeAttribute('data-stopped'), coasts);
				this.#lifted = true;
			} else this.#rest('onscrollend' in window ? 1000 : quiet);
		};

		const wheeled = (event: WheelEvent) => {
			const across = event.shiftKey && !event.deltaX ? event.deltaY : event.deltaX;
			if (this.#owner.disabled || event.ctrlKey || Math.abs(across) < (event.shiftKey ? 0 : Math.abs(event.deltaY)) || !across) return;
			// The rest of the push that turned it, which would pull it off its page again.
			if (this.#taken) {
				if (event.cancelable) event.preventDefault();
				return;
			}
			this.#wheel = { way: Math.sign(across) * this.#way, at: performance.now(), lasts: wheelBegins };
		};

		// The page's own pictures and links can be dragged about, and here it is the page that is.
		const refuse = (event: DragEvent) => {
			if (!this.#owner.disabled && !(event.target as Element).closest?.('[draggable="true"]')) event.preventDefault();
		};
		const stopDrags = drags(element, {
			accepts: (event) => !this.#owner.disabled && this.#pitch > 0 && event.pointerType === 'mouse' && event.target instanceof Element && !takesDrags(event.target, element),
			claims: (dx, dy) => (Math.max(Math.abs(dx), Math.abs(dy)) < dragSlop ? undefined : Math.abs(dx) > Math.abs(dy)),
			start: () => {
				this.#halt();
				this.#mover = 'hold';
				this.#feel();
				this.#velocity.reset();
				this.#free(true);
				dragged = this.#along;
			},
			move: (dx, _, event) => {
				dragged = clamp(dragged - this.#way * dx, 0, this.#end);
				if (dx) this.#forward = -this.#way * dx > 0;
				this.#velocity.add(dragged, event.timeStamp);
				this.#put(dragged);
			},
			end: (_, event) => this.#settle(this.#velocity.at(event.timeStamp)),
		});
		let dragged = 0;

		element.addEventListener('scroll', scrolled, { passive: true });
		element.addEventListener('scrollend', ended);
		element.addEventListener('touchstart', touched, { passive: true });
		element.addEventListener('touchmove', moved, { passive: true });
		element.addEventListener('touchend', lifted);
		element.addEventListener('touchcancel', lifted);
		element.addEventListener('wheel', wheeled, { passive: false });
		element.addEventListener('dragstart', refuse);
		return () => {
			stopDrags();
			sizes.disconnect();
			this.#halt();
			clearTimeout(this.#snaps);
			if (state.mover === this) state.mover = undefined;
			this.#element = undefined;
			this.#pitch = 0;
			this.#mover = undefined;
			element.removeEventListener('scroll', scrolled);
			element.removeEventListener('scrollend', ended);
			element.removeEventListener('touchstart', touched);
			element.removeEventListener('touchmove', moved);
			element.removeEventListener('touchend', lifted);
			element.removeEventListener('touchcancel', lifted);
			element.removeEventListener('wheel', wheeled);
			element.removeEventListener('dragstart', refuse);
		};
	}
}
