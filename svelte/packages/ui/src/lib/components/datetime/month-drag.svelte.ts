import type { Attachment } from 'svelte/attachments';
import { clamp } from '../../interaction/clamp.ts';
import { DetentTicker } from '../../interaction/detents.ts';
import type { Feedback } from '../../interaction/use-feedback.ts';
import { compareDates, plusDays, sameDate } from '../../locale/date-maths.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { SpringValue, SpringValues } from '../../theme/spring-value.ts';
import { detentPull } from '../selection/slider.ts';
import { isRtl } from '../selection/track-drag.ts';
import { columns } from './calendar-days.ts';
import { dayDrag } from './day-drag.ts';

export interface MonthDragOptions {
	motion: ThemeMotion;
	feedback: Feedback;
	/** The first of the month, how many blanks are before it, and how many days it has. */
	month: () => { first: LocalDate; blanks: number; days: number; rows: number };
	allowed: () => boolean;
	selectable: (date: LocalDate) => boolean;
	/** From the day it began on to the one it has got to, whichever is first. */
	select: (from: LocalDate, to: LocalDate) => void;
}

/**
 * A range being drawn over one month, whose end leans towards the finger as a
 * slider's thumb does between two steps.
 *
 * The band under it is the grid's own while it is drawn, and not the days', so that
 * across a week it runs to the finger, and into another it flows.
 */
export class MonthDrag {
	/** Until it has settled after being let go. */
	live = $state(false);
	/** The day the leaning end is drawn on, and how far from there it is, in days across and down, by eye. */
	leaning = $state.raw<LocalDate>();
	cap = $state.raw<readonly [number, number]>([0, 0]);

	#anchor = $state.raw<LocalDate>();
	#head = $state.raw<LocalDate>();
	/** Which row the band's end is in, and how far along it, in days. */
	#row = $state(0);
	#along = $state(0);
	/** How far along each row was when the end last went to another, and how much of the way they have come. */
	#from = $state.raw<readonly number[]>();
	#flow = $state(1);

	readonly #options: MonthDragOptions;
	readonly #ticker: DetentTicker;
	#element: HTMLElement | undefined;
	#rtl = false;
	#release = 0;
	readonly #caps = new SpringValues([0, 0], { onframe: () => (this.cap = this.#caps.values as [number, number]) });
	readonly #flowing = new SpringValue(1, { onframe: () => (this.#flow = this.#flowing.value) });
	readonly #homing = new SpringValue(0, { onframe: () => (this.#along = this.#homing.value) });

	constructor(options: MonthDragOptions) {
		this.#options = options;
		this.#ticker = new DetentTicker({ feedback: options.feedback });
	}

	readonly attach: Attachment<HTMLElement> = (element) => {
		this.#element = element;
		const stop = dayDrag({
			dayAt: (x, y) => {
				this.#rtl = isRtl(element);
				const [across, down] = this.#cells(x, y);
				const { blanks, days } = this.#options.month();
				const cell = Math.floor(down) * columns + Math.floor(across);
				return across >= 0 && across < columns && cell >= blanks && cell < blanks + days ? this.#dateOf(cell) : undefined;
			},
			accepts: (day) => this.#options.allowed() && this.#options.selectable(day),
			begin: (day, _, felt, x, y) => this.#begin(day, felt, x, y),
			move: (x, y) => this.#move(x, y),
			end: () => void this.#end(),
		})(element);
		return () => {
			stop?.();
			this.#caps.stop();
			this.#flowing.stop();
			this.#homing.stop();
		};
	};

	/** A point of the window, in days across in reading order, and weeks down. */
	#cells(x: number, y: number): [number, number] {
		const box = this.#element!.getBoundingClientRect();
		const across = ((x - box.left) / box.width) * columns;
		return [this.#rtl ? columns - across : across, ((y - box.top) / box.height) * this.#options.month().rows];
	}
	#dateOf(cell: number): LocalDate {
		const { first, blanks } = this.#options.month();
		return plusDays(first, cell - blanks);
	}
	#cellOf(date: LocalDate): number {
		return this.#options.month().blanks + date.day - 1;
	}

	#begin(day: LocalDate, felt: boolean, x: number, y: number): void {
		if (felt) this.#options.feedback.perform('longPress');
		this.#release++;
		for (const spring of [this.#caps, this.#flowing, this.#homing]) spring.stop();
		this.#anchor = this.#head = day;
		const [across, down] = this.#cells(x, y);
		const cell = this.#cellOf(day);
		this.#row = Math.floor(cell / columns);
		this.#along = clamp(across, 0, columns);
		this.#from = undefined;
		this.#flow = 1;
		this.live = true;
		this.#ticker.reset();
		this.#ticker.at(day.day);
		this.#options.select(day, day);
		// It has come from nowhere, so there is nothing to travel.
		this.#caps.snapTo([0, 0]);
		this.#lean(day, cell, across, down);
	}

	#move(x: number, y: number): void {
		if (!this.#anchor || !this.#head) return;
		const { blanks, days, rows } = this.#options.month();
		const [across, down] = this.#cells(x, y);
		// Off the days it is over the nearest one in its row, or the month's first or last.
		const under = clamp(clamp(Math.floor(down), 0, rows - 1) * columns + clamp(Math.floor(across), 0, columns - 1), blanks, blanks + days - 1);
		const over = this.#dateOf(under);
		const allowed = this.#options.selectable(over);
		// Over one it can't have, it goes as far that way as it may.
		let to = over;
		const back = compareDates(over, this.#anchor) > 0 ? -1 : 1;
		while (!sameDate(to, this.#anchor) && !this.#options.selectable(to)) to = plusDays(to, back);
		const cell = this.#cellOf(to);
		if (!sameDate(to, this.#head)) {
			const was = this.#cellOf(this.#head);
			// It comes in from beside itself, and doesn't fly across the month into another week.
			const aside = ((was % columns) - (cell % columns)) * (this.#rtl ? -1 : 1);
			const above = Math.floor(was / columns) - Math.floor(cell / columns);
			const length = Math.hypot(aside, above) || 1;
			const [capX, capY] = this.#caps.values as [number, number];
			const { velocities } = this.#caps;
			this.#caps.snapTo([capX + aside / length, capY + above / length]);
			this.#caps.velocities = [...velocities];
			this.#head = to;
			this.#ticker.at(to.day);
			this.#options.select(this.#anchor, to);
		}
		const row = Math.floor(cell / columns);
		if (row !== this.#row) {
			this.#from = Array.from({ length: rows }, (_, at) => this.#reach(at));
			this.#row = row;
			this.#flow = 0;
			this.#flowing.snapTo(0);
			void this.#flowing.animateTo(1, this.#options.motion.spring('snappy'));
		}
		this.#along = allowed ? clamp(across, 0, columns) : (cell % columns) + 0.5;
		this.#lean(to, cell, across, down);
	}

	#lean(day: LocalDate, cell: number, across: number, down: number): void {
		const { motion } = this.#options;
		const pull = motion.reduceMotion ? 0 : detentPull;
		const x = clamp(across - (cell % columns) - 0.5, -0.5, 0.5) * (this.#rtl ? -1 : 1);
		const y = clamp(down - Math.floor(cell / columns) - 0.5, -0.5, 0.5);
		this.leaning = day;
		void this.#caps.animateTo([x * pull, y * pull], motion.spring('snappy'));
	}

	/** Both home, the band to the end it has and the end on to its day, before the days have their own picture back. */
	async #end(): Promise<void> {
		const release = ++this.#release;
		const snappy = this.#options.motion.spring('snappy');
		const cell = this.#cellOf(this.#head!);
		this.#homing.snapTo(this.#along);
		await Promise.all([this.#homing.animateTo((cell % columns) + 0.5, snappy), this.#caps.animateTo([0, 0], snappy)]);
		if (release !== this.#release) return;
		this.#flowing.snapTo(1);
		this.live = false;
		this.leaning = this.#anchor = this.#head = undefined;
	}

	/** How far along a row the band's end is: all of one it has gone past, and none of one it hasn't come to. */
	#reach(row: number): number {
		const to = row < this.#row ? columns : row === this.#row ? this.#along : 0;
		const from = this.#flow < 1 ? this.#from?.[row] : undefined;
		return from === undefined ? to : from + (to - from) * this.#flow;
	}

	/** The band over a row, in days from where it begins. Nothing where there is none. */
	band(row: number): readonly [number, number] | undefined {
		if (!this.live || !this.#anchor || !this.#head) return undefined;
		const { blanks, days } = this.#options.month();
		const anchor = this.#cellOf(this.#anchor);
		const anchorRow = Math.floor(anchor / columns);
		const centre = (anchor % columns) + 0.5;
		const turned = compareDates(this.#head, this.#anchor);
		const forward = turned !== 0 ? turned > 0 : this.#row * columns + this.#along >= anchor + 0.5;
		if (forward ? row < anchorRow : row > anchorRow) return undefined;
		const reach = this.#reach(row);
		const from = forward ? (row === anchorRow ? centre : 0) : reach;
		const to = forward ? reach : row === anchorRow ? centre : columns;
		// Only over days, and never into the blanks on either side of the month.
		const start = Math.max(from, clamp(blanks - row * columns, 0, columns));
		const end = Math.min(to, clamp(blanks + days - row * columns, 0, columns));
		return end > start ? [start, end] : undefined;
	}
}
