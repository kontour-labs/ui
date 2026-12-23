import { tick } from 'svelte';
import { clamp } from '../../interaction/clamp.ts';
import { dayOfWeek, daysUntil, plusDays } from '../../locale/date-maths.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import type { DateTimeConventions } from '../../locale/conventions.ts';
import { SpringValue } from '../../theme/spring-value.ts';
import { columns } from './calendar-days.ts';
import type { CalendarNavigationState } from './calendar-navigation.svelte.ts';

/** Six, which every month fits. */
export const weeksInView = 6;
/** Rows kept drawn past each edge, for a scroll the browser shows before it says so. */
const beyond = 6;
/** Further than this, in weeks, a month slides in over one screen and isn't scrolled through. */
const farWeeks = 26;
/** How much more of the screen another month needs to take the header over, in days: half a week. */
const hysteresis = 3.5;

const slide = { dampingRatio: 1, stiffness: 1500 };

/** The rows from `edge` on, or before it, standing in for others `by` weeks away, while a far month slides in. */
interface Bridge {
	edge: number;
	by: number;
	forward: boolean;
}

export interface Week {
	/** Where it is drawn, in weeks from the first there is. */
	at: number;
	/** Which it is. */
	week: number;
	days: readonly LocalDate[];
}

/**
 * Where a picker's weeks are scrolled to, and which week is which row.
 *
 * A native scroller as long as all three centuries of them, from the week with
 * 1 January 1900 in it to the end of 2199: a birthday and a booking both. Only the
 * rows near the screen are there, each where it belongs, so what is above it can
 * come and go and nothing moves.
 */
export class WeekScroll {
	readonly #conventions: DateTimeConventions;
	readonly #origin: LocalDate;
	readonly count: number;
	readonly #navigation: () => CalendarNavigationState;
	readonly #weeks = new Map<number, readonly LocalDate[]>();

	#element: HTMLElement | undefined;
	/** A week's height, in pixels. */
	row = 0;
	/** The first week on screen, or some of it. */
	first = $state(0);
	/** Whether the scroller is as long as it should be. The server draws the month it opens on, and nothing round it. */
	live = $state(false);
	/** The week that is at the top before then. */
	readonly opening: number;
	#bridge = $state.raw<Bridge>();
	/** The month the header was last given, by either of them, which mustn't come back round. */
	#heard: LocalDate;
	/** Where a movement of its own is going. */
	#going: number | undefined;
	#nudged: number | undefined;
	readonly #spring = new SpringValue(0, { threshold: 0.5, onframe: () => this.#put(this.#spring.value) });

	constructor(conventions: DateTimeConventions, navigation: () => CalendarNavigationState) {
		this.#conventions = conventions;
		this.#navigation = navigation;
		this.#origin = this.#startOf({ year: 1900, month: 1, day: 1 });
		this.count = this.#weekOf({ year: 2199, month: 12, day: 31 }) + 1;
		this.#heard = navigation().visibleMonth;
		this.opening = this.first = this.#top(this.indexOf(this.#heard));
	}

	#startOf(date: LocalDate): LocalDate {
		return plusDays(date, -this.#conventions.columnOf(dayOfWeek(date)));
	}
	#weekOf(date: LocalDate): number {
		return Math.floor(daysUntil(this.#origin, date) / columns);
	}
	/** The furthest down a week can be brought to the top. */
	#top(week: number): number {
		return clamp(week, 0, this.count - weeksInView);
	}

	/** Which week a date is in. */
	indexOf(date: LocalDate): number {
		return clamp(this.#weekOf(date), 0, this.count - 1);
	}
	has(date: LocalDate): boolean {
		const week = this.#weekOf(date);
		return week >= 0 && week < this.count;
	}
	/** Its days: the same ones each time, so that a row that hasn't changed isn't drawn again. */
	daysOf(week: number): readonly LocalDate[] {
		let days = this.#weeks.get(week);
		if (!days) this.#weeks.set(week, (days = Array.from({ length: columns }, (_, column) => plusDays(this.#origin, week * columns + column))));
		return days;
	}
	#real(at: number): number {
		const bridge = this.#bridge;
		return bridge && (bridge.forward ? at >= bridge.edge : at < bridge.edge) ? at + bridge.by : at;
	}

	/** The weeks to draw, and `also`, the one with the focus in it, which would lose it if it went. */
	drawn(also: LocalDate | undefined): Week[] {
		const past = this.live ? beyond : 0;
		const from = Math.max(0, this.first - past);
		const to = Math.min(this.count, this.first + weeksInView + past + (this.live ? 1 : 0));
		const weeks: Week[] = [];
		for (let at = from; at < to; at++) {
			const week = this.#real(at);
			if (week >= 0 && week < this.count) weeks.push({ at, week, days: this.daysOf(week) });
		}
		const kept = also && this.indexOf(also);
		if (kept !== undefined && !weeks.some((it) => it.week === kept)) weeks.push({ at: kept, week: kept, days: this.daysOf(kept) });
		return weeks;
	}

	/** The days on screen, the first row whole or not. */
	get inView(): LocalDate[] {
		return Array.from({ length: weeksInView }, (_, at) => this.daysOf(clamp(this.#real(this.first + at), 0, this.count - 1))).flat();
	}

	/** Where the scroller is, in weeks. */
	get #place(): number {
		return this.#element && this.row ? this.#element.scrollTop / this.row : this.first;
	}

	/** Takes hold of the scroller, and keeps its place as a week's height changes with the calendar's width or the size of the type. */
	attach(element: HTMLElement): () => void {
		this.#element = element;
		const measure = () => {
			const row = parseFloat(getComputedStyle(element).height) / weeksInView;
			if (!row || row === this.row) return;
			const place = this.row ? (this.#going ?? this.#place) : this.first;
			this.row = row;
			this.#halt();
			element.scrollTop = place * row;
		};
		this.live = true;
		const watching = new ResizeObserver(measure);
		// As long as it is going to be, before it is put anywhere in it, and that before anything of it is seen.
		void tick().then(() => {
			if (this.#element !== element) return;
			measure();
			watching.observe(element);
		});
		const scrolled = () => {
			if (this.row) this.#seen(this.#place);
		};
		// A finger put down on a movement has it over with.
		const touched = () => this.settle();
		element.addEventListener('scroll', scrolled, { passive: true });
		element.addEventListener('touchstart', touched, { passive: true });
		return () => {
			watching.disconnect();
			this.#spring.stop();
			element.removeEventListener('scroll', scrolled);
			element.removeEventListener('touchstart', touched);
			this.#element = undefined;
		};
	}

	#put(pixels: number): void {
		if (!this.#element || this.#going === undefined) return;
		this.#element.scrollTop = pixels;
		this.#seen(pixels / this.row);
	}

	#seen(place: number): void {
		// A hair short of a week, as a browser may round it, is the week.
		const first = this.#top(Math.floor(place + 0.01));
		if (first !== this.first) this.first = first;
		if (this.#going === undefined) this.#hear(place);
	}

	/** Gives the header the month that most of the days on screen are in, unless the one it has is nearly as much. */
	#hear(place: number): void {
		const navigation = this.#navigation();
		const shares = new Map<number, { month: LocalDate; days: number }>();
		for (let week = Math.max(0, Math.floor(place)); week < Math.min(this.count, place + weeksInView); week++) {
			const shown = Math.min(week + 1, place + weeksInView) - Math.max(week, place);
			for (const { year, month } of this.daysOf(week)) {
				const key = year * 12 + month;
				const share = shares.get(key) ?? { month: { year, month, day: 1 }, days: 0 };
				share.days += shown;
				shares.set(key, share);
			}
		}
		const { year, month } = navigation.visibleMonth;
		const now = shares.get(year * 12 + month)?.days ?? 0;
		let most = { month: navigation.visibleMonth, days: now };
		for (const share of shares.values()) if (share.days > most.days) most = share;
		if (most.month === navigation.visibleMonth || most.days - now < hysteresis) return;
		navigation.jumpTo(most.month);
		this.#heard = navigation.visibleMonth;
	}

	/**
	 * Goes to a month the header has been given by someone else, with its first week
	 * at the top. The one it has already too, which is a new object when it is asked
	 * for: today may have been scrolled off with its month still in the header.
	 */
	follow(month: LocalDate, cuts: boolean): void {
		if (month === this.#heard) return;
		this.#heard = month;
		void this.go(this.indexOf(month), cuts);
	}

	/** Brings a day's week on screen, by as little as does it. */
	reveal(date: LocalDate, cuts: boolean): void {
		const week = this.indexOf(date);
		const place = this.#going ?? this.#place;
		if (week < place - 0.01) void this.go(week, cuts);
		else if (week > place + weeksInView - 0.99) void this.go(week - weeksInView + 1, cuts);
	}

	/**
	 * Scrolls to a week. One that is far off slides in over a single screen, the
	 * weeks just past the edge standing in for it, so that today is as quick to
	 * reach from years away as from next month.
	 */
	async go(week: number, cuts: boolean): Promise<void> {
		const element = this.#element;
		const target = this.#top(week);
		if (!element || !this.row) return;
		// One already sliding a long way has got there.
		if (this.#bridge) this.settle();
		const from = this.#place;
		if (Math.abs(from - target) < 0.01 && this.#going === undefined) return;
		if (cuts) return this.#arrive(target);

		if (!this.#spring.running) this.#spring.snapTo(element.scrollTop);
		this.#going = target;
		this.#hold(element);
		let landing = target;
		const top = Math.floor(from + 0.01);
		if (Math.abs(target - top) > farWeeks) {
			const forward = target > top;
			landing = forward ? top + weeksInView + 1 : top - weeksInView;
			this.#bridge = { edge: forward ? landing : top, by: target - landing, forward };
		}
		if (await this.#spring.animateTo(landing * this.row, slide)) this.#arrive(target);
	}

	/** Has a movement of its own over with. */
	settle(): void {
		if (this.#going !== undefined) this.#arrive(this.#going);
	}

	/** Lets go of a movement, wherever it has got to. */
	#halt(): void {
		this.#spring.stop();
		this.#going = undefined;
		this.#bridge = undefined;
		if (this.#element) this.#element.style.scrollSnapType = '';
	}

	#arrive(target: number): void {
		const element = this.#element;
		if (!element) return;
		this.#spring.stop();
		this.#going = target;
		this.#bridge = undefined;
		this.first = target;
		element.scrollTop = target * this.row;
		this.#halt();
		this.#hear(target);
	}

	/** Stops the browser's own movement: snapping to a week, and a phone's scroll that is still running on, which would win. */
	#hold(element: HTMLElement): void {
		element.style.scrollSnapType = 'none';
		element.style.overflowY = 'hidden';
		void element.offsetHeight;
		element.style.overflowY = '';
	}

	/** For a drag at an edge: scrolls by some of a week, with nothing snapping. */
	nudge(weeks: number): void {
		if (!this.#element) return;
		this.#element.style.scrollSnapType = 'none';
		// Kept here, since a browser may round off what a slow one adds.
		this.#nudged = (this.#nudged ?? this.#element.scrollTop) + weeks * this.row;
		this.#element.scrollTop = this.#nudged;
	}
	/** The drag is over. Where the weeks settle on one, it is on the nearest. */
	rest(): void {
		this.#nudged = undefined;
		const element = this.#element;
		if (!element || element.style.scrollSnapType !== 'none') return;
		element.style.scrollSnapType = '';
		if (getComputedStyle(element).scrollSnapType === 'none') return;
		void this.go(Math.round(this.#place), false);
	}
}
