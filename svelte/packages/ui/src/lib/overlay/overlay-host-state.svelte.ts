import { getContext, setContext } from 'svelte';
import { SvelteSet } from 'svelte/reactivity';
import type { DragHost } from '../dragdrop/drag-host.svelte.ts';
import type DragLayer from '../dragdrop/DragLayer.svelte';
import { inHand } from '../input/input-kind.ts';
import { overlayLayers, type BackdropStyle, type OverlayEntry, type ScrimStyle } from './overlay-entry.ts';

/** What a component of the library's own can say besides. */
export interface OwnEntry extends Omit<OverlayEntry, 'content'> {
	/** Left out by one that draws itself where it was written, and is moved into the stack. */
	content?: OverlayEntry['content'];
	/** Whether it may be closed at all now, over the three that say how. */
	dismissible?: boolean;
	/** Whether the focus goes into it as it opens, for one that doesn't dim. One that does always takes it. */
	takesFocus?: boolean;
	/** Whether the page under it is out of reach, as it is under one that dims, for one that draws a dimming of its own. */
	modal?: boolean;
	/** A part of the page that can still be used through its scrim: a combobox's field. */
	passThrough?: () => DOMRect | undefined;
}

/** An entry in the stack, and where it has got to. */
export class Shown {
	entry: OwnEntry = $state.raw(undefined!);
	/** `lettingGo` has given the page back and is moving itself out, and `leaving` is on its way with the host's help. */
	phase = $state<'here' | 'lettingGo' | 'leaving'>('here');
	/** How far through arriving, or back through leaving. */
	progress = $state(0);
	element = $state.raw<HTMLElement>();
	/** Puts its layer in the stack, if there is one yet. `HostedEntry`'s, and called before anything in the layer has measured itself. */
	place?: (element: HTMLElement) => void;
	/** What it was opened from. */
	readonly from: HTMLElement | undefined;
	/** Whether the focus was in it when it began to go. */
	heldFocus = false;
	/** Whether what drew it has gone, and only a picture of it is left. */
	abandoned = $state(false);

	constructor(entry: OwnEntry) {
		this.entry = entry;
		this.from = typeof document === 'undefined' ? undefined : inHand();
	}

	get going(): boolean {
		return this.phase !== 'here';
	}
	get scrim(): ScrimStyle {
		return this.entry.scrim ?? 'dimmed';
	}
	get dims(): boolean {
		return this.scrim === 'dimmed';
	}
	/** Whether what is under it is out of reach. */
	get shuts(): boolean {
		return this.dims || this.entry.modal === true;
	}
	get backdrop(): BackdropStyle {
		return this.dims ? (this.entry.backdrop ?? 'blur') : 'none';
	}
	get traps(): boolean {
		return this.entry.trapFocus ?? true;
	}
	get fraction(): number {
		return Math.min(1, Math.max(0, this.entry.visibility?.() ?? this.progress));
	}
	get outsideDismisses(): boolean {
		return this.entry.dismissible ?? this.entry.dismissOnOutside ?? true;
	}
	get backDismisses(): boolean {
		return this.entry.dismissible ?? this.entry.dismissOnBack ?? true;
	}
	get scrollDismisses(): boolean {
		return this.entry.dismissible !== false && (this.entry.dismissOnScroll ?? ((this.entry.dismissOnOutside ?? true) && !this.dims));
	}
}

let inside: (state: OverlayHostState) => Inner;

/** What a drag needs drawn beside the overlays: what a screen reader is told of it. Only an app that drags has it. */
interface Drags {
	layer: typeof DragLayer;
	drags: DragHost;
}

interface Inner {
	drags: Drags | undefined;
	readonly rendered: Shown[];
	/** Where the entries are drawn. */
	stack: HTMLElement | undefined;
	/** The bars along the foot of the window, which toasts stand clear of. */
	readonly bars: SvelteSet<Element>;
	readonly backTarget: Shown | undefined;
	find(key: unknown): Shown | undefined;
	/** Where the focus goes back to: what it was opened from or, where that is going too, what that was opened from. */
	origin(shown: Shown): HTMLElement | undefined;
	show(entry: OwnEntry): void;
	letGo(key: unknown): void;
	takeBack(key: unknown): void;
	/** What drew it has gone. It goes too, from where it is. */
	abandon(key: unknown): void;
	finish(shown: Shown): void;
	dismiss(shown: Shown, by: 'outside' | 'scroll' | 'back'): void;
}

/**
 * The stack an `OverlayHost` draws. `useOverlayHost()` answers the one a
 * component is under.
 */
export class OverlayHostState {
	#shown = $state.raw<Shown[]>([]);
	#stack = $state.raw<HTMLElement>();
	#bars = new SvelteSet<Element>();
	#drags = $state.raw<Drags>();

	// By layer, and by when they were shown within one.
	readonly #rendered = $derived(this.#shown.toSorted((a, b) => overlayLayers.indexOf(a.entry.layer) - overlayLayers.indexOf(b.entry.layer)));
	readonly #here = $derived(this.#rendered.filter((each) => !each.going));

	/** What is showing, lowest first, without what is on its way out. */
	get visible(): readonly Omit<OverlayEntry, 'content'>[] {
		return this.#here.map((each) => each.entry);
	}
	get isEmpty(): boolean {
		return this.#here.length === 0;
	}
	/** Whether something is showing that an `OverlayQueue` waits for: anything but a tooltip or a toast. */
	get isBusy(): boolean {
		return this.#here.some(({ entry }) => entry.layer !== 'tooltip' && entry.layer !== 'toast');
	}
	/** Whether Escape would close something. */
	get canDismissOnBack(): boolean {
		return this.#here.some((each) => each.backDismisses);
	}

	/**
	 * Shows it, or replaces the one with its key. One on its way out turns round.
	 *
	 * @param entry What to show.
	 */
	show(entry: OverlayEntry): void {
		this.#show(entry);
	}

	/**
	 * Takes it away, with the animation it leaves by.
	 *
	 * @param key The entry's own key.
	 */
	hide(key: unknown): void {
		const shown = this.#find(key);
		if (shown && shown.phase !== 'leaving') this.#go(shown, 'leaving');
	}

	/**
	 * @param key The entry's own key.
	 */
	isShowing(key: unknown): boolean {
		return this.#here.some((each) => each.entry.key === key);
	}

	/** Closes the topmost that Escape would, and answers whether there was one. */
	dismissTop(): boolean {
		const top = this.#here.findLast((each) => each.backDismisses);
		if (top) this.#dismiss(top);
		return top !== undefined;
	}

	#find(key: unknown): Shown | undefined {
		return this.#shown.find((each) => each.entry.key === key && !each.abandoned);
	}

	#show(entry: OwnEntry) {
		const existing = this.#find(entry.key);
		if (existing) {
			existing.entry = entry;
			existing.phase = 'here';
		} else {
			this.#shown = [...this.#shown, new Shown(entry)];
		}
	}

	#go(shown: Shown, phase: 'lettingGo' | 'leaving') {
		// Asked now, because what is out of reach loses the focus before anything hears of it.
		if (!shown.going) shown.heldFocus = shown.element?.contains(document.activeElement) ?? false;
		shown.phase = phase;
	}

	#dismiss(shown: Shown) {
		shown.entry.onDismiss?.();
		if (!shown.entry.managesOwnExit) this.hide(shown.entry.key);
	}

	static {
		inside = (state) => ({
			get rendered() {
				return state.#rendered;
			},
			get stack() {
				return state.#stack;
			},
			set stack(element) {
				state.#stack = element;
			},
			get drags() {
				return state.#drags;
			},
			set drags(drags) {
				state.#drags = drags;
			},
			get bars() {
				return state.#bars;
			},
			// One that shuts the page out and may not be closed keeps Escape from what is under it.
			get backTarget() {
				return state.#here.findLast((each) => each.backDismisses || each.shuts);
			},
			find: (key) => state.#find(key),
			origin(shown) {
				let { from } = shown;
				for (const under of state.#rendered.toReversed()) if (under !== shown && under.going && from && under.element?.contains(from)) from = under.from ?? from;
				return from;
			},
			show: (entry) => state.#show(entry),
			letGo(key) {
				const shown = state.#find(key);
				if (shown && !shown.going) state.#go(shown, 'lettingGo');
			},
			takeBack(key) {
				const shown = state.#find(key);
				if (shown?.phase === 'lettingGo') shown.phase = 'here';
			},
			abandon(key) {
				const shown = state.#find(key);
				if (!shown) return;
				const { layer, scrim, backdrop, trapFocus } = shown.entry;
				shown.progress = shown.fraction;
				shown.abandoned = true;
				shown.entry = { key, layer, scrim, backdrop, trapFocus };
				state.#go(shown, 'leaving');
			},
			finish(shown) {
				state.#shown = state.#shown.filter((each) => each !== shown);
			},
			dismiss(shown, by) {
				const may = by === 'outside' ? shown.outsideDismisses : by === 'scroll' ? shown.scrollDismisses : shown.backDismisses;
				if (may && !shown.going) state.#dismiss(shown);
			},
		});
	}
}

/** What the library's own overlays need of the stack, and an app doesn't. */
export const innerHost = (state: OverlayHostState): Inner => inside(state);

const key = Symbol('kontour-overlay-host');

export function provideOverlayHost(state: OverlayHostState): void {
	setContext(key, state);
}

/** The stack, for something that is only helped by there being one. */
export const enclosingOverlayHost = (): OverlayHostState | undefined => getContext<OverlayHostState | undefined>(key);

/**
 * The stack a component's overlays go in. Call it while the component is being
 * set up. It throws where there is none: an overlay that is quietly never drawn
 * looks like a feature that is missing.
 */
export function useOverlayHost(): OverlayHostState {
	const state = enclosingOverlayHost();
	if (!state) throw new Error('No OverlayHost found. Wrap your app in <OverlayHost>, inside <KontourTheme>: dialogs, sheets, menus and toasts are all drawn in it.');
	return state;
}

const layerKey = Symbol('kontour-overlay-layer');

/** Tells what is in an overlay which one it is in. */
export function provideShown(shown: () => Shown | undefined): void {
	setContext(layerKey, shown);
}

/** The overlay a component is in, if it is in one. Ask for it while the component is being set up, and it answers whenever. */
export const enclosingShown = (): (() => Shown | undefined) | undefined => getContext<(() => Shown | undefined) | undefined>(layerKey);
