import type { Attachment } from 'svelte/attachments';
import { SpringValue } from '../theme/spring-value.ts';
import { FingerTrack } from './sheet-physics.ts';

/** How far a finger goes before whose it is is settled. Less than any browser waits before it starts to scroll. */
const slop = 6;
/** How long a sheet that is let go of coasts for, in seconds of its own speed: UIKit's. Past half of the way, it goes. */
const coasts = 0.499;
/** What carries it on. Aimed a little past the end and stopped as it gets there, so that it arrives moving and doesn't creep in. */
const spring = { dampingRatio: 1, stiffness: 200 };
const past = 0.05;

/** Whether something in the sheet has a use of its own for a finger going sideways: a carousel, a slider, a switch. */
function ownsSideways(from: EventTarget | null, within: Element): boolean {
	for (let each = from instanceof Element ? from : null; each && each !== within; each = each.parentElement) {
		if (each.matches('input[type="range"]')) return true;
		const { overflowX, touchAction } = getComputedStyle(each);
		// What follows a finger by itself has to say so here, or the browser would take the finger from it.
		// The sheet's own scrolling part says the same, for the sheet.
		if (!each.hasAttribute('data-k-side-sheet-body') && !/auto|manipulation|pan-x/.test(touchAction)) return true;
		if (each.scrollWidth - each.clientWidth > 1 && /auto|scroll/.test(overflowX)) return true;
	}
	return false;
}

interface SideSwipeOptions {
	/** Whether it can be swiped away now. */
	enabled: () => boolean;
	/** Whether it is on its way out some other way, which goes on from where the finger had it. */
	going: () => boolean;
	/** Whether a finger that goes down here may be one, for a pane, which leaves the window's edge to the browser. */
	from?: (x: number, towardsRight: boolean) => boolean;
	/** It has been swiped all the way. */
	onAway: () => void;
}

/** A finger taking a sheet, or a pane, back to the edge it came from. */
export class SideSwipe {
	/** How far gone it is, from 0 to 1. */
	away = $state(0);
	/** Whether a finger has moved it, and it isn't home yet. */
	dragged = $state(false);
	#options: SideSwipeOptions;
	#held = false;
	#carried = new SpringValue(0, {
		threshold: 0.001,
		onframe: () => {
			const { value, target } = this.#carried;
			this.away = Math.min(1, Math.max(0, value));
			if (this.#carried.running && (target > 0 ? value >= 1 : value <= 0)) this.#carried.stop();
		},
	});

	constructor(options: SideSwipeOptions) {
		this.#options = options;
	}

	/** Springs back, from wherever it was left. */
	home(): void {
		if (!this.#held && this.away > 0) void this.#release(false, 0);
	}
	/** Puts it back at once, for one that isn't on the screen. */
	clear(): void {
		this.#carried.stop();
		this.#held = this.dragged = false;
		this.away = 0;
	}

	async #release(goes: boolean, velocity: number): Promise<void> {
		this.#held = false;
		this.#carried.snapTo(this.away);
		await this.#carried.animateTo(goes ? 1 + past : -past, spring, { velocity });
		// Stopped before it was there: something else has it.
		if (this.#held || this.away !== (goes ? 1 : 0)) return;
		if (!goes) {
			this.dragged = false;
			return;
		}
		this.#options.onAway();
		if (!this.#options.going()) this.home();
	}

	/** `towardsRight` is asked as a finger goes down: which way is out. */
	follow(towardsRight: () => boolean): Attachment<HTMLElement> {
		return (element) => {
			const { enabled, going } = this.#options;
			let finger: number | undefined;
			let start = { x: 0, y: 0 };
			let [sign, width, along] = [1, 1, 0];
			let track = new FingerTrack(0);

			const down = (event: TouchEvent) => {
				if (finger !== undefined || this.#carried.running || event.touches.length > 1 || !enabled() || going() || ownsSideways(event.target, element)) return;
				const touch = event.changedTouches[0]!;
				if (this.#options.from?.(touch.clientX, towardsRight()) === false) return;
				finger = touch.identifier;
				start = { x: touch.clientX, y: touch.clientY };
				sign = towardsRight() ? 1 : -1;
				width = Math.max(1, element.offsetWidth);
				along = 0;
				track = new FingerTrack(event.timeStamp);
			};
			const moved = (event: TouchEvent) => {
				const touch = [...event.changedTouches].find((each) => each.identifier === finger);
				if (!touch) return;
				const [dx, dy] = [(touch.clientX - start.x) * sign, touch.clientY - start.y];
				if (!this.#held) {
					if (Math.hypot(dx, dy) < slop) return;
					// Something in it took this one, or the browser is scrolling already.
					if (dx <= 0 || dx < Math.abs(dy) || event.defaultPrevented || !event.cancelable) {
						finger = undefined;
						return;
					}
					this.#held = this.dragged = true;
				}
				event.preventDefault();
				if (going() || !enabled()) {
					finger = undefined;
					this.#held = false;
					if (!going()) this.home();
					return;
				}
				track.move(event.timeStamp, dx - along);
				along = dx;
				// From where the finger went down, so that the sheet is under it.
				this.away = Math.min(1, Math.max(0, along / width));
			};
			const up = (event: TouchEvent) => {
				if (![...event.changedTouches].some((each) => each.identifier === finger)) return;
				finger = undefined;
				if (!this.#held) return;
				if (going()) {
					this.#held = false;
					return;
				}
				const velocity = event.type === 'touchend' ? track.velocity(event.timeStamp) / width : 0;
				void this.#release(event.type === 'touchend' && enabled() && this.away + velocity * coasts > 0.5, velocity);
			};

			element.addEventListener('touchstart', down, { passive: true });
			element.addEventListener('touchmove', moved, { passive: false });
			element.addEventListener('touchend', up);
			element.addEventListener('touchcancel', up);
			return () => {
				this.clear();
				element.removeEventListener('touchstart', down);
				element.removeEventListener('touchmove', moved);
				element.removeEventListener('touchend', up);
				element.removeEventListener('touchcancel', up);
			};
		};
	}
}
