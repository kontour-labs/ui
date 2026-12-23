import { tick } from 'svelte';
import { SpringValue } from '../../theme/spring-value.ts';

const slide = { dampingRatio: 1, stiffness: 1500 };

/** The rows from `edge` on, or before it, standing in for others `by` rows away, while one far off slides in. */
interface Bridge {
	readonly edge: number;
	readonly by: number;
	readonly forward: boolean;
}

export interface DrawnRow {
	/** Where it is drawn, counted from the first there is. */
	readonly at: number;
	/** Which one it is. */
	readonly row: number;
}

export interface RowScrollOptions {
	/** How many rows there are. */
	count: number;
	/** The one at the top to begin with. */
	opening: number;
	/** How many are drawn before there is a script to say how many fit. */
	inView: number;
	/** How many are kept drawn past each edge, for a scroll that the browser shows before it says so. */
	beyond: number;
	/** Further than this, one slides in over a single screen, and isn't scrolled through. */
	far: number;
	/** It has been scrolled, by the reader, or has got to where it was going. `going` is while it is on its way. */
	seen: (place: number, going: boolean) => void;
}

/**
 * A native scroller as long as all of the rows there are, with only those near the
 * screen in it, each where it belongs: what is above can come and go, and nothing
 * moves. A month's weeks are its rows, and a year's months.
 *
 * It is the date pickers' `WeekScroll` with rows whose height can change under the
 * reader's fingers.
 */
export class RowScroll {
	readonly #options: RowScrollOptions;
	#element: HTMLElement | undefined;
	/** A row's height in pixels, and how many of them there is room for. None before there is a script. */
	row = $state(0);
	viewport = $state(0);
	/** The first row on screen, or some of it. */
	first = $state(0);
	/** Whether the scroller is as long as it should be. The server draws what it opens on, and nothing round it. */
	live = $state(false);
	/** Whether a row far off is sliding in, and what is on screen isn't one stretch. */
	#bridge = $state.raw<Bridge>();
	#going: number | undefined;
	readonly #spring = new SpringValue(0, { threshold: 0.5, onframe: () => this.#put(this.#spring.value) });

	constructor(options: RowScrollOptions) {
		this.#options = options;
		this.first = Math.min(Math.max(options.opening, 0), options.count - 1);
	}

	get count(): number {
		return this.#options.count;
	}
	get opening(): number {
		return this.#options.opening;
	}
	get bridged(): boolean {
		return this.#bridge !== undefined;
	}
	/** How many rows there is room for, whole or not. */
	get inView(): number {
		return this.row ? this.viewport / this.row : this.#options.inView;
	}
	/** Where it is, in rows. */
	get place(): number {
		return this.#element && this.row ? this.#element.scrollTop / this.row : this.first;
	}
	#top(row: number): number {
		return Math.min(Math.max(row, 0), Math.max(0, this.count - this.inView));
	}
	#real(at: number): number {
		const bridge = this.#bridge;
		return bridge && (bridge.forward ? at >= bridge.edge : at < bridge.edge) ? at + bridge.by : at;
	}

	/** The rows to draw, and `also`, those with the focus or the keyboard's place in them, which mustn't go. */
	drawn(also: readonly (number | undefined)[] = []): DrawnRow[] {
		const past = this.live ? this.#options.beyond : 0;
		const rows: DrawnRow[] = [];
		const last = Math.min(this.count, this.first + Math.ceil(this.inView) + past + (this.live ? 1 : 0));
		for (let at = Math.max(0, this.first - past); at < last; at++) {
			const row = this.#real(at);
			if (row >= 0 && row < this.count) rows.push({ at, row });
		}
		if (this.live) for (const row of also) if (row !== undefined && row >= 0 && row < this.count && !rows.some((it) => it.row === row)) rows.push({ at: row, row });
		return rows.sort((a, b) => a.row - b.row);
	}

	/**
	 * Takes hold of the scroller. `measure` says how tall a row is in so much room, and is asked again as that
	 * changes. `opens` is where to be at first, where that isn't the top of a row.
	 */
	attach(element: HTMLElement, measure: (viewport: number) => number, opens: () => number = () => this.first): () => void {
		this.#element = element;
		const place = () => {
			const viewport = element.clientHeight;
			const row = measure(viewport);
			if (!viewport || !row || (row === this.row && viewport === this.viewport)) return;
			const at = this.row ? (this.#going ?? this.place) : opens();
			this.resize(viewport, row, at);
		};
		this.live = true;
		const watching = new ResizeObserver(place);
		// As long as it is going to be, before it is put anywhere in it, and that before anything is seen.
		void tick().then(() => {
			if (this.#element !== element) return;
			place();
			watching.observe(element);
			// Larger type makes a row taller, in the same room.
			for (const it of element.querySelectorAll('[data-probe]')) watching.observe(it);
		});
		const scrolled = () => {
			if (this.row) this.#seen(this.place);
		};
		// A finger put down on a movement has it over with.
		const touched = () => this.settle();
		element.addEventListener('scroll', scrolled, { passive: true });
		element.addEventListener('touchstart', touched, { passive: true });
		element.addEventListener('wheel', touched, { passive: true });
		return () => {
			watching.disconnect();
			this.#spring.stop();
			element.removeEventListener('scroll', scrolled);
			element.removeEventListener('touchstart', touched);
			element.removeEventListener('wheel', touched);
			this.#element = undefined;
		};
	}

	/** Its rows are another height, with this one at the top. */
	resize(viewport: number, row: number, place: number): void {
		const element = this.#element;
		if (!element) return;
		this.#halt();
		this.viewport = viewport;
		this.row = row;
		// Before the next frame's own style: the length has to be there for the place to be in it.
		element.style.setProperty('--_row', `${row}px`);
		const at = this.#top(place);
		element.scrollTop = at * row;
		this.#seen(at);
	}

	#put(pixels: number): void {
		if (!this.#element || this.#going === undefined) return;
		this.#element.scrollTop = pixels;
		this.#seen(pixels / this.row);
	}
	#seen(place: number): void {
		// A hair short of a row, as a browser may round it, is the row.
		const first = Math.min(Math.max(Math.floor(place + 0.01), 0), this.count - 1);
		if (first !== this.first) this.first = first;
		this.#options.seen(place, this.#going !== undefined);
	}

	/** Brings a row on screen, by as little as does it. */
	reveal(row: number, cuts: boolean): void {
		if (!this.row) return;
		const place = this.#going ?? this.place;
		if (row < place - 0.01) void this.go(row, cuts);
		else if (row > place + this.inView - 0.99) void this.go(row - Math.floor(this.inView + 0.01) + 1, cuts);
	}

	/**
	 * Scrolls to a row. One that is far off slides in over a single screen, the rows
	 * just past the edge standing in for it, so that today is as quick to reach from
	 * years away as from next month.
	 */
	async go(row: number, cuts: boolean): Promise<void> {
		const element = this.#element;
		if (!element || !this.row) {
			this.first = row;
			return;
		}
		const target = this.#top(row);
		// One already sliding a long way has got there.
		if (this.#bridge) this.settle();
		const from = this.place;
		if (Math.abs(from - target) < 0.01 && this.#going === undefined) return this.#options.seen(from, false);
		if (cuts) return this.#arrive(target);
		if (!this.#spring.running) this.#spring.snapTo(element.scrollTop);
		this.#going = target;
		this.#hold(element);
		let landing = target;
		const top = Math.floor(from + 0.01);
		if (Math.abs(target - top) > this.#options.far) {
			const forward = target > top;
			const whole = Math.floor(target + 0.01);
			const within = target - whole;
			const lands = forward ? top + Math.ceil(this.inView) + 1 : top - Math.ceil(this.inView + within);
			landing = lands + within;
			this.#bridge = { edge: forward ? lands : top, by: whole - lands, forward };
		}
		if (await this.#spring.animateTo(landing * this.row, slide)) this.#arrive(target);
	}

	/** Has a movement of its own over with. */
	settle(): void {
		if (this.#going !== undefined) this.#arrive(this.#going);
	}
	#halt(): void {
		this.#spring.stop();
		this.#going = undefined;
		this.#bridge = undefined;
		if (this.#element && !this.#free) this.#element.style.scrollSnapType = '';
	}
	#arrive(target: number): void {
		const element = this.#element;
		if (!element) return;
		this.#spring.stop();
		this.#going = target;
		this.#bridge = undefined;
		element.scrollTop = target * this.row;
		this.#halt();
		this.#seen(target);
	}
	/** Stops the browser's own movement: snapping to a row, and a phone's scroll that is still running on, which would win. */
	#hold(element: HTMLElement): void {
		element.style.scrollSnapType = 'none';
		element.style.overflowY = 'hidden';
		void element.offsetHeight;
		element.style.overflowY = '';
	}

	#free = false;
	/** While something is carried over the rows, or they are pinched, nothing of the browser's settles them. */
	free(on: boolean): void {
		this.#free = on;
		if (this.#element) this.#element.style.scrollSnapType = on ? 'none' : '';
	}
}
