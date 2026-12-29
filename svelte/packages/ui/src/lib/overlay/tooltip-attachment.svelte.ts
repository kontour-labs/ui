import { getAllContexts, mount, unmount, untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import type { Slot } from '../foundation/slot.ts';
import { byKeyboard, hearInput } from '../input/input-kind.ts';
import { useFeedback, type Feedback } from '../interaction/use-feedback.ts';
import type { OverlayAlignment, OverlaySide } from './anchoring.ts';
import { useOverlayHost } from './overlay-host-state.svelte.ts';
import { hoverDelay, isOver } from './tooltip-parts.ts';
import TooltipOverlay from './TooltipOverlay.svelte';

/** What a `tooltip` can be given, besides its words. */
export interface TooltipOptions {
	/** Which side of the control it is on. Another, where there is no room. */
	side?: OverlaySide;
	/** How it lines up with the control along that side. */
	alignment?: OverlayAlignment;
	/** Off, it neither opens nor stays open. */
	enabled?: boolean;
}

/**
 * Says what a control is when the reader asks: by resting a mouse on it, by
 * reaching it with the keyboard, or by holding a finger on it.
 *
 * ```svelte
 * <IconButton icon={IconFilter} aria-label="Filter routes" {@attach tooltip('Filter routes')} />
 * ```
 *
 * A snippet can have an `<Icon>` before its words. It stays while the pointer is on
 * it, and goes with Escape, with a press anywhere else, which still does what it
 * was aimed at, and by itself four seconds after a finger opened it.
 *
 * **It is not the control's name**, which has to be there without it: an icon
 * button still needs its `aria-label`. A screen reader hears the tooltip after the
 * name where it says something else.
 *
 * On a link, a picture or a field, holding a finger is the browser's own, and
 * opens the browser's menu and not this.
 *
 * @param content What it says.
 */
export function tooltip(content: Slot, { side = 'top', alignment = 'centre', enabled = true }: TooltipOptions = {}): Attachment<HTMLElement> {
	return (element) => {
		// An attachment runs in the component it is on, so what is round that is there to be asked for.
		const tip = tips.get(element) ?? untrack(() => new Tip(element));
		untrack(() => tip.give({ content, side, alignment, enabled }));
		return () => tip.release();
	};
}

type Given = { content: Slot } & Required<TooltipOptions>;

/**
 * One for each element, kept while other words are given to it: a new
 * attachment comes with every change, and the reader is still pointing.
 */
const tips = new WeakMap<Element, Tip>();

/** As long as a phone's own, and as far as a finger may wander and be holding still. */
const longPress = 500;
const slop = 10;
/** What a browser has a menu, or a selection, of its own for. */
const browsers = 'a[href], img, video, input, textarea, select, [contenteditable]';

class Tip {
	readonly #element: HTMLElement;
	readonly #contexts: Map<unknown, unknown>;
	readonly #feedback: Feedback;
	#given = $state.raw<Given>();
	#showing = $state(false);
	#bubble: HTMLElement | undefined;
	#mounted: { overlay: object; home: HTMLElement } | undefined;
	#held = true;

	#hovered = false;
	#focused = false;
	#waiting: ReturnType<typeof setTimeout> | undefined;
	#from = { x: 0, y: 0 };
	/** The press on its way up opened the tooltip, and isn't one on the control as well. */
	#spent = false;

	constructor(element: HTMLElement) {
		this.#element = element;
		useOverlayHost();
		this.#contexts = getAllContexts();
		this.#feedback = useFeedback();
		hearInput();
		for (const [name, listener] of this.#listeners) element.addEventListener(name, listener, { capture: true });
		tips.set(element, this);
	}

	give(given: Given) {
		const before = this.#given?.enabled;
		this.#given = given;
		this.#held = true;
		if (before === given.enabled) return;
		if (!given.enabled) this.#hide();
		else if (this.#focused) this.#show();
		else if (this.#hovered) this.#wait(hoverDelay, () => this.#show());
	}

	release() {
		this.#held = false;
		// The next attachment for the same element comes before this does.
		queueMicrotask(() => {
			if (this.#held) return;
			this.#hide();
			tips.delete(this.#element);
			for (const [name, listener] of this.#listeners) this.#element.removeEventListener(name, listener, { capture: true });
			if (!this.#mounted) return;
			void unmount(this.#mounted.overlay);
			this.#mounted.home.remove();
		});
	}

	#show() {
		if (!this.#given?.enabled || this.#element.closest('[inert]')) return;
		this.#mounted ??= this.#mount();
		this.#showing = true;
	}

	#hide() {
		clearTimeout(this.#waiting);
		this.#follow(false);
		this.#showing = false;
	}

	#wait(time: number, then: () => void) {
		clearTimeout(this.#waiting);
		this.#waiting = setTimeout(then, time);
	}

	/** Not beside the element, whose neighbours are Svelte's to count, but in the same theme. */
	#mount() {
		const home = document.createElement('div');
		home.style.display = 'contents';
		home.dir = getComputedStyle(this.#element).direction;
		(this.#element.closest('.k-theme') ?? document.body).append(home);
		const [tip, element] = [this, this.#element];
		const overlay = mount(TooltipOverlay, {
			target: home,
			context: this.#contexts,
			props: {
				get visible() {
					return tip.#showing;
				},
				get content() {
					return tip.#given!.content;
				},
				get side() {
					return tip.#given!.side;
				},
				get alignment() {
					return tip.#given!.alignment;
				},
				anchor: () => element,
				describes: () => element,
				onDismiss: () => tip.#hide(),
				onBubble: (bubble: HTMLElement | undefined) => (tip.#bubble = bubble),
			},
		});
		return { overlay, home };
	}

	/** Off the control and perhaps onto the bubble, which hears nothing itself. */
	#follow(following: boolean) {
		const change = following ? window.addEventListener : window.removeEventListener;
		change('pointermove', this.#moved as EventListener);
		document.documentElement[following ? 'addEventListener' : 'removeEventListener']('pointerleave', this.#left);
	}
	readonly #moved = (event: PointerEvent) => {
		if (this.#hovered || (this.#bubble && isOver(this.#bubble, event))) return;
		this.#left();
	};
	readonly #left = () => {
		this.#follow(false);
		if (!this.#hovered && !this.#focused) this.#hide();
	};

	readonly #on: { [Name in keyof HTMLElementEventMap]?: (event: HTMLElementEventMap[Name]) => void } = {
		pointerenter: (event) => {
			if (event.pointerType !== 'mouse' || event.target !== this.#element) return;
			this.#hovered = true;
			this.#follow(false);
			if (!this.#showing) this.#wait(hoverDelay, () => this.#show());
		},
		pointerleave: (event) => {
			if (event.target !== this.#element) return;
			if (event.pointerType !== 'mouse') return clearTimeout(this.#waiting);
			this.#hovered = false;
			clearTimeout(this.#waiting);
			if (!this.#showing || this.#focused) return;
			this.#follow(true);
			this.#moved(event);
		},
		focusin: () => {
			// Only what a key brought. A press moves the focus as well, and hasn't asked.
			if (!byKeyboard()) return;
			this.#focused = true;
			this.#show();
		},
		focusout: (event) => {
			if (!this.#focused || (event.relatedTarget instanceof Node && this.#element.contains(event.relatedTarget))) return;
			this.#focused = false;
			if (!this.#hovered) this.#hide();
		},
		// Capturing, all of them: a button's own press has nothing to say about whether this is heard.
		pointerdown: (event) => {
			this.#spent = false;
			// A press on the control puts it away, and is still a press.
			if (this.#showing) return this.#hide();
			if (event.pointerType === 'mouse' || !event.isPrimary) return;
			if (event.target instanceof Element && event.target.closest(browsers)) return;
			this.#from = { x: event.clientX, y: event.clientY };
			this.#wait(longPress, () => {
				if (!this.#given?.enabled) return;
				this.#spent = true;
				this.#feedback.perform('longPress');
				this.#show();
			});
		},
		pointermove: (event) => {
			if (event.pointerType !== 'mouse' && Math.hypot(event.clientX - this.#from.x, event.clientY - this.#from.y) > slop) clearTimeout(this.#waiting);
		},
		pointerup: (event) => {
			if (event.pointerType !== 'mouse') clearTimeout(this.#waiting);
		},
		pointercancel: () => clearTimeout(this.#waiting),
		click: (event) => {
			// One from the keyboard has nothing to do with the finger that was here.
			if (!this.#spent || event.detail === 0) return;
			this.#spent = false;
			event.preventDefault();
			event.stopImmediatePropagation();
		},
	};
	readonly #listeners = Object.entries(this.#on) as [string, EventListener][];
}
