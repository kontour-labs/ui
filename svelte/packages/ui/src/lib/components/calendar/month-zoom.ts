import type { Attachment } from 'svelte/attachments';
import { dragSlop } from '../selection/drag.ts';

export interface ZoomOptions {
	enabled: () => boolean;
	/** Two fingers have moved apart, or together, or are letting go. */
	begin: () => void;
	/** By this much since the last, about the middle of them, which has come from `from`. */
	pinch: (factor: number, at: number, from: number) => void;
	settle: (at: number) => void;
	/** One more, or one fewer, about a place: the wheel's way, and the keyboard's. */
	step: (by: 1 | -1, at: number) => void;
}

/** A gesture from a trackpad, as Safari alone has it. */
interface GestureEvent extends UIEvent {
	readonly scale: number;
	readonly clientY: number;
}

/**
 * Two fingers pinched, or Ctrl or Command and the wheel, over an element. One
 * finger is left alone: it scrolls, or holds.
 *
 * By touch events, and not pointer ones, which a browser takes back as soon as it
 * makes a scroll of two fingers.
 */
export function zooms({ enabled, begin, pinch, settle, step }: ZoomOptions): Attachment<HTMLElement> {
	return (element) => {
		const down = (y: number) => y - element.getBoundingClientRect().top;
		let first: number | undefined;
		let span = 0;
		let middle = 0;
		let live = false;
		const measure = ([a, b]: TouchList | Touch[]) => ({ apart: Math.hypot(a!.clientX - b!.clientX, a!.clientY - b!.clientY), at: down((a!.clientY + b!.clientY) / 2) });

		const start = (event: TouchEvent) => {
			if (event.touches.length !== 2 || !enabled()) return;
			event.preventDefault();
			({ apart: first, at: middle } = measure(event.touches));
		};
		const move = (event: TouchEvent) => {
			// The finger that is left is not a scroll, and nor is the first of two.
			if (live || first !== undefined) event.preventDefault();
			if (first === undefined || event.touches.length !== 2) return;
			const { apart, at } = measure(event.touches);
			if (!live) {
				if (Math.abs(apart - first) <= dragSlop * 2) return;
				live = true;
				span = apart;
				middle = at;
				return begin();
			}
			if (apart && span) pinch(apart / span, at, middle);
			span = apart;
			middle = at;
		};
		const end = (event: TouchEvent) => {
			if (event.touches.length) return;
			first = undefined;
			if (live) settle(middle);
			live = false;
		};

		// A trackpad's pinch is a wheel with Ctrl, in small amounts, and a mouse's wheel turns a whole notch.
		let turned = 0;
		let rested: ReturnType<typeof setTimeout> | undefined;
		const wheel = (event: WheelEvent) => {
			if (!(event.ctrlKey || event.metaKey) || !event.deltaY) return;
			event.preventDefault();
			if (!enabled()) return;
			clearTimeout(rested);
			rested = setTimeout(() => (turned = 0), 200);
			turned += event.deltaMode ? event.deltaY * 40 : event.deltaY;
			if (Math.abs(turned) < 30) return;
			step(turned < 0 ? -1 : 1, down(event.clientY));
			turned = 0;
		};
		let scale = 1;
		const gesture = (event: Event) => {
			const { type, scale: now, clientY } = event as GestureEvent;
			event.preventDefault();
			// An iPhone has these as well as the touches, which have been heard.
			if (live || first !== undefined || !enabled()) return;
			if (type === 'gesturestart') {
				scale = 1;
				begin();
			} else if (type === 'gesturechange') {
				pinch(now / scale, down(clientY), down(clientY));
				scale = now;
			} else settle(down(clientY));
		};

		element.addEventListener('touchstart', start, { passive: false });
		element.addEventListener('touchmove', move, { passive: false });
		element.addEventListener('touchend', end);
		element.addEventListener('touchcancel', end);
		element.addEventListener('wheel', wheel, { passive: false });
		const gestures = ['gesturestart', 'gesturechange', 'gestureend'];
		for (const it of gestures) element.addEventListener(it, gesture, { passive: false });
		return () => {
			clearTimeout(rested);
			element.removeEventListener('touchstart', start);
			element.removeEventListener('touchmove', move);
			element.removeEventListener('touchend', end);
			element.removeEventListener('touchcancel', end);
			element.removeEventListener('wheel', wheel);
			for (const it of gestures) element.removeEventListener(it, gesture);
		};
	};
}
