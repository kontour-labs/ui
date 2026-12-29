import type { IconSource } from '../icons/icon-data.ts';
import type { Tone } from '../theme/tone.ts';

/**
 * Which edge of the window a stack of toasts is at. `bottom` is the usual one.
 * `top` is for a screen whose foot is spoken for, by a sheet or a player, or
 * where a thumb would rest on it.
 *
 * It decides which way the stack recedes, which way a toast arrives, and which
 * way it doesn't go when it is swiped. Where along the edge is `alignment`.
 */
export type ToastPosition = 'top' | 'bottom';

/**
 * How a toast shows the time it has left. It stands still while the clock does,
 * and a toast that stays has none.
 *
 * - `none`: it doesn't.
 * - `wipe`: its background is washed in its own ink, and the wash draws back.
 * - `bar`: a thin bar along its foot gets shorter.
 */
export type ToastCountdown = 'none' | 'wipe' | 'bar';

/** What `show` takes besides the message. */
export interface ToastOptions {
	/** What kind of news it is, by its colour. Neutral where it is left out. */
	tone?: Tone;
	/** A glyph before the message. None where it is left out, whatever the tone. */
	icon?: IconSource;
	/** The words on its button. What it does should be possible somewhere else too, because this one goes away. */
	actionLabel?: string;
	/** What its button does. The toast goes away after it. */
	onAction?: () => void;
	/**
	 * How long it stays, in milliseconds: 2,500, or 5,000 where there is an action
	 * to decide on. `Infinity` stays until something takes it away, which is
	 * seldom right: a message that stays is a `Banner`.
	 */
	duration?: number;
	/**
	 * Whether the reader can send it away. `false` is for how things are for the
	 * whole app, for as long as they are so: the phone is offline. Give it a
	 * `duration` of `Infinity`, and `dismiss` it when that changes.
	 */
	dismissible?: boolean;
}

const displayDuration = 2500;
const displayDurationWithAction = 5000;

/** One live toast. */
export class Toast {
	readonly id: number;
	readonly message: string;
	readonly tone: Tone;
	readonly icon: IconSource | undefined;
	readonly actionLabel: string | undefined;
	readonly onAction: (() => void) | undefined;
	/** 0 for one that stays. */
	readonly duration: number;
	readonly dismissible: boolean;

	/** False once it is on its way out. It is in the list until it has gone, and holds its place there. */
	showing = $state(true);
	/** Where a finger let go of it, for one that was swiped away. */
	leftFrom = $state.raw<{ x: number; y: number }>();
	/** Whether it has been drawn, so that one coming back into view doesn't arrive twice. */
	arrived = false;

	constructor(
		id: number,
		message: string,
		{ tone, icon, actionLabel, onAction, duration, dismissible }: ToastOptions & Required<Pick<ToastOptions, 'tone' | 'dismissible'>>,
	) {
		const stays = duration ?? (actionLabel === undefined ? displayDuration : displayDurationWithAction);
		this.id = id;
		this.message = message;
		this.tone = tone;
		this.icon = icon;
		this.actionLabel = actionLabel;
		this.onAction = onAction;
		this.duration = stays > 0 && Number.isFinite(stays) ? stays : 0;
		this.dismissible = dismissible;
	}
}

let inside: (state: ToastHostState) => Inner;

interface Inner {
	/** Oldest first, which is back to front on the screen. */
	readonly toasts: readonly Toast[];
	/** How many the reader has sent away. The clocks give time back when it moves. */
	readonly clears: number;
	/** `dismiss`, by the reader's own hand, which buys the others time. */
	dismissByHand(toast: Toast): void;
	/** Off the list, once it has gone or if it was never seen. */
	remove(toast: Toast): void;
}

/**
 * The toasts a `ToastHost` shows. Make one for the app, beside its host, and
 * raise them from anywhere:
 *
 * ```ts
 * const toasts = new ToastHostState();
 *
 * toasts.show('Added to favourites');
 * toasts.show("Couldn't save", { tone: 'danger', actionLabel: 'Retry', onAction: retry });
 * ```
 *
 * A toast answers something the reader just did. What is about the screen they
 * are on is a `Banner`. Never put the only copy of something important in one,
 * or the only way to do something: it goes, and a slow reader hasn't got to it.
 */
export class ToastHostState {
	#toasts = $state.raw<readonly Toast[]>([]);
	#clears = $state(0);
	#nextId = 0;

	/**
	 * Shows one, in front of any there are, and answers its id for `dismiss`.
	 *
	 * @param message What happened.
	 */
	show(message: string, { tone = 'neutral', icon, actionLabel, onAction, duration, dismissible = true }: ToastOptions = {}): number {
		const toast = new Toast(this.#nextId++, message, { tone, icon, actionLabel, onAction, duration, dismissible });
		this.#toasts = [...this.#toasts, toast];
		return toast.id;
	}

	/**
	 * Sends one on its way. The others get no more time for it: that is for the reader's own hand.
	 *
	 * @param id What `show` answered for it.
	 */
	dismiss(id: number): void {
		const toast = this.#toasts.find((each) => each.id === id);
		if (toast) toast.showing = false;
	}

	/** Sends the one in front on its way, which is the newest. */
	dismissCurrent(): void {
		const toast = this.#toasts.findLast((each) => each.showing);
		if (toast) toast.showing = false;
	}

	/** Sends them all, for leaving what they belong to. */
	clear(): void {
		for (const toast of this.#toasts) toast.showing = false;
	}

	static {
		inside = (state) => ({
			get toasts() {
				return state.#toasts;
			},
			get clears() {
				return state.#clears;
			},
			dismissByHand(toast) {
				// One already leaving clears nothing.
				if (!toast.showing || !state.#toasts.includes(toast)) return;
				state.#clears++;
				toast.showing = false;
			},
			remove(toast) {
				state.#toasts = state.#toasts.filter((each) => each !== toast);
			},
		});
	}
}

/** What `ToastHost` needs of it, and an app doesn't. */
export const innerToasts = (state: ToastHostState): Inner => inside(state);
