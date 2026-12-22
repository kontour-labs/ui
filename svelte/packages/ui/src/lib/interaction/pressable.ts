import type { Attachment } from 'svelte/attachments';
import { press } from './press.ts';
import { useFeedback } from './use-feedback.ts';

export interface PressableOptions {
	/** What holding it down does. The press that `onclick` would have heard doesn't happen. */
	onlongpress?: () => void;
	/** What a screen reader calls the long press: "Pin", "More options". */
	longPressLabel?: string;
	/** How far it shrinks. `1` for anything large, a card or a whole row, where the surface moving reads as a flinch. */
	pressScale?: number;
	/** Whether a press shows. Off where what it opens is the answer: a picture, or one carriage of a train on a diagram. */
	showsPress?: boolean;
	/** Whether a finger can press a little way outside it, when it is smaller than a finger. Off for small things that sit close on purpose. */
	minimumTouchTarget?: boolean;
}

/** As long as a phone's own. */
export const longPress = 500;
/** How far a finger may wander and still be holding still. */
export const holdSlop = 10;

/**
 * Makes something of your own press the way the library's controls do: the wash
 * and the slight shrink, the hover, the focus ring, room for a finger, and a
 * long press if you want one.
 *
 * ```svelte
 * <button class="tile" onclick={open} {@attach pressable({ onlongpress: pin, longPressLabel: 'Pin' })}>
 * 	<Text>Perth Station</Text>
 * </button>
 * ```
 *
 * Put it on a `<button>` or an `<a>`, which bring the keyboard, `disabled` and
 * what a screen reader says. The wash and the ring follow its `border-radius`.
 * `overflow: hidden` on it would cut off a finger's extra room.
 *
 * The long press is on the keyboard too, on the key that opens a menu, and
 * Shift+F10. A page can't rely on a reader finding it, so don't make it the only
 * way to something.
 */
export function pressable({
	onlongpress,
	longPressLabel,
	pressScale = 0.97,
	showsPress = true,
	minimumTouchTarget = true,
}: PressableOptions = {}): Attachment<HTMLElement> {
	return (element) => {
		// An attachment runs in the component it is written in, so this is the theme round it.
		const feedback = onlongpress && useFeedback();
		const given: Record<string, string | undefined> = {
			'data-k-press': showsPress ? '' : 'quiet',
			'data-k-reach': minimumTouchTarget ? '' : undefined,
			'data-k-holds': onlongpress ? '' : undefined,
			'aria-description': onlongpress ? longPressLabel : undefined,
			'aria-keyshortcuts': onlongpress ? 'Shift+F10' : undefined,
		};
		// What the caller wrote themselves is left alone, both now and on the way out.
		const added = Object.entries(given).filter(([name, value]) => value !== undefined && !element.hasAttribute(name));
		for (const [name, value] of added) element.setAttribute(name, value!);

		// As the press begins rather than once: Svelte writes an element's whole
		// `style` when any of it changes, and would take this with it.
		const shrink = () => element.style.setProperty('--_press-scale', String(showsPress ? pressScale : 1));
		element.addEventListener('pointerdown', shrink);
		element.addEventListener('keydown', shrink);

		const releasePress = press(element);
		const releaseHold =
			onlongpress &&
			holds(element, () => {
				feedback?.perform('longPress');
				onlongpress();
			});
		return () => {
			releasePress?.();
			releaseHold?.();
			element.removeEventListener('pointerdown', shrink);
			element.removeEventListener('keydown', shrink);
			element.style.removeProperty('--_press-scale');
			for (const [name] of added) element.removeAttribute(name);
		};
	};
}

/**
 * Hears a long press on an element, or on something in it, and the keys that
 * stand in for one. `at` is where the finger is, and nothing for a key.
 * `touchOnly` leaves a mouse alone, for what opens on its other button.
 */
export function holds(element: HTMLElement, onlongpress: (at?: { x: number; y: number }) => void, touchOnly = false): () => void {
	let waiting: ReturnType<typeof setTimeout> | undefined;
	let from = { x: 0, y: 0 };
	let touched = false;

	const refuses = () => element.matches(':disabled, [aria-disabled="true"]');
	const give = () => clearTimeout(waiting);

	// The press that ends a long one is not a press as well. It is heard by the
	// window, because it lands on whatever is under the finger by then, which may
	// be the scrim of what the long press opened.
	const swallow = (event: MouseEvent) => {
		event.preventDefault();
		event.stopImmediatePropagation();
		swallowed();
	};
	const swallowed = () => {
		window.removeEventListener('click', swallow, true);
		for (const next of ['pointerdown', 'keydown']) window.removeEventListener(next, swallowed, true);
	};

	const listeners: { [Name in keyof HTMLElementEventMap]?: (event: HTMLElementEventMap[Name]) => void } = {
		pointerdown(event) {
			touched = event.pointerType !== 'mouse';
			give();
			if (event.button !== 0 || !event.isPrimary || refuses() || (touchOnly && !touched)) return;
			from = { x: event.clientX, y: event.clientY };
			waiting = setTimeout(() => {
				window.addEventListener('click', swallow, true);
				for (const next of ['pointerdown', 'keydown']) window.addEventListener(next, swallowed, true);
				onlongpress(from);
			}, longPress);
		},
		pointermove(event) {
			if (Math.hypot(event.clientX - from.x, event.clientY - from.y) > holdSlop) give();
		},
		pointerup: give,
		pointercancel: give,
		// Which is captured from everything inside it as well.
		pointerleave(event) {
			if (event.target === element) give();
		},
		// Android opens its menu on a hold, under the finger that is still down.
		contextmenu(event) {
			if (touched) event.preventDefault();
		},
		keydown(event) {
			if (event.key !== 'ContextMenu' && !(event.key === 'F10' && event.shiftKey)) return;
			event.preventDefault();
			if (!event.repeat && !refuses()) onlongpress();
		},
	};
	// Capturing, so that a long press is over before the caller's `onclick` hears of it.
	const all = Object.entries(listeners) as [string, EventListener][];
	for (const [name, listener] of all) element.addEventListener(name, listener, { capture: true });
	return () => {
		give();
		swallowed();
		for (const [name, listener] of all) element.removeEventListener(name, listener, { capture: true });
	};
}
