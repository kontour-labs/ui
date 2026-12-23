import { DetentTicker } from '../../interaction/detents.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { SpringValue } from '../../theme/spring-value.ts';
import type { InnerCalendar } from './inner-calendar.svelte.ts';
import { flick, swipeCommit, threeDaysLanding } from './landing.ts';
import { epochDay } from './wall-time.ts';

/** Some days side by side, and where: `offset` days on from the ones the calendar is on. */
export interface PageOfDays {
	readonly offset: number;
	/** Its first, in days since 1970. */
	readonly start: number;
}

/**
 * The days on screen, and the ones coming in at the side while they are swiped or
 * stepped.
 *
 * Everything is counted in days from the first of those the calendar is on. When
 * that changes, by however many days, what is on screen stays where it is and is
 * so many days off, and then slides to none. A period far away is put just beside
 * the one there was, so that today is as quick to reach from next year as from
 * next week.
 */
export class PeriodPager {
	readonly #state: InnerCalendar;
	readonly #motion: ThemeMotion;
	readonly #ticker = new DetentTicker({ intent: 'snap' });
	readonly #spring = new SpringValue(0, { threshold: 0.0005, onframe: () => (this.place = this.#spring.value) });
	/** How far along the days are, in days. None is at rest. */
	place = $state(0);
	#moving = $state(false);
	#held = false;
	/** Where the last pages came from, when it was too far off to be beside these. */
	#bridge = $state.raw<PageOfDays>();
	#start: number;
	#key: string;
	/** How many days the hand has moved in this hold, and whether it took hold of days at rest. */
	#pulled = 0;
	#fromRest = true;

	constructor(state: InnerCalendar, motion: ThemeMotion) {
		this.#state = state;
		this.#motion = motion;
		this.#start = this.start;
		this.#key = this.key;
	}

	/** The first of the days the calendar is on. */
	get start(): number {
		return epochDay(this.#state.periods.startOf(this.#state.period, this.#state.view));
	}
	get days(): number {
		return this.#state.periods.daysIn(this.#state.view);
	}
	/** What makes it other pages altogether, and a change of it a cut. */
	get key(): string {
		return `${this.#state.view} ${this.#state.recounts}`;
	}
	get moving(): boolean {
		return this.#moving;
	}
	get held(): boolean {
		return this.#held;
	}
	/** Whether it is the hand that has them where they are, and not that they were still on their way in. */
	get carried(): boolean {
		if (this.#fromRest) return true;
		return this.place * this.#pulled > 0 && Math.abs(this.#pulled) / this.days > swipeCommit;
	}
	/** The pages there are: one at rest, and those beside it while it moves. */
	get pages(): readonly PageOfDays[] {
		const { start, days } = this;
		const here = { offset: 0, start };
		if (!this.#moving) return [here];
		const beside = [-days, days].map((offset) => (this.#bridge?.offset === offset ? this.#bridge : { offset, start: start + offset }));
		return [beside[0]!, here, beside[1]!];
	}

	/** Call it as the calendar comes to be on other days. */
	follow(): void {
		const { start, key, days } = this;
		if (key !== this.#key) {
			this.#key = key;
			this.#start = start;
			this.#ticker.reset();
			return this.#rest();
		}
		const by = start - this.#start;
		if (!by) return;
		const from = this.#start;
		this.#start = start;
		this.#ticker.at(start);
		const away = Math.sign(by) * Math.min(Math.abs(by), days);
		this.#bridge = Math.abs(by) > days ? { offset: -away, start: from } : undefined;
		this.#put(this.place - away);
		if (!this.#held) void this.#settle(0);
	}

	#put(place: number): void {
		this.#spring.snapTo(place);
		this.place = place;
		this.#moving = true;
	}
	#rest(): void {
		this.#spring.snapTo(0);
		this.place = 0;
		this.#moving = false;
		this.#bridge = undefined;
	}
	async #settle(velocity: number): Promise<void> {
		if (this.#motion.reduceMotion) return this.#rest();
		if (await this.#spring.animateTo(0, this.#motion.spring('snappy'), { velocity })) this.#rest();
	}

	/** Takes hold of the days, wherever they have got to. */
	take(): void {
		this.#fromRest = !this.#moving;
		this.#spring.stop();
		this.#held = true;
		this.#moving = true;
		this.#pulled = 0;
		this.#ticker.at(this.#start);
	}
	/** Moves them by so many days, and no further than the ones beside. */
	pull(by: number): void {
		if (!this.#held) return;
		this.#pulled += by;
		this.place = Math.min(Math.max(this.place + by, -this.days), this.days);
	}
	/** Lets go, at a speed in days a second, on a calendar so many pixels wide. */
	release(speed: number, width: number): void {
		if (!this.#held) return;
		const { days, place } = this;
		const fast = width ? (flick / width) * days : Infinity;
		let by: number;
		if (this.#state.view === 'threeDays') {
			by = threeDaysLanding(place, this.#pulled, speed, fast, days);
			by = Math.min(Math.max(by, -days), days);
		} else if (speed > fast && this.#pulled > 0) by = days;
		else if (speed < -fast && this.#pulled < 0) by = -days;
		else {
			const share = this.#fromRest ? swipeCommit : 0.5;
			by = Math.abs(place) / days > share ? Math.sign(place) * days : 0;
		}
		// Back the way it was thrown from, past the middle, is no further than here.
		if (by && Math.sign(by) !== Math.sign(place)) by = 0;
		this.#spring.snapTo(place);
		if (this.#state.view === 'threeDays') this.#state.slideDays(by);
		else if (by) this.#state.step(Math.sign(by));
		this.follow();
		this.#held = false;
		void this.#settle(speed);
	}
	/** Lets go as if it had never been held. */
	cancel(): void {
		if (!this.#held) return;
		this.#held = false;
		void this.#settle(0);
	}
	stop(): void {
		this.#spring.stop();
	}
}
