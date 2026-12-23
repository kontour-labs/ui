import type { Attachment } from 'svelte/attachments';
import type { Point } from '../../dragdrop/drag-maths.ts';
import { pickUps } from '../../dragdrop/pick-up.ts';
import { ScrollRegion } from '../../dragdrop/scroll-region.ts';
import { DetentTicker, HoldFeedback } from '../../interaction/detents.ts';
import { drags, dragSlop } from '../selection/drag.ts';
import { isRtl } from '../selection/track-drag.ts';
import { Velocity } from '../selection/velocity.ts';
import { drawnOn, goesByDays, hasEdges, type CalendarScope, type Drawn } from './calendar-scope.svelte.ts';
import { dayAt, onDays, placeOfDay } from './day-places.ts';
import { inDays } from './periods.ts';
import { floorTo, minutesPerDay, momentOf } from './wall-time.ts';

/** How long a new event is where nothing has been drawn out: an hour. */
export const newEventLength = 60;
/** Empty time pressed is the quarter of an hour it is in. */
const pressStep = 15;
/** How far beside a short event a held finger still means it. */
const nearReach = 12;
/** How far outside an edge a finger takes it, and how far inside. */
const handleReach = 16;
const handleZone = 20;
/** How near either side of the days a carry waits to turn the page, and for how long, in milliseconds. */
const dwellZone = 24;
const dwellTime = 700;

/** One or both of an event's edges, under a finger or a mouse. */
interface Handle {
	readonly drawn: Drawn;
	readonly box: DOMRect;
	/** Whether the edges are its ends, and not its top and its foot. */
	readonly across: boolean;
	/** Where each is along that way, where there is one to take. */
	readonly start: number | undefined;
	readonly end: number | undefined;
}

const at = ({ clientX: x, clientY: y }: MouseEvent): Point => ({ x, y });
export const pointAnchor = ({ x, y }: Point): DOMRect => new DOMRect(x, y, 0, 0);
const chipOf = (target: EventTarget | null): HTMLElement | undefined => (target instanceof Element ? (target.closest<HTMLElement>('[data-event]') ?? undefined) : undefined);
const drawnBy = (chip: Element | undefined): Drawn | undefined => chip && drawnOn.get(chip);

/** Which of an event's edges are taken by a press, as Compose's `claimHandle` decides it. */
function handleAt(chip: HTMLElement, drawn: Drawn, { x, y }: Point): Handle | undefined {
	const box = chip.getBoundingClientRect();
	const across = goesByDays(drawn);
	const [reachX, reachY] = [across ? handleReach : 0, handleReach];
	if (x < box.left - reachX || x > box.right + reachX || y < box.top - reachY || y > box.bottom + reachY) return undefined;
	const [low, high, along] = across ? [box.left, box.right, x] : [box.top, box.bottom, y];
	const edge = (name: string) => {
		const handle = chip.querySelector(`[data-edge="${name}"]`)?.getBoundingClientRect();
		if (!handle) return undefined;
		const middle = across ? handle.left + handle.width / 2 : handle.top + handle.height / 2;
		return Math.abs(middle - low) < Math.abs(middle - high) ? low : high;
	};
	const [start, end] = [edge('start'), edge('end')];
	const near = (place: number | undefined) => place !== undefined && Math.abs(along - place) <= handleZone;
	if (start === undefined && end === undefined) return undefined;
	if (high - low < handleZone * 2) return { drawn, box, across, start, end };
	if (near(start)) return { drawn, box, across, start, end: undefined };
	return near(end) ? { drawn, box, across, start: undefined, end } : undefined;
}

/**
 * Hears events being taken up, carried and put down, on whatever they are drawn
 * in: the calendar's body, or a day's list open over it.
 */
export function takesUpEvents(scope: CalendarScope): Attachment<HTMLElement> {
	const { edit, given } = scope;
	const hold = new HoldFeedback({ feedback: scope.feedback });
	const pages = new DetentTicker({ intent: 'dragThreshold', feedback: scope.feedback });
	return (element) => {
		let pressed: { by: 'touch' | 'mouse'; point: Point; drawn?: Drawn; chip?: HTMLElement; handle?: Handle; dismisses: boolean } | undefined;
		let handle: Handle | undefined;
		let frame: number | undefined;
		let turned = 0;

		const active = () => [...element.querySelectorAll<HTMLElement>('[data-event]')].filter((it) => drawnBy(it)?.at.event.id === scope.active && !it.closest('[inert]'));

		const down = (event: PointerEvent) => {
			const by = event.pointerType === 'mouse' ? 'mouse' : 'touch';
			const point = at(event);
			const chip = chipOf(event.target);
			const drawn = drawnBy(chip);
			let taken: Handle | undefined;
			let dismisses = false;
			if (by === 'mouse') {
				const edge = event.target instanceof Element ? event.target.closest<HTMLElement>('[data-edge]') : null;
				if (chip && drawn && edge) {
					const box = chip.getBoundingClientRect();
					const across = goesByDays(drawn);
					const place = edge.getBoundingClientRect();
					const near = across ? (place.left + place.right < box.left + box.right ? box.left : box.right) : edge.dataset['edge'] === 'start' ? box.top : box.bottom;
					taken = { drawn, box, across, start: edge.dataset['edge'] === 'start' ? near : undefined, end: edge.dataset['edge'] === 'end' ? near : undefined };
				}
			}
			if (scope.active !== undefined) {
				for (const it of active()) taken ??= by === 'touch' ? handleAt(it, drawnBy(it)!, point) : undefined;
				// Anywhere but on it, a press has the handles away, and does nothing else.
				if (!taken && drawn?.at.event.id !== scope.active) {
					scope.active = undefined;
					dismisses = true;
				}
			}
			pressed = { by, point, drawn, chip, handle: taken, dismisses };
		};

		/** Whether empty space is a day of its own, and not an hour of one. */
		const boxed = () => scope.state.view === 'month' || (inDays(scope.state.view) && given.daysStyle === 'condensed');
		const onEmpty = (point: Point) => !!scope.root && (onDays(scope.root, 'hours', point) || (boxed() && onDays(scope.root, 'days', point)));

		/** The event nearest a held finger, for one that is beside a line half as tall as it is. */
		const beside = ({ x, y }: Point): { drawn: Drawn; chip: HTMLElement } | undefined => {
			let best: { drawn: Drawn; chip: HTMLElement } | undefined;
			let least = nearReach;
			for (const chip of element.querySelectorAll<HTMLElement>('[data-event]')) {
				const box = chip.getBoundingClientRect();
				const away = Math.max(box.left - x, 0, x - box.right) + Math.max(box.top - y, 0, y - box.bottom);
				const drawn = drawnBy(chip);
				if (away > least || !drawn || !scope.movable(drawn.at.event) || chip.closest('[inert]')) continue;
				[best, least] = [{ drawn, chip }, away];
			}
			return best;
		};

		const takes = (): boolean => {
			if (!pressed || given.disabled || pressed.dismisses || (edit.live && edit.pointer)) return false;
			const { by, drawn, point } = pressed;
			if (pressed.handle) return true;
			if (drawn) return (!drawn.stays && scope.movable(drawn.at.event)) || (by === 'touch' && scope.offersMenu(drawn.at.event, hasEdges(drawn), 'touch'));
			if (element !== scope.root || !onEmpty(point)) return false;
			return by === 'mouse' ? scope.creates : scope.creates || scope.offersEmptyMenu || !!given.onEventMove;
		};

		const takeUp = (drawn: Drawn, chip: HTMLElement, from: Point, held: boolean): boolean => {
			const byDays = goesByDays(drawn);
			if (drawn.stays || !scope.movable(drawn.at.event)) {
				if (!held) return false;
				scope.feedback.perform('longPress');
				scope.openMenu(drawn, 'touch', pointAnchor(from));
				return false;
			}
			const top = drawn.listedOn === undefined ? chip.getBoundingClientRect().top : undefined;
			if (!(byDays ? edit.moveByDays(drawn.at, from, top, drawn.listedOn) : edit.move(drawn.at, from))) return false;
			edit.take(pressed!.by, from, held);
			if (held) {
				scope.feedback.perform('longPress');
				scope.openMenu(drawn, 'touch', pointAnchor(from));
			}
			return true;
		};

		const beginResize = ({ drawn, across, start, end, box }: Handle, from: Point, atStart: boolean) => {
			const place = (atStart ? start : end)!;
			const by = across ? { x: from.x - place, y: 0 } : { x: 0, y: from.y - place };
			edit.resize(drawn.at, atStart, from, across, by, box.top);
			edit.take(pressed!.by, from, false);
			follows();
		};

		const pickedUp = (from: Point, held: boolean) => {
			if (!pressed) return;
			scope.menu = undefined;
			if (pressed.handle) {
				// Both edges of a short one: which is up to the way the finger sets off.
				handle = pressed.handle;
				if (handle.start === undefined || handle.end === undefined) {
					beginResize(handle, from, handle.start !== undefined);
					handle = undefined;
				}
				return;
			}
			const near = pressed.drawn ? { drawn: pressed.drawn, chip: pressed.chip! } : held ? beside(from) : undefined;
			if (near) {
				if (takeUp(near.drawn, near.chip, from, held)) follows();
				return;
			}
			if (!scope.creates && !scope.offersEmptyMenu) return;
			if (!(boxed() ? edit.createDays(from) : edit.create(from, held ? newEventLength : undefined))) return;
			if (scope.creates) edit.take(pressed.by, from, held);
			if (held) {
				scope.feedback.perform('longPress');
				scope.openMenu(undefined, 'touch', pointAnchor(from));
			}
			if (scope.creates) follows();
		};

		const carried = (point: Point) => {
			if (handle) {
				const { across, start, end } = handle;
				const along = across ? point.x - pressed!.point.x : point.y - pressed!.point.y;
				if (!along) return;
				beginResize(handle, pressed!.point, start! <= end! ? along < 0 : along > 0);
				handle = undefined;
			}
			if (edit.pointer && edit.carry(point) && scope.menu) scope.menu = undefined;
		};

		// What happens while the pointer rests: the hours or the weeks scroll under it
		// at their edges, and at either side of the days a page turns.
		const follows = () => {
			const region = element.ownerDocument && scope.root ? scope.root.querySelector<HTMLElement>('[data-scrolls]') : null;
			const scrolls = region ? new ScrollRegion(region, () => 'vertical') : undefined;
			let last: number | undefined;
			let since: number | undefined;
			let landing = false;
			turned = 0;
			pages.reset();
			pages.at(0);
			const rest = () => {
				if (since !== undefined) hold.stop();
				since = undefined;
				if (scope.dwell.side) scope.dwell = { side: 0, progress: 0 };
			};
			const step = (now: number) => {
				const { point, pointer } = edit;
				if (!edit.live || !pointer) {
					rest();
					frame = undefined;
					return;
				}
				frame = requestAnimationFrame(step);
				const passed = last === undefined ? 0 : Math.min(now - last, 50);
				last = now;
				if (!point || !edit.travelled || !scope.root) return;
				// By days in a week there is nothing above or below to go to.
				if (scrolls && (!edit.byDays || boxed()) && scrolls.scroll(point, now, passed)) edit.follow();
				if (landing) {
					// The days are where they are going to be before it finds its own among them.
					if (scope.pager.moving) return;
					landing = false;
					edit.follow();
				}
				if (edit.kind !== 'move' || !inDays(scope.state.view)) return;
				const days = scope.root.querySelector('[data-window]')?.getBoundingClientRect();
				const side = !days ? 0 : point.x < days.left + dwellZone ? -1 : point.x > days.right - dwellZone ? 1 : 0;
				if (!side) return rest();
				if (since === undefined || scope.dwell.side !== side) {
					since = now;
					hold.start();
				}
				const progress = Math.min((now - since) / dwellTime, 1);
				hold.update(progress);
				scope.dwell = { side, progress };
				if (progress < 1) return;
				rest();
				scope.state.step(isRtl(scope.root) ? -side : side);
				pages.at(++turned);
				landing = true;
			};
			if (frame !== undefined) cancelAnimationFrame(frame);
			frame = requestAnimationFrame(step);
		};

		const undo = pickUps(element, {
			start: () => (pressed?.handle ? 'immediate' : 'auto'),
			takes,
			onPickUp: pickedUp,
			onCarry: carried,
			onEnd: (lifted) => {
				handle = undefined;
				if (!edit.live) return;
				if (lifted) {
					if (edit.pointer) scope.letGo();
				} else {
					scope.menu = undefined;
					edit.cancel();
				}
			},
		});

		// Before anything under it hears of the click.
		const clicked = (event: MouseEvent) => {
			if (!pressed?.dismisses || event.detail === 0) return;
			event.preventDefault();
			event.stopImmediatePropagation();
		};
		const click = (event: MouseEvent) => {
			const chip = chipOf(event.target);
			if (chip) {
				const drawn = drawnBy(chip);
				if (drawn && !given.disabled && !edit.live) given.onEventClick?.(drawn.at.event);
				return;
			}
			if (!given.onTimeClick || given.disabled || !scope.root || (event.target as Element).closest('button, a')) return;
			const minute = minuteUnder(scope.root, at(event));
			if (minute !== undefined) given.onTimeClick(momentOf(floorTo(minute, pressStep)));
		};
		let byKey = -Infinity;
		const keydown = (event: KeyboardEvent) => {
			const drawn = drawnBy(chipOf(event.target));
			if (!drawn || !(event.key === 'ContextMenu' || (event.key === 'F10' && event.shiftKey)) || edit.live) return;
			byKey = performance.now();
			if (scope.openMenu(drawn, drawn.stays ? 'mouse' : 'keyboard', chipOf(event.target)!.getBoundingClientRect())) event.preventDefault();
		};
		const contextmenu = (event: MouseEvent) => {
			// The browser's own, for a key we have just answered.
			if (performance.now() - byKey < 200) return event.preventDefault();
			if (edit.live || (event as PointerEvent).pointerType === 'touch') return;
			const drawn = drawnBy(chipOf(event.target));
			const point = at(event);
			if (drawn) {
				if (scope.openMenu(drawn, 'mouse', pointAnchor(point))) event.preventDefault();
				return;
			}
			if (element !== scope.root || !scope.offersEmptyMenu || !onEmpty(point)) return;
			if (boxed() ? edit.createDays(point) : edit.create(point, newEventLength)) {
				event.preventDefault();
				scope.openMenu(undefined, 'mouse', pointAnchor(point));
			}
		};

		element.addEventListener('pointerdown', down, { capture: true });
		element.addEventListener('click', clicked, { capture: true });
		element.addEventListener('click', click);
		element.addEventListener('keydown', keydown);
		element.addEventListener('contextmenu', contextmenu);
		return () => {
			undo();
			hold.stop();
			if (frame !== undefined) cancelAnimationFrame(frame);
			element.removeEventListener('pointerdown', down, { capture: true });
			element.removeEventListener('click', clicked, { capture: true });
			element.removeEventListener('click', click);
			element.removeEventListener('keydown', keydown);
			element.removeEventListener('contextmenu', contextmenu);
		};
	};
}

/** The minute under a point in the hours, if it is in them. */
function minuteUnder(root: HTMLElement, point: Point): number | undefined {
	if (!onDays(root, 'hours', point)) return undefined;
	const day = dayAt(root, 'hours', point)!;
	const box = placeOfDay(root, 'hours', day)!;
	return day * minutesPerDay + Math.min(Math.max(Math.floor(((point.y - box.top) / box.height) * minutesPerDay), 0), minutesPerDay - 1);
}

/** A swipe along the days, by a finger, or by a mouse on what a drag wouldn't take up, and a trackpad's. */
export function swipesDays(scope: CalendarScope): Attachment<HTMLElement> {
	const { pager, edit, given } = scope;
	/** How long after the last of a trackpad's movement it has been let go of, in milliseconds: a swiped row's. */
	const stillFor = 120;
	return (element) => {
		const speed = new Velocity();
		let along = 0;
		const width = () => element.querySelector('[data-window]')?.clientWidth ?? element.clientWidth;
		/** How many days so many pixels are, toward later. */
		const days = (pixels: number) => (-pixels / Math.max(width(), 1)) * pager.days * (isRtl(element) ? -1 : 1);

		const undo = drags(element, {
			accepts: (event) => {
				if (given.disabled || edit.live) return false;
				if (event.pointerType !== 'mouse') return true;
				const target = event.target as Element;
				if (target.closest('[data-edge]')) return false;
				const drawn = drawnBy(chipOf(target));
				return drawn ? !scope.movable(drawn.at.event) : !(scope.creates && target.closest('[data-days="hours"]'));
			},
			claims: (dx, dy) => {
				if (edit.live) return false;
				if (Math.hypot(dx, dy) < dragSlop * 2) return undefined;
				return Math.abs(dx) > Math.abs(dy);
			},
			start: (event) => {
				speed.reset();
				along = 0;
				speed.add(along, event.timeStamp);
				pager.take();
			},
			move: (dx, _, event) => {
				along += dx;
				speed.add(along, event.timeStamp);
				pager.pull(days(dx));
			},
			end: (lifted, event) => (lifted ? pager.release(days(speed.at(event.timeStamp)), width()) : pager.cancel()),
		});

		let still: ReturnType<typeof setTimeout> | undefined;
		/** Once it has turned a page, what is left of the same movement turns no more. */
		let spent = false;
		const wheel = (event: WheelEvent) => {
			if (event.ctrlKey || given.disabled || edit.live || Math.abs(event.deltaX) <= Math.abs(event.deltaY)) return;
			event.preventDefault();
			clearTimeout(still);
			still = setTimeout(() => {
				// A nudge while they were arriving, which isn't to send them back.
				if (!spent && !pager.carried) pager.cancel();
				else if (!spent) pager.release(0, width());
				spent = false;
			}, stillFor);
			if (spent) return;
			if (!pager.held) pager.take();
			pager.pull(days(-event.deltaX));
			if (!pager.carried || Math.abs(pager.place) < pager.days * 0.5) return;
			spent = true;
			pager.release(0, width());
		};
		element.addEventListener('wheel', wheel, { passive: false });
		return () => {
			undo();
			clearTimeout(still);
			element.removeEventListener('wheel', wheel);
			pager.stop();
		};
	};
}
