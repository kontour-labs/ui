import type { Attachment } from 'svelte/attachments';
import { takesDrags } from '../../nav/tab-swipe.ts';
import { clamp } from '../../interaction/clamp.ts';
import { Coasting } from '../../interaction/coasting.ts';
import { dragSlop, drags } from '../selection/drag.ts';
import { Velocity } from '../selection/velocity.ts';

export interface RowDrag {
	enabled: () => boolean;
	start(): void;
	/** Pixels to the right, since the last. */
	move(by: number): void;
	/** Let go of at this many pixels a second, or taken away by the browser. */
	end(velocity: number, lifted: boolean): void;
}

/** How far a finger goes without turning sideways before the row stops watching for it. */
const watchSlop = 16;
/** How far a fingertip may wander while it holds a row to pick it up. */
const holdWander = 24;

/**
 * A finger, a pen or a mouse going sideways on a row, buttons and all. Up and down
 * is the page's, so the row needs `touch-action: pan-y`: the browser then takes a
 * steep one away with a `pointercancel`, and leaves a level one here.
 *
 * Something round it that is dragged up and down by script, a sheet or a pull to
 * refresh, says so by preventing the touch, and this then leaves it alone. This does
 * the same for them.
 */
export const rowDrag =
	(on: RowDrag): Attachment<HTMLElement> =>
	(element) => {
		const velocity = new Velocity();
		let touch: TouchEvent | undefined;
		let patient = false;
		let gathered = 0;
		let x = 0;

		const stop = drags(element, {
			accepts: (event) => {
				const target = event.target as Element;
				const touched = event.pointerType !== 'mouse';
				touch = undefined;
				// A row that is held to pick it up says so, and the hold comes first.
				patient = touched && element.closest('[data-k-picks-up]') !== null;
				return on.enabled() && event.isPrimary && !takesDrags(target, element, { fields: !touched });
			},
			claims: (dx, dy) => {
				if (touch?.defaultPrevented || element.closest('[data-k-dragging]')) return false;
				const gone = Math.hypot(dx, dy);
				if (gone < (patient ? holdWander : dragSlop)) return undefined;
				gathered = dx;
				if (Math.abs(dx) >= Math.abs(dy)) return true;
				// A thumb lands steeply and flattens out, so not yet rather than never.
				return gone < watchSlop ? undefined : false;
			},
			start: (event) => {
				x = event.clientX;
				velocity.reset();
				velocity.add(x, event.timeStamp);
				on.start();
				on.move(gathered);
			},
			move: (dx, _dy, event) => {
				x += dx;
				velocity.add(x, event.timeStamp);
				if (dx) on.move(dx);
			},
			end: (lifted, event) => on.end(lifted ? velocity.at(event.timeStamp) : 0, lifted),
		});
		const touched = (event: TouchEvent) => {
			touch = event;
			if (element.hasAttribute('data-k-dragging') && event.cancelable) event.preventDefault();
		};
		// The browser would carry off a link, or a picture, and take the pointer with it.
		const carried = (event: DragEvent) => {
			if (on.enabled() && !(event.target as Element).closest?.('[draggable="true"]')) event.preventDefault();
		};
		element.addEventListener('touchmove', touched, { passive: false });
		element.addEventListener('dragstart', carried);
		return () => {
			stop();
			element.removeEventListener('touchmove', touched);
			element.removeEventListener('dragstart', carried);
		};
	};

export interface RowScroll {
	enabled: () => boolean;
	/** Whether a full swipe is under way that nothing takes back. What is left of the scroll is then nobody's. */
	decided: () => boolean;
	/** A gesture begins, whosever it turns out to be. */
	begin(): void;
	/** Pixels to the right, and answers which way the action is that letting go now would run: 1 for the right, -1 for the left, 0 for none. */
	move(by: number): number;
	/** Let go of, or guessed to have been, and then it can be taken back for this many milliseconds. */
	settle(undoable?: number): void;
	/** It was let go of, as it turns out, and there is no more to wait for. */
	sure(): void;
}

/** How far a row goes for one click of a wheel, and the most for an event on its own. */
const scrollStep = 24;
/**
 * And the most for one of a stream, which is a trackpad's: a wheel's clicks are further
 * apart. All of them stopped at the 24 until 2026-12-23, and a flick could go no
 * faster: *"it also feels like you can't flick it fast enough"*.
 */
const flickStep = 72;
const streams = 50;
/** How far it goes for each pixel of a trackpad's, which are quicker than the fingers. */
const trackpadGain = 0.6;
/** How far a scroll goes before its direction is known, and how much more across than down it is to be the row's. */
const scrollSlop = 18;
const sidewaysRatio = 2;
/** How long a scroll is quiet before the row settles, and before the next is another gesture. */
const settleAfter = 120;
const quietAfter = 250;
/**
 * And past the point of no return, where being quiet runs the action. Fingers that
 * have stopped to think send nothing, as fingers that have gone do.
 */
const commitsAfter = 300;
/**
 * One that seems to have been let go of can be taken back for as long as that, or until
 * it is sure. Coasting goes on losing its speed gently, and fingers about to turn round
 * stop within a few frames: so it is sure where it was `fast`, in the row's pixels a
 * millisecond, and this much later has still kept this share of its speed.
 */
const fast = 0.6;
const sureAfter = 120;
const sureAt = 0.6;
/** How far back a scroll goes to undo what its coasting had decided. Fingers slip a little as they lift. */
const undoesAt = 8;

/**
 * A trackpad pushed sideways, or a wheel with Shift held, which is a swipe where
 * there is no finger. It has no end, so it is let go of once it has been quiet or,
 * past the point of no return, once it is only coasting. What comes after that moves
 * nothing, unless it goes the other way: those are fingers, and the swipe is theirs
 * to take back until the tick begins.
 */
export const rowScroll =
	(on: RowScroll): Attachment<HTMLElement> =>
	(element) => {
		let ours: boolean | undefined;
		let [acrossSoFar, downSoFar, last] = [0, 0, -Infinity];
		const momentum = new Coasting();
		/** Which way it was going when it was let go of for coasting, and how far it has been back since. */
		let coasting = 0;
		/** When that was, and how big its last event, for one that could be sure of it. */
		let letGoAt: { time: number; size: number } | undefined;
		let back = 0;
		let settledQuietly = false;
		let committed = false;
		let waiting: ReturnType<typeof setTimeout> | undefined;

		const settleWhenQuiet = (after: number) => {
			clearTimeout(waiting);
			waiting = setTimeout(() => {
				waiting = undefined;
				settledQuietly = true;
				on.settle();
			}, after);
		};
		const wheel = (event: WheelEvent) => {
			if (event.ctrlKey || event.defaultPrevented) return;
			const { deltaX: across, deltaY: down } = event;
			if (!across && !down) return;
			const notches = event.deltaMode !== WheelEvent.DOM_DELTA_PIXEL;
			const since = event.timeStamp - last;
			const quiet = since > quietAfter;
			last = event.timeStamp;
			if (on.decided()) {
				clearTimeout(waiting);
				waiting = undefined;
				// All of it until the next quiet spell, or the rest would move the row on its way home.
				[coasting, back] = [1, -Infinity];
				if (Math.abs(across) >= Math.abs(down)) event.preventDefault();
				return;
			}
			const letGo = coasting !== 0 && !quiet;
			if (letGo) {
				if (Math.abs(across) >= Math.abs(down)) event.preventDefault();
				back = Math.max(back === -Infinity ? back : 0, back - across * coasting * (notches ? undoesAt : 1));
				if (letGoAt && back === 0 && event.timeStamp - letGoAt.time >= sureAfter) {
					if (Math.abs(across) >= letGoAt.size * sureAt) on.sure();
					letGoAt = undefined;
				}
				if (back < undoesAt) return;
				// Too late: it is at the edge. The rest of this isn't for the row on its way home either.
				if (!on.enabled()) return void (back = -Infinity);
			}
			coasting = back = 0;
			if (!on.enabled()) return;
			// Taken back, it is the same swipe. So is one that stopped past the point of no return, and hasn't been let go of.
			if (!letGo && ((quiet && waiting === undefined) || settledQuietly)) {
				momentum.reset();
				ours = undefined;
				acrossSoFar = downSoFar = 0;
				on.begin();
			}
			settledQuietly = false;
			if (ours === undefined) {
				// Something in the row that scrolls sideways has the whole of it.
				if (takesDrags(event.target as Element, element, { fields: false })) ours = false;
				acrossSoFar += across;
				downSoFar += down;
				const sideways = Math.abs(acrossSoFar) >= Math.abs(downSoFar) * sidewaysRatio;
				if (ours === undefined && (notches || Math.hypot(acrossSoFar, downSoFar) >= scrollSlop)) ours = sideways;
				// Before it is known, too: a browser asks only once whether a scroll is its own,
				// and one going sideways with nothing to scroll is its way back a page.
				if (ours === undefined && sideways) event.preventDefault();
			}
			if (!ours) return;
			event.preventDefault();
			const by = notches ? across * scrollStep : across * trackpadGain;
			const most = !notches && since < streams ? flickStep : scrollStep;
			const way = across && on.move(-clamp(by, -most, most));
			const runs = way !== 0;
			// Heard from the start, so that a flick is known for one as it passes the point.
			const lifted = across !== 0 && momentum.hear(across);
			// On its way back it is only slowing down. Taken for let go of there, it went to the
			// edge after all, and the fingers still bringing it back moved nothing.
			if (runs && lifted && Math.sign(-across) === way) {
				clearTimeout(waiting);
				waiting = undefined;
				coasting = Math.sign(across);
				momentum.reset();
				letGoAt = Math.abs(by) / Math.max(since, 1) >= fast ? { time: last, size: Math.abs(across) } : undefined;
				on.settle(commitsAfter);
				return;
			}
			committed = across ? runs : committed;
			settleWhenQuiet(committed ? commitsAfter : settleAfter);
		};
		element.addEventListener('wheel', wheel, { passive: false });
		return () => {
			clearTimeout(waiting);
			element.removeEventListener('wheel', wheel);
		};
	};
