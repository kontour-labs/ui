import type { Attachment } from 'svelte/attachments';
import { enclosingScroller, holdStyle } from '../../foundation/scroller.ts';
import { dragSlop, drags } from '../selection/drag.ts';

export interface Pull {
	enabled: () => boolean;
	/** Whether a mouse pulls as well. */
	withMouse: () => boolean;
	start(): void;
	/** Pulled by this many pixels, down being more. Answers how many of them it went. */
	move(by: number): number;
	/** Let go of, or, where it wasn't `lifted`, taken away. */
	end(lifted: boolean): void;
}

const page = () => document.scrollingElement ?? document.documentElement;

/** Whether an element scrolls up and down, or would if there were more in it. */
const scrolls = (style: CSSStyleDeclaration) => /auto|scroll/.test(style.overflowY);

/**
 * What scrolls what was touched, or `undefined` where a pull there isn't ours:
 * something under the finger is dragged by script, or can still be scrolled up.
 */
function scrollerFor(target: Element, area: Element): Element | undefined {
	for (let at: Element | null = target; at; at = at.parentElement) {
		const style = getComputedStyle(at);
		if (/^(none|pan-x|pan-left|pan-right|pinch-zoom)$/.test(style.touchAction)) return undefined;
		if (scrolls(style) && at.scrollHeight > at.clientHeight) return at.scrollTop > 0 ? undefined : at;
		if (at === area) break;
	}
	const outer = enclosingScroller(area) ?? page();
	return outer.scrollTop > 0 ? undefined : outer;
}

/**
 * A pull down on something that is at its very top.
 *
 * Touch events, because only they can keep the browser from scrolling once a finger
 * is down. Nothing is asked of a browser that is going to scroll: the first
 * movement says which it is, and one that isn't down from the top is let alone for
 * good. Once it is a pull the browser has none of it, neither its own pull to
 * refresh nor Safari's bounce, so on the way back up the list is scrolled here.
 */
export const pullGesture =
	(on: Pull): Attachment<HTMLElement> =>
	(area) => {
		let finger: number | undefined;
		let scroller: Element | undefined;
		let pulling = false;
		let [fromX, fromY, atY] = [0, 0, 0];
		// While it refreshes too, when a pull does nothing here: the browser's own would load the page again.
		const held = new Map<Element, () => void>();
		const contain = (each: Element) => {
			if (!held.has(each)) held.set(each, holdStyle(each, { overscrollBehaviorY: 'contain' }));
		};
		contain(enclosingScroller(area) ?? document.documentElement);

		const move = (by: number) => {
			if (!scroller) return;
			// Down, the list is brought back to its top first. Up, the pull is let in first.
			const back = by > 0 ? Math.min(by, scroller.scrollTop) : 0;
			const left = by - back;
			const pulled = left > 0 ? on.move(left) && left : left < 0 ? on.move(left) : 0;
			const rest = back + (left - pulled);
			if (rest) scroller.scrollBy({ top: -rest, behavior: 'instant' });
		};
		const finish = (lifted: boolean) => {
			const pulled = pulling;
			finger = undefined;
			pulling = false;
			if (pulled) on.end(lifted);
		};

		const down = (event: TouchEvent) => {
			if (event.touches.length > 1) {
				if (!pulling) finger = undefined;
				return;
			}
			finger = undefined;
			// Zoomed in, a finger moves the page about.
			if (!on.enabled() || (window.visualViewport?.scale ?? 1) > 1.01) return;
			const touch = event.touches[0]!;
			scroller = scrollerFor(event.target as Element, area);
			if (!scroller) return;
			if (area.contains(scroller)) contain(scroller);
			finger = touch.identifier;
			[fromX, fromY] = [touch.clientX, touch.clientY];
		};
		const moved = (event: TouchEvent) => {
			const touch = [...event.changedTouches].find((each) => each.identifier === finger);
			if (!touch) return;
			if (!pulling) {
				const [dx, dy] = [touch.clientX - fromX, touch.clientY - fromY];
				// Something in it has this one already, such as a row being swiped.
				if (event.defaultPrevented) return void (finger = undefined);
				if (Math.hypot(dx, dy) < dragSlop) return;
				if (dy <= Math.abs(dx) || !event.cancelable || !on.enabled()) return void (finger = undefined);
				pulling = true;
				atY = fromY + dragSlop;
				on.start();
			}
			event.preventDefault();
			move(touch.clientY - atY);
			atY = touch.clientY;
		};
		const up = (event: TouchEvent) => {
			if ([...event.changedTouches].some((each) => each.identifier === finger)) finish(event.type === 'touchend');
		};

		// Words that were selected before would be carried off, and the pointer with them.
		const carried = (event: DragEvent) => {
			if (on.withMouse() && on.enabled() && !(event.target as Element).closest?.('[draggable="true"]')) event.preventDefault();
		};
		area.addEventListener('dragstart', carried);
		area.addEventListener('touchstart', down, { passive: true });
		area.addEventListener('touchmove', moved, { passive: false });
		area.addEventListener('touchend', up);
		area.addEventListener('touchcancel', up);
		const stopMouse = drags(area, {
			accepts: (event) => {
				if (event.pointerType !== 'mouse' || !on.withMouse() || !on.enabled()) return false;
				const target = event.target as Element;
				if (target.closest('input, textarea, select, [contenteditable]:not([contenteditable="false"]), [draggable="true"]')) return false;
				return (scroller = scrollerFor(target, area)) !== undefined;
			},
			claims: (dx, dy) => (Math.hypot(dx, dy) < dragSlop ? undefined : dy > Math.abs(dx)),
			start: () => {
				pulling = true;
				on.start();
			},
			move: (_dx, dy) => move(dy),
			end: finish,
		});
		return () => {
			stopMouse();
			for (const release of held.values()) release();
			area.removeEventListener('dragstart', carried);
			area.removeEventListener('touchstart', down);
			area.removeEventListener('touchmove', moved);
			area.removeEventListener('touchend', up);
			area.removeEventListener('touchcancel', up);
		};
	};
