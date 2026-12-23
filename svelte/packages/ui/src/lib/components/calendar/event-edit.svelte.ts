import type { Point } from '../../dragdrop/drag-maths.ts';
import { clamp } from '../../interaction/clamp.ts';
import { boundaryHysteresis, DetentTicker } from '../../interaction/detents.ts';
import { holdSlop } from '../../interaction/pressable.ts';
import type { Counted } from './calendar-event.ts';
import { dayAt, onDays, placeOfDay, type DayRowKind } from './day-places.ts';
import { barEnd, floorTo, lastDayOf, minutesPerDay, movedStart, onOneDay, resizedEnd, resizedStart, roundTo } from './wall-time.ts';

/** What is being done: an event drawn out on empty time, one carried, or one of its edges. */
export type EditKind = 'create' | 'move' | 'start' | 'end';

/** An edit put down. */
export interface Finished {
	readonly kind: EditKind;
	readonly at: Counted | undefined;
	readonly from: number;
	readonly to: number;
}

/** How far into the next day something carried by days goes before it is on it, as a share of the day. */
const dayHysteresis = 0.15;

/**
 * The one edit a calendar can have in hand, and where it would be put down now.
 *
 * It isn't the library's drag and drop: a drop there says what landed and not
 * where in a day, and carries a picture that follows the pointer anywhere, where an
 * event goes from one step of time to the next. The pick-up and the detents are
 * the same ones, so that it feels the same.
 */
export class EventEdit {
	kind = $state<EditKind>();
	/** The event, or none for a new one. */
	at = $state.raw<Counted>();
	from = $state(0);
	to = $state(0);
	/** Whether it moves by whole days: a bar, and anything in a month. */
	byDays = $state(false);
	/** How far the pointer is from where it would be put, in pixels, and half a step at most. */
	lean = $state.raw<Point>({ x: 0, y: 0 });
	/** What leans: its top, its bottom, or for 0 all of it. */
	leanOn = $state<-1 | 0 | 1>(0);
	/** What carries it, or nothing, for the keyboard and for a new event waiting under its menu. */
	pointer = $state<'touch' | 'mouse'>();
	/** Where the pointer is, in the window. */
	point = $state.raw<Point>();
	/** Whether it was taken up by a finger held still, and whether that has gone anywhere since. */
	byHold = false;
	travelled = false;
	/** How far down its day a bar was taken up from, which says the line its copy keeps to. */
	grabbedAt = $state<number>();

	readonly #root: () => HTMLElement | undefined;
	readonly #step: () => number;
	readonly #steps = new DetentTicker({ intent: 'snap' });
	/** Where it was taken hold of: in the window, in minutes after its start, and in its day. */
	#takenAt: Point = { x: 0, y: 0 };
	#grab = 0;
	#inDay: Point = { x: 0, y: 0 };
	/** The day taken hold of, and the one it was last over. */
	#grabDay = 0;
	#overDay = 0;
	/** For a new event: the step it was begun on. */
	#anchor = 0;
	/** The step it is on, which it leaves a little late. */
	#held: number | undefined;
	/** How far from its edge a handle was taken. */
	#fromEdge: Point = { x: 0, y: 0 };

	constructor(root: () => HTMLElement | undefined, step: () => number) {
		this.#root = root;
		this.#step = step;
	}

	get live(): boolean {
		return this.kind !== undefined;
	}

	get #days(): DayRowKind {
		return this.byDays ? 'days' : 'hours';
	}
	#dayAt(point: Point, kind = this.#days): number | undefined {
		const root = this.#root();
		return root && dayAt(root, kind, point);
	}
	#box(day: number, kind = this.#days): DOMRect | undefined {
		const root = this.#root();
		return root && placeOfDay(root, kind, day);
	}
	/** The minute a pointer is at, on the day it is over or on one that it is held to. */
	#minuteAt(point: Point, on?: number): { day: number; minute: number; box: DOMRect } | undefined {
		const day = on ?? this.#dayAt(point, 'hours');
		const box = day === undefined ? undefined : this.#box(day, 'hours');
		if (day === undefined || !box) return undefined;
		return { day, box, minute: day * minutesPerDay + Math.trunc(((point.y - box.top) / box.height) * minutesPerDay) };
	}

	/** Takes an event up in the hours, where the pointer has hold of it. */
	move(at: Counted, point: Point): boolean {
		const here = this.#minuteAt(point);
		if (!here) return false;
		this.#grab = here.minute - at.from;
		this.#inDay = { x: point.x - here.box.left, y: 0 };
		this.#begin('move', at, at.from, at.to, false, point);
		return true;
	}

	/** Takes one up by whole days, from the day under the pointer, or from `day`, whose list it is in. */
	moveByDays(at: Counted, point: Point, top?: number, day = this.#dayAt(point, 'days')): boolean {
		const box = day === undefined ? undefined : this.#box(day, 'days');
		if (day === undefined) return false;
		this.#grabDay = this.#overDay = day;
		this.#inDay = box ? (top === undefined ? { x: box.width / 2, y: box.height / 2 } : { x: point.x - box.left, y: point.y - box.top }) : { x: 0, y: 0 };
		this.grabbedAt = box && top !== undefined ? top - box.top : undefined;
		this.#begin('move', at, at.from, at.to, true, point);
		return true;
	}

	/** Takes one up from the keyboard. */
	hold(at: Counted, byDays: boolean): void {
		this.grabbedAt = undefined;
		this.#begin('move', at, at.from, at.to, byDays);
	}

	/** Takes hold of one of its edges, so far from it. */
	resize(at: Counted, atStart: boolean, point: Point, byDays: boolean, fromEdge: Point, top?: number): void {
		this.#fromEdge = fromEdge;
		if (byDays) {
			const day = atStart ? at.first : at.last;
			const box = this.#box(day, 'days');
			this.#grabDay = this.#overDay = day;
			this.#inDay = box ? { x: point.x - box.left, y: point.y - box.top } : { x: 0, y: 0 };
			this.grabbedAt = box && top !== undefined ? top - box.top : undefined;
		}
		this.#begin(atStart ? 'start' : 'end', at, at.from, at.to, byDays, point);
	}

	/** Begins a new event at the step under the pointer, `length` minutes long until it is drawn out. */
	create(point: Point, length = this.#step()): boolean {
		const here = this.#minuteAt(point);
		if (!here) return false;
		const step = this.#step();
		const midnight = here.day * minutesPerDay;
		this.#grabDay = here.day;
		this.#anchor = clamp(floorTo(here.minute, step), midnight, midnight + minutesPerDay - step);
		this.#begin('create', undefined, this.#anchor, Math.min(this.#anchor + Math.max(length, step), midnight + minutesPerDay), false, point);
		return true;
	}

	/** Begins a new day, or days. */
	createDays(point: Point): boolean {
		const day = this.#dayAt(point, 'days');
		if (day === undefined) return false;
		this.#grabDay = this.#overDay = day;
		this.grabbedAt = undefined;
		this.#begin('create', undefined, day * minutesPerDay, (day + 1) * minutesPerDay, true, point);
		return true;
	}

	#begin(kind: EditKind, at: Counted | undefined, from: number, to: number, byDays: boolean, point?: Point): void {
		this.lean = { x: 0, y: 0 };
		this.leanOn = 0;
		this.kind = kind;
		this.at = at;
		this.from = from;
		this.to = to;
		this.byDays = byDays;
		this.point = point;
		this.#held = undefined;
		this.#steps.reset();
		this.#steps.at(this.#index(from));
	}

	/** A pointer has it from here on. */
	take(pointer: 'touch' | 'mouse', point: Point, byHold: boolean): void {
		this.pointer = pointer;
		this.byHold = byHold;
		this.travelled = !byHold;
		this.#takenAt = point;
	}

	/** The pointer has moved. Says whether it has gone anywhere: a held finger's wander moves nothing. */
	carry(point: Point): boolean {
		if (!this.travelled) {
			if (Math.hypot(point.x - this.#takenAt.x, point.y - this.#takenAt.y) < holdSlop) return false;
			this.travelled = true;
		}
		this.point = point;
		this.follow();
		return true;
	}

	/** To the nearest step, keeping to the one it is on until it is a little past half way, so that a resting finger can't flick it to and fro. */
	#rounded(minutes: number, perMinute: number): number {
		const step = this.#step();
		const give = perMinute > 0 ? Math.trunc(boundaryHysteresis / perMinute) : 0;
		const stays = this.#held !== undefined && Math.abs(minutes - this.#held) <= Math.floor(step / 2) + give;
		return (this.#held = stays ? this.#held! : roundTo(minutes, step));
	}

	/** Puts it where the pointer is, again after the days under it have moved. */
	follow(): void {
		const point = this.point;
		if (!point || !this.kind) return;
		const at = this.at;
		const step = this.#step();
		if (this.byDays) return this.#followDays(point);

		const here = this.kind === 'move' ? this.#minuteAt(point) : this.#minuteAt({ x: point.x - this.#fromEdge.x, y: point.y - this.#fromEdge.y }, at ? (this.kind === 'start' ? at.first : at.last) : this.#grabDay);
		if (!here) return;
		const { box, day } = here;
		const midnight = day * minutesPerDay;
		const perMinute = box.height / minutesPerDay;
		const half = (step * perMinute) / 2;
		const leans = (minutes: number) => clamp(minutes * perMinute, -half, half);
		const inDay = clamp(here.minute, midnight, midnight + minutesPerDay);

		if (this.kind === 'move') {
			const length = at!.to - at!.from;
			const raw = here.minute - this.#grab;
			const from = movedStart(this.#rounded(raw, perMinute), length, midnight, onOneDay(at!.from, at!.to), step);
			this.leanOn = 0;
			this.lean = { x: clamp(point.x - box.left - this.#inDay.x, -box.width / 2, box.width / 2), y: leans(raw - from) };
			this.#propose(from, from + length);
		} else if (this.kind === 'end') {
			const to = resizedEnd(at!.from, at!.to, this.#rounded(inDay, perMinute), step);
			this.leanOn = 1;
			this.lean = { x: 0, y: leans(inDay - to) };
			this.#propose(at!.from, to);
		} else if (this.kind === 'start') {
			const from = resizedStart(at!.from, at!.to, this.#rounded(inDay, perMinute), step);
			this.leanOn = -1;
			this.lean = { x: 0, y: leans(inDay - from) };
			this.#propose(from, at!.to);
		} else {
			const down = inDay >= this.#anchor;
			const from = down ? this.#anchor : floorTo(inDay, step);
			const to = down ? Math.max(roundTo(inDay, step), this.#anchor + step) : this.#anchor + step;
			this.leanOn = down ? 1 : -1;
			this.lean = { x: 0, y: leans(inDay - (down ? to : from)) };
			this.#propose(from, Math.min(to, midnight + minutesPerDay));
		}
	}

	#followDays(point: Point): void {
		const day = this.#settledDay({ x: point.x - this.#fromEdge.x, y: point.y - this.#fromEdge.y });
		if (day === undefined) return;
		const at = this.at;
		const step = this.#step();
		if (this.kind === 'move') {
			const by = (day - this.#grabDay) * minutesPerDay;
			this.leanOn = 0;
			this.lean = this.#dayLean(day, point);
			this.#propose(at!.from + by, at!.to + by);
		} else if (this.kind === 'end') {
			const last = Math.max(day, at!.first);
			this.leanOn = 1;
			this.lean = { x: this.#dayLean(last, point).x, y: 0 };
			this.#propose(at!.from, Math.max(at!.to + (last - at!.last) * minutesPerDay, at!.from + step));
		} else if (this.kind === 'start') {
			const first = Math.min(day, at!.last);
			this.leanOn = -1;
			this.lean = { x: this.#dayLean(first, point).x, y: 0 };
			this.#propose(Math.min(at!.from + (first - at!.first) * minutesPerDay, at!.to - step), at!.to);
		} else {
			this.#propose(Math.min(this.#grabDay, day) * minutesPerDay, (Math.max(this.#grabDay, day) + 1) * minutesPerDay);
		}
	}

	/** How far the pointer is from where it took hold of its day, in the day it is over now. */
	#dayLean(day: number, { x, y }: Point): Point {
		const box = this.#box(day);
		if (!box) return { x: 0, y: 0 };
		return {
			x: clamp(x - box.left - this.#inDay.x, -box.width / 2, box.width / 2),
			y: clamp(y - box.top - this.#inDay.y, -box.height / 2, box.height / 2),
		};
	}

	/** The day it is over, which changes once the pointer is well into the next. */
	#settledDay(point: Point): number | undefined {
		const near = this.#dayAt(point);
		if (near === undefined) return undefined;
		const settle = (day: number) => (this.#overDay = day);
		const root = this.#root();
		const [was, box] = [this.#box(this.#overDay), this.#box(near)];
		if (near === this.#overDay || !root || !was || !box) return settle(near);
		// Only along the way it is next: down for a week on, and across for a day.
		const x = box.left === was.left ? 0 : box.width * dayHysteresis;
		const y = box.top === was.top ? 0 : box.height * dayHysteresis;
		const well = point.x >= box.left + x && point.x <= box.right - x && point.y >= box.top + y && point.y <= box.bottom - y;
		return well || !onDays(root, this.#days, point) ? settle(near) : this.#overDay;
	}

	/** Moves it by keys, all of it. */
	nudge(minutes: number): void {
		if (Math.abs(minutes) >= minutesPerDay) return this.#propose(this.from + minutes, this.to + minutes);
		const at = this.at;
		// By days, or all day, there is no step to move by.
		if (!at || this.byDays || at.event.allDay) return;
		const length = this.to - this.from;
		const from = movedStart(this.from + minutes, length, floorTo(this.from, minutesPerDay), onOneDay(at.from, at.to), this.#step());
		this.#propose(from, from + length);
	}
	/** Or only its end: within its day, or for a bar by whole ones. */
	nudgeEnd(minutes: number, byDays: boolean): void {
		const step = this.#step();
		const to = byDays ? barEnd(this.from, this.to, minutes, this.at?.event.allDay ? minutesPerDay : step) : resizedEnd(this.from, this.to, this.to + minutes, step);
		this.#propose(this.from, to);
	}

	#propose(from: number, to: number): void {
		if (from === this.from && to === this.to) return;
		this.from = from;
		this.to = to;
		// Felt once a step, whichever edge it is.
		this.#steps.at(this.#index(this.kind === 'end' ? to : from));
	}
	#index(minutes: number): number {
		return Math.floor(minutes / (this.byDays ? minutesPerDay : this.#step()));
	}

	/** Puts it down. Nothing, where that is where it was. */
	finish(): Finished | undefined {
		const { kind, at, from, to } = this;
		this.cancel();
		if (!kind || (at && at.from === from && at.to === to)) return undefined;
		return { kind, at, from, to };
	}

	/** Puts it back. */
	cancel(): void {
		this.kind = undefined;
		this.at = undefined;
		this.byDays = false;
		this.pointer = undefined;
		this.point = undefined;
		this.byHold = this.travelled = false;
		this.grabbedAt = undefined;
		this.lean = this.#fromEdge = { x: 0, y: 0 };
		this.#steps.reset();
	}

	/** The days it would be on. */
	get first(): number {
		return Math.floor(this.from / minutesPerDay);
	}
	get last(): number {
		return lastDayOf(this.from, this.to);
	}
}

