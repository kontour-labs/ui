import { getContext, setContext, tick, type Snippet } from 'svelte';
import type { Slot } from '../foundation/slot.ts';
import { focusAgain } from '../input/input-kind.ts';
import { SpringValue } from '../theme/spring-value.ts';
import type { ThemeMotion } from '../theme/theme-motion.ts';

/** One submenu open in place: where its row was in the menu, and what to draw. */
export interface MenuLevelOptions {
	/** The row it opened over. */
	row: HTMLElement;
	/** Where that is in the menu, with the inset round it, so that the level's own first row lands on it. */
	top: number;
	height: number;
	/** The tallest it may be. It scrolls past that. */
	room: number;
	readonly label: Slot;
	readonly leading: Slot | undefined;
	readonly children: Snippet;
}

export class MenuLevel {
	readonly options: MenuLevelOptions;
	/** How far it has opened. A spring goes a little past. */
	progress = $state(0);
	closing = $state(false);
	/** How tall all of it is, once it has been measured. */
	natural = $state<number>();
	readonly moving = new SpringValue(0, { onframe: () => (this.progress = this.moving.value) });
	/** What scrolls, which the keys move about in while it is on top. */
	list: HTMLElement | undefined;
	surface: HTMLElement | undefined;

	constructor(options: MenuLevelOptions) {
		this.options = options;
	}
}

/**
 * The submenus open in place over a menu, innermost last. A finger opens them
 * there, because beside a menu on a phone is off the screen or under the hand.
 */
export class MenuLevels {
	open = $state.raw<readonly MenuLevel[]>([]);
	/** The menu they are in. */
	root: HTMLElement | undefined;
	#motion: ThemeMotion;

	constructor(motion: ThemeMotion) {
		this.#motion = motion;
	}

	/** The one that can be used now, if any is open. */
	get top(): MenuLevel | undefined {
		return this.open.findLast((each) => !each.closing);
	}

	push(options: MenuLevelOptions): void {
		// One on its way out turns round.
		let level = this.open.find((each) => each.options.row === options.row);
		if (level && !level.closing) return;
		if (!level) this.open = [...this.open, (level = new MenuLevel(options))];
		level.closing = false;
		void level.moving.animateTo(1, this.#motion.spring('default'));
	}

	/** Closes it, and every one over it. */
	close(level: MenuLevel): void {
		const closing = this.open.slice(this.open.indexOf(level)).filter((each) => !each.closing);
		if (!this.open.includes(level) || !closing.length) return;
		const held = closing.some((each) => each.surface?.contains(document.activeElement));
		for (const each of closing) {
			each.closing = true;
			// The way it came, on the same spring: a long one closed in the time of a short tween is a snap.
			void each.moving.animateTo(0, this.#motion.spring('default')).then((arrived) => {
				if (arrived) this.open = this.open.filter((other) => other !== each);
			});
		}
		// Once what is under it can be reached again.
		if (held) void tick().then(() => focusAgain(level.options.row));
	}

	stop(): void {
		for (const each of this.open) each.moving.stop();
	}
}

/** What a menu's rows know of the menu. */
export interface MenuContext {
	/** Whether its rows are the options of a select, rather than things to do. */
	readonly options: boolean;
	readonly levels: MenuLevels;
	/** Closes the menu, and every menu it is in. */
	dismiss(): void;
	/** What the first of them was opened from, which has the focus back if Tab leaves. */
	opener(): HTMLElement | undefined;
}

const key = Symbol('kontour-menu');

export const provideMenu = (menu: MenuContext): void => {
	setContext(key, menu);
};

/** The menu a row is in, or nothing for one that is written outside any. */
export const enclosingMenu = (): MenuContext | undefined => getContext<MenuContext | undefined>(key);
