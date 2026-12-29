import type { Attachment } from 'svelte/attachments';
import { DetentTicker } from '../../interaction/detents.ts';
import type { Feedback } from '../../interaction/use-feedback.ts';
import { clamp } from '../../interaction/clamp.ts';
import { compareDates, daysUntil, sameDate } from '../../locale/date-maths.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import { isRtl } from '../selection/track-drag.ts';
import { columns } from './calendar-days.ts';
import { dayDrag } from './day-drag.ts';
import { weeksInView, type WeekScroll } from './week-scroll.svelte.ts';

/** How far past the edge of the week it is in, in weeks, a press goes before the range's end follows. A finger doesn't drag in a straight line. */
const weekSlack = 0.25;
/** The band at the top and the foot of the weeks where a press scrolls them, in weeks, and how fast at the very edge, in weeks a second. */
const edgeZone = 0.5;
const edgeSpeed = 6;

const epoch: LocalDate = { year: 1970, month: 1, day: 1 };

export interface RangeDragOptions {
	weeks: WeekScroll;
	feedback: Feedback;
	disabled: () => boolean;
	range: () => readonly [LocalDate | null, LocalDate | null];
	selectable: (date: LocalDate) => boolean;
	/** The earlier first, and no end until it has left the day it began on. */
	select: (start: LocalDate, end: LocalDate | null) => void;
}

/**
 * A range being drawn over a picker's weeks, from the day it began on, the anchor,
 * to the one under the press now, the head. Each day it crosses is reported, so
 * what is on screen is always the caller's own range.
 */
export class RangeDrag {
	live = $state(false);

	readonly #options: RangeDragOptions;
	readonly #ticker: DetentTicker;
	#anchor: LocalDate | undefined;
	#head: LocalDate | undefined;
	#grabbed = false;
	/** Whether the head has left the day it was picked up on, if only to come back. */
	#moved = false;
	#at: readonly [number, number] = [0, 0];
	#element: HTMLElement | undefined;
	#rtl = false;
	#frame: number | undefined;

	constructor(options: RangeDragOptions) {
		this.#options = options;
		this.#ticker = new DetentTicker({ feedback: options.feedback });
	}

	readonly attach: Attachment<HTMLElement> = (element) => {
		this.#element = element;
		const { disabled, range, selectable } = this.#options;
		return dayDrag({
			dayAt: (x, y) => {
				this.#rtl = isRtl(element);
				return this.#dayAt(x, y);
			},
			accepts: (day) => !disabled() && selectable(day),
			grabs: (day) => {
				const [start, end] = range();
				return !disabled() && !!start && !!end && !sameDate(start, end) && (sameDate(day, start) || sameDate(day, end));
			},
			begin: (day, grabbed, felt, x, y) => this.#begin(day, grabbed, felt, x, y),
			held: () => this.#options.feedback.perform('longPress'),
			move: (x, y) => this.#move(x, y),
			lifted: () => this.#lifted(),
			end: () => this.#end(),
		})(element);
	};

	/** Where a point of the window is in the scroller: a column in reading order, and a row in weeks from the first there is. */
	#cells(x: number, y: number): [number, number] {
		const box = this.#element!.getBoundingClientRect();
		const across = clamp(Math.floor(((x - box.left) / box.width) * columns), 0, columns - 1);
		const down = clamp((y - box.top) / box.height, 0, 0.9999) * weeksInView;
		return [this.#rtl ? columns - 1 - across : across, down + this.#element!.scrollTop / this.#options.weeks.row];
	}
	#dayAt(x: number, y: number): LocalDate | undefined {
		const [column, row] = this.#cells(x, y);
		return this.#options.weeks.daysOf(Math.floor(row))[column];
	}

	#begin(day: LocalDate, grabbed: boolean, felt: boolean, x: number, y: number): void {
		this.#options.weeks.settle();
		if (felt) this.#options.feedback.perform('longPress');
		const [start, end] = this.#options.range();
		this.#anchor = !grabbed ? day : sameDate(day, start) ? end! : start!;
		this.#head = day;
		this.#grabbed = grabbed;
		this.#moved = false;
		this.#at = [x, y];
		this.live = true;
		this.#ticker.reset();
		this.#ticker.at(daysUntil(epoch, day));
		// An end picked up is the range as it was, which nobody has to be told.
		if (!grabbed) this.#report();
	}

	#move(x: number, y: number): void {
		this.#at = [x, y];
		this.#track();
		if (this.#frame === undefined && this.#depth() !== 0) this.#scrolls();
	}

	#track(): void {
		if (!this.#head) return;
		const { weeks, selectable } = this.#options;
		const [column, row] = this.#cells(...this.#at);
		const within = weeks.indexOf(this.#head);
		const near = row > within - weekSlack && row < within + 1 + weekSlack;
		const next = weeks.daysOf(near ? within : Math.floor(row))[column]!;
		if (sameDate(next, this.#head) || !selectable(next)) return;
		this.#head = next;
		this.#moved = true;
		this.#ticker.at(daysUntil(epoch, next));
		this.#report();
	}

	/** How deep the press is in the band at an edge: less than nothing at the top, and 1 at the very foot. */
	#depth(): number {
		const box = this.#element!.getBoundingClientRect();
		const zone = (box.height / weeksInView) * edgeZone;
		const down = this.#at[1] - box.top;
		if (down < zone) return -(1 - clamp(down / zone));
		return down > box.height - zone ? 1 - clamp((box.height - down) / zone) : 0;
	}

	#scrolls(): void {
		let last: number | undefined;
		const frame = (now: number) => {
			const depth = this.live ? this.#depth() : 0;
			if (depth === 0) return (this.#frame = undefined);
			// A page that was away comes back with a long frame behind it.
			if (last !== undefined) this.#options.weeks.nudge((depth * edgeSpeed * Math.min(now - last, 100)) / 1000);
			last = now;
			this.#track();
			this.#frame = requestAnimationFrame(frame);
		};
		this.#frame = requestAnimationFrame(frame);
	}

	/** An end picked up and moved nowhere was only tapped, which starts a new range as it does on any other day. */
	#lifted(): void {
		if (this.#grabbed && !this.#moved && this.#options.selectable(this.#head!)) this.#options.select(this.#head!, null);
	}

	#end(): void {
		if (this.#frame !== undefined) cancelAnimationFrame(this.#frame);
		this.#frame = undefined;
		this.live = false;
		this.#anchor = this.#head = undefined;
		this.#options.weeks.rest();
	}

	#report(): void {
		const [anchor, head] = [this.#anchor!, this.#head!];
		const from = compareDates(head, anchor);
		if (from === 0) this.#options.select(anchor, this.#grabbed ? anchor : null);
		else if (from < 0) this.#options.select(head, anchor);
		else this.#options.select(anchor, head);
	}
}
