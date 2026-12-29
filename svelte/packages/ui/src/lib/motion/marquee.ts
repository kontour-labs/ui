import type { Attachment } from 'svelte/attachments';
import { lengthValue, type Length } from '../theme/css.ts';
import './marquee.css';

/**
 * How a marquee goes through words too wide for their box. `loop` goes round and
 * round, with a second copy following in a gap behind. `backAndForth` glides
 * until the end shows, waits, and glides home, and is the one where the start and
 * the end both matter: a loop shows the last words of one copy beside the first
 * of the next, "Stand E  Elizabeth Quay", which is a stop that doesn't exist.
 */
export type MarqueeTravel = 'loop' | 'backAndForth';

export interface MarqueeOptions {
	/** How many passes before it settles at its start. There and back is one. `Infinity` for a live status line, and not for a list. */
	iterations?: number;
	/** How long it waits before it sets off, and between passes, in milliseconds: long enough to read the first words standing still. */
	pause?: number;
	/** In pixels a second. Reading pace. */
	velocity?: number;
	/** How far behind the words their next copy follows, going round. */
	gap?: Length;
	/** Whether it can be pulled sideways to be read by hand. It then takes sideways drags from whatever it is in. */
	draggable?: boolean;
	/** Whether the words go round and round, or there and back. */
	travel?: MarqueeTravel;
}

/** How far a pull goes before it is one, and not a press. */
const slop = 6;
/** What a throw keeps of its speed, by the second. */
const drag = 0.02;

/**
 * Scrolls words sideways when they are too wide for their box, and does nothing
 * when they fit.
 *
 * ```svelte
 * <Text maxLines={1} overflow="ellipsis" {@attach marquee()}>{stop.name}</Text>
 * ```
 *
 * For the label that is nearly always short: a stop's name, what is playing. Keep
 * the `maxLines` and the `ellipsis`, which are what shows when it isn't running,
 * on the server and under reduced motion, where it never sets off by itself.
 */
export function marquee({
	iterations = 3,
	pause = 1600,
	velocity = 40,
	gap = 'var(--k-marquee-gap)',
	draggable = false,
	travel = 'loop',
}: MarqueeOptions = {}): Attachment<HTMLElement> {
	return (element) => {
		const bounces = travel === 'backAndForth';
		const still = matchMedia('(prefers-reduced-motion: reduce)');
		let reach = 0;
		let offset = 0;
		let left = iterations;
		/** Whether it is on its way out, or at its start, rather than on its way home: what a pull that ends goes on with. */
		let outbound = true;
		let copy: HTMLElement | undefined;
		let frame: number | undefined;

		const calm = () => Number(getComputedStyle(element).getPropertyValue('--k-motion-amount') || 1) === 0;
		// Along the line, which in a right to left one is leftwards, and which scrolling counts down from 0.
		const sign = () => (getComputedStyle(element).direction === 'rtl' ? -1 : 1);
		const put = (to: number) => {
			offset = to;
			element.scrollLeft = to * sign();
		};
		const stop = () => {
			if (frame !== undefined) cancelAnimationFrame(frame);
			frame = undefined;
		};

		/** Ready to move, with a second copy to go round to; or as it was. */
		function dress(on: boolean): void {
			if (on === element.hasAttribute('data-k-marquee')) return;
			element.toggleAttribute('data-k-marquee', on);
			watching(() => {
				copy?.remove();
				copy = undefined;
				if (!on || bounces) return;
				copy = document.createElement('span');
				copy.append(...[...element.childNodes].map((node) => node.cloneNode(true)));
				for (const it of copy.querySelectorAll('[id]')) it.removeAttribute('id');
				copy.inert = true;
				copy.setAttribute('aria-hidden', 'true');
				copy.dataset.kMarqueeCopy = '';
				copy.style.setProperty('--_marquee-gap', lengthValue(gap)!);
				element.append(copy);
				// One whole pass is from the words to their copy.
				const from = document.createRange();
				from.selectNodeContents(element);
				from.setEndBefore(copy);
				const [first, second] = [from.getBoundingClientRect(), copy.getBoundingClientRect()];
				reach = Math.abs(sign() > 0 ? second.left - first.left : second.right - first.right);
			});
		}

		/** Moves on by `by`, and says whether an end stopped it short. Going round there is no end. */
		function moveBy(by: number): boolean {
			if (!bounces) {
				put((((offset + by) % reach) + reach) % reach);
				return false;
			}
			const to = offset + by;
			put(Math.min(reach, Math.max(0, to)));
			return offset !== to;
		}

		/** Waits, then goes to `to` at reading pace. */
		function glide(to: number, then: () => void): void {
			const from = offset;
			const start = performance.now() + pause;
			const step = (now: number) => {
				const gone = Math.max(0, ((now - start) / 1000) * velocity);
				const whole = Math.abs(to - from);
				if (gone > 0 || !whole) put(from + Math.sign(to - from) * Math.min(gone, whole));
				if (gone < whole) frame = requestAnimationFrame(step);
				else {
					frame = undefined;
					then();
				}
			};
			frame = requestAnimationFrame(step);
		}

		/** Settled at its start, with nothing left to do: words cut off with their ellipsis again. */
		function rest(): void {
			put(0);
			outbound = true;
			if (!draggable || calm()) dress(false);
		}

		function pass(): void {
			stop();
			if (!reach) return;
			if (offset === 0 && (left <= 0 || calm())) return rest();
			if (offset === 0) dress(true);
			if (bounces) {
				const home = () => {
					outbound = false;
					glide(0, () => {
						outbound = true;
						left = Math.max(0, left - 1);
						pass();
					});
				};
				if (outbound && left > 0) glide(reach, home);
				else home();
				return;
			}
			// Part-way with none left, it goes home the shorter way rather than reading it all again.
			const forward = left > 0 || offset > reach / 2;
			glide(forward ? reach : 0, () => {
				put(0);
				if (forward) left = Math.max(0, left - 1);
				pass();
			});
		}

		/** From the beginning, for new words or a new width. */
		function begin(): void {
			stop();
			dress(false);
			put(0);
			outbound = true;
			left = iterations;
			reach = element.scrollWidth - element.clientWidth;
			if (reach <= 1) reach = 0;
			element.toggleAttribute('data-k-marquee-drags', draggable && reach > 0);
			if (reach) pass();
		}

		const changed = new MutationObserver(begin);
		function watching(act: () => void): void {
			// What it does to the words itself is not a change to them.
			changed.disconnect();
			act();
			changed.observe(element, { characterData: true, childList: true, subtree: true });
		}
		let width = element.clientWidth;
		const resized = new ResizeObserver(() => {
			if (element.clientWidth === width) return;
			width = element.clientWidth;
			begin();
		});
		watching(begin);
		resized.observe(element);
		still.addEventListener('change', begin);
		document.fonts.addEventListener('loadingdone', begin);

		const release = draggable && pulls();
		return () => {
			stop();
			dress(false);
			changed.disconnect();
			resized.disconnect();
			still.removeEventListener('change', begin);
			document.fonts.removeEventListener('loadingdone', begin);
			element.removeAttribute('data-k-marquee-drags');
			if (release) release();
		};

		function pulls(): () => void {
			let pointer: number | undefined;
			let held = false;
			let at = 0;
			let seen: { x: number; time: number }[] = [];

			const down = (event: PointerEvent) => {
				held = false;
				if (!reach || !event.isPrimary || event.button !== 0) return;
				pointer = event.pointerId;
				at = event.clientX;
			};
			const move = (event: PointerEvent) => {
				if (event.pointerId !== pointer) return;
				if (!held) {
					if (Math.abs(event.clientX - at) < slop) return;
					held = true;
					at = event.clientX;
					seen = [];
					element.setPointerCapture(event.pointerId);
					stop();
					dress(true);
				}
				event.stopPropagation();
				moveBy((at - event.clientX) * sign());
				at = event.clientX;
				seen = [...seen.filter((it) => event.timeStamp - it.time < 100), { x: event.clientX, time: event.timeStamp }];
			};
			const up = (event: PointerEvent) => {
				if (event.pointerId !== pointer) return;
				pointer = undefined;
				if (!held) return;
				const first = seen[0];
				const took = first ? (event.timeStamp - first.time) / 1000 : 0;
				coast(first && took > 0 ? ((first.x - event.clientX) / took) * sign() : 0);
			};
			// The press that ends a pull isn't one.
			const click = (event: MouseEvent) => {
				if (!held) return;
				held = false;
				event.preventDefault();
				event.stopImmediatePropagation();
			};

			const listeners = { pointerdown: down, pointermove: move, pointerup: up, pointercancel: up, click };
			for (const [name, listener] of Object.entries(listeners)) element.addEventListener(name, listener as EventListener, { capture: true });
			return () => {
				for (const [name, listener] of Object.entries(listeners)) element.removeEventListener(name, listener as EventListener, { capture: true });
			};
		}

		/** Spends the speed it was let go at, then carries on. */
		function coast(speed: number): void {
			let last = performance.now();
			const step = (now: number) => {
				const seconds = Math.max(0, now - last) / 1000;
				last = now;
				speed *= drag ** seconds;
				const stopped = moveBy(speed * seconds);
				if (!stopped && Math.abs(speed) > 10) frame = requestAnimationFrame(step);
				// Pulled by hand it stays where it was put, where nothing moves by itself.
				else if (!calm()) pass();
			};
			frame = requestAnimationFrame(step);
		}
	};
}
