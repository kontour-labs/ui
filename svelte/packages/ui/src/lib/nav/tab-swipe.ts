import type { Attachment } from 'svelte/attachments';
import { drags, dragSlop } from '../components/selection/drag.ts';
import { clamp } from '../interaction/clamp.ts';
import { DetentTicker } from '../interaction/detents.ts';
import './tab-swipe.css';

/** What `tabSwipe` is given. */
export interface TabSwipeOptions {
	/** Which tab is open, from 0. */
	selectedIndex: number;
	/** How many there are. With fewer than two there is nothing to swipe to. */
	count: number;
	/** Hears each tab the finger reaches, while it is still down. */
	onSelectedIndexChange: (index: number) => void;
	/** A swipe changes nothing. The tabs still do. */
	disabled?: boolean;
}

/** How far across the pane a finger goes for each tab. */
const swipeThreshold = 0.25;

/**
 * Whether something between `target` and `pane` has a sideways drag of its own: a
 * row that scrolls, a slider, a field being typed in. The browser takes such a
 * drag away only once it has begun, which is after the swipe would have claimed it.
 * A finger selects no text by moving, so a swipe by one needn't mind a field.
 */
export function takesDrags(target: Element, pane: Element, { fields = true } = {}): boolean {
	for (let at: Element | null = target; at && at !== pane; at = at.parentElement) {
		if (fields && at.matches('input, textarea, select, [contenteditable]:not([contenteditable="false"])')) return true;
		const { overflowX, touchAction } = getComputedStyle(at);
		if (/^(none|pan-[yud])/.test(touchAction)) return true;
		if (at.scrollWidth - at.clientWidth > 1 && /auto|scroll/.test(overflowX)) return true;
	}
	return false;
}

/** Each pane's swipe, which has to outlast the attachment: choosing a tab in the middle of one makes a new one of those. */
const swipes = new WeakMap<Element, { options: TabSwipeOptions; owner: object; stop: () => void }>();

/**
 * Changes tab when a finger swipes the pane under the bar sideways. It goes on
 * the content and not on the `TabBar`: nobody swipes the bar.
 *
 * ```svelte
 * <div {@attach tabSwipe({ selectedIndex: tab, count: 3, onSelectedIndexChange: (index) => (tab = index) })}>
 * 	{#if tab === 0}<Departures />{:else if tab === 1}<RouteMap />{:else}<Alerts />{/if}
 * </div>
 * ```
 *
 * Each quarter of the pane's width is one tab, while the finger is still down, so
 * the pill goes along with it. The page still scrolls up and down, and whatever
 * inside takes sideways drags itself, a carousel or a slider, keeps them. A mouse
 * selects the words, as it does anywhere on a page.
 */
export function tabSwipe(options: TabSwipeOptions): Attachment<HTMLElement> {
	return (pane) => {
		const owner = {};
		const already = swipes.get(pane);
		if (already) Object.assign(already, { options, owner });
		else swipes.set(pane, { options, owner, stop: swipe(pane, () => swipes.get(pane)!.options) });
		pane.toggleAttribute('data-k-swipes', !options.disabled && options.count > 1);

		return () =>
			queueMicrotask(() => {
				const held = swipes.get(pane);
				if (held?.owner !== owner) return;
				held.stop();
				swipes.delete(pane);
				pane.removeAttribute('data-k-swipes');
			});
	};
}

function swipe(pane: HTMLElement, options: () => TabSwipeOptions): () => void {
	const ticker = new DetentTicker({ intent: 'snap' });
	/** Its own record of where it is, since several tabs can go by before the page has caught up. */
	let index = 0;
	let travelled = 0;
	let direction = 1;

	return drags(pane, {
		accepts: (event) => {
			const { disabled, count } = options();
			return !disabled && count > 1 && event.isPrimary && event.pointerType !== 'mouse' && event.target instanceof Element && !takesDrags(event.target, pane);
		},
		claims: (dx, dy) => (Math.max(Math.abs(dx), Math.abs(dy)) < dragSlop ? undefined : Math.abs(dx) > Math.abs(dy)),
		start: () => {
			index = options().selectedIndex;
			travelled = 0;
			direction = getComputedStyle(pane).direction === 'rtl' ? -1 : 1;
			ticker.reset();
			ticker.at(index);
		},
		move: (dx) => {
			const threshold = pane.clientWidth * swipeThreshold;
			if (threshold <= 0) return;
			travelled += dx * direction;
			const { count, onSelectedIndexChange } = options();
			const before = index;
			// To the left is forward, as a page goes.
			while (travelled <= -threshold && index < count - 1) {
				travelled += threshold;
				onSelectedIndexChange(++index);
			}
			while (travelled >= threshold && index > 0) {
				travelled -= threshold;
				onSelectedIndexChange(--index);
			}
			if (index !== before) ticker.at(index);
			// What goes past an end isn't owed on the way back.
			travelled = clamp(travelled, -threshold, threshold);
		},
		end: () => ticker.reset(),
	});
}
