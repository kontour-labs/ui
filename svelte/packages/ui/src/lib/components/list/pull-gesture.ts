import type { Attachment } from 'svelte/attachments';
import { Coasting } from '../../interaction/coasting.ts';
import { enclosingScroller, holdStyle } from '../../foundation/scroller.ts';
import { dragSlop, drags } from '../selection/drag.ts';

export interface Pull {
	enabled: () => boolean;
	/** Whether a mouse pulls as well, and a wheel or a trackpad scrolled up. */
	withMouse: () => boolean;
	/** Whether it goes with the hand, or in the steps a wheel does and has to be carried between them. */
	start(inSteps?: boolean): void;
	/** Pulled by this many pixels, down being more. Answers how many of them it went. */
	move(by: number): number;
	/** Let go of, or, where it wasn't `lifted`, taken away. */
	end(lifted: boolean): void;
}

/** How long a scroll is quiet before it is let go of, and before the next is another gesture. */
const quietAfter = 250;
/** What each pixel of a trackpad is worth, whose pixels are faster than a finger's, and the most that one turn of a wheel is. */
const wheelGain = 0.6;
const wheelStep = 24;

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

		/** Answers how far it scrolled the list, which is what the pull had no use for. */
		const move = (by: number) => {
			if (!scroller) return 0;
			// Down, the list is brought back to its top first. Up, the pull is let in first.
			const back = by > 0 ? Math.min(by, scroller.scrollTop) : 0;
			const left = by - back;
			const pulled = left > 0 ? on.move(left) && left : left < 0 ? on.move(left) : 0;
			const rest = back + (left - pulled);
			if (rest) scroller.scrollBy({ top: -rest, behavior: 'instant' });
			return rest;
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
			move: (_dx, dy) => void move(dy),
			end: finish,
		});

		// A wheel or a trackpad. Only a scroll that begins at the top is a pull, so that
		// one on its way up to there stops there.
		let last = -Infinity;
		let scroll: 'begun' | 'pulling' | 'over' = 'over';
		let quiet: ReturnType<typeof setTimeout> | undefined;
		/** Whether what is left of the scroll is still a pull's, though that has been let go of. */
		let pulledLast = false;
		const momentum = new Coasting();
		const letGo = () => {
			clearTimeout(quiet);
			const pulled = scroll === 'pulling';
			scroll = 'over';
			if (pulled) on.end(true);
		};
		const wheel = (event: WheelEvent) => {
			if (event.ctrlKey || event.defaultPrevented || !event.deltaY || !on.withMouse()) return;
			const by = -event.deltaY;
			const begins = event.timeStamp - last > quietAfter;
			last = event.timeStamp;
			if (begins && scroll !== 'pulling') {
				momentum.reset();
				scroller = on.enabled() && by > 0 && by > Math.abs(event.deltaX) ? scrollerFor(event.target as Element, area) : undefined;
				scroll = scroller ? 'begun' : 'over';
			}
			if (scroll === 'over') {
				// What is left of a pull that has been let go of would move the page.
				if (pulledLast && !begins && by > 0) event.preventDefault();
				else pulledLast = false;
				return;
			}
			event.preventDefault();
			const steps = event.deltaMode !== WheelEvent.DOM_DELTA_PIXEL || Math.abs(by) * wheelGain >= wheelStep;
			scroll = 'pulling';
			pulledLast = true;
			on.start(steps);
			const rest = move(steps ? Math.sign(by) * wheelStep : by * wheelGain);
			clearTimeout(quiet);
			if (by < 0 && rest) {
				// Back to where it was and on down the list, which is the browser's to scroll.
				letGo();
				pulledLast = false;
				return;
			}
			// The fingers have gone, whether or not it was far enough.
			if (momentum.hear(by)) letGo();
			else quiet = setTimeout(letGo, quietAfter);
		};
		area.addEventListener('wheel', wheel, { passive: false });
		return () => {
			clearTimeout(quiet);
			area.removeEventListener('wheel', wheel);
			stopMouse();
			for (const release of held.values()) release();
			area.removeEventListener('dragstart', carried);
			area.removeEventListener('touchstart', down);
			area.removeEventListener('touchmove', moved);
			area.removeEventListener('touchend', up);
			area.removeEventListener('touchcancel', up);
		};
	};
