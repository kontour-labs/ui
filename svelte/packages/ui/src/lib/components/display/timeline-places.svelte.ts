import { getContext, setContext } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import type { Colour } from '../../theme/css.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { arrowsPerLoop, railTime, RailTurn } from './rail-motion.ts';
import type { Journey, RailLeg, RailNode, RailStop, TimelineListStyle, TimelineNodeAlignment } from './timeline.ts';

/**
 * The stops of one timeline, in the order they are in.
 *
 * Each says that it is there as it is set up, which on the server, and the first time in
 * a browser, is their order. After that the page is asked, so that one which is added
 * between two others, or moved, or wrapped in something else, counts where it is.
 */
export class Places<Stop extends object = object> {
	#stops: Stop[] = [];
	#index = new Map<Stop, number>();
	#element = new WeakMap<Element, Stop>();
	#changes = $state(0);
	#asked = false;

	add(stop: Stop): void {
		this.#index.set(stop, this.#stops.length);
		this.#stops.push(stop);
	}

	indexOf(stop: Stop): number {
		void this.#changes;
		return this.#index.get(stop) ?? 0;
	}

	at(index: number): Stop | undefined {
		void this.#changes;
		return this.#stops[index];
	}

	/** Whether it is the last, or may be: until the page can be asked, any of them is. */
	mayBeLast(stop: Stop): boolean {
		void this.#changes;
		return !this.#asked || this.#stops[this.#stops.length - 1] === stop;
	}

	/** For a stop's own element, which has `data-k-stop`. */
	of(stop: Stop): Attachment<HTMLElement> {
		return (element) => {
			this.#element.set(element, stop);
		};
	}

	/** For the element that they are all in. */
	readonly watched: Attachment<HTMLElement> = (list) => {
		const read = () => {
			const now: Stop[] = [];
			for (const element of list.querySelectorAll('[data-k-stop]')) {
				// Not one of another timeline that is in a stop of this one.
				const stop = this.#element.get(element);
				if (stop) now.push(stop);
			}
			if (this.#asked && now.length === this.#stops.length && now.every((stop, at) => stop === this.#stops[at])) return;
			this.#asked = true;
			this.#stops = now;
			this.#index = new Map(now.map((stop, at) => [stop, at]));
			this.#changes++;
		};
		read();
		const watching = new MutationObserver(read);
		watching.observe(list, { childList: true, subtree: true });
		return () => watching.disconnect();
	};
}

/** What the rows of a `BranchTimeline` say of themselves, by their commits. */
export class BranchStops {
	#stops = new Map<unknown, RailStop>();
	#changes = $state(0);

	get(id: unknown): RailStop | undefined {
		void this.#changes;
		return this.#stops.get(id);
	}
	set(id: unknown, stop: RailStop): void {
		this.#stops.set(id, stop);
		this.#changes++;
	}
}

/** What a `TimelineItem` needs of the timeline it is in. */
export interface TimelineContext extends Journey {
	readonly across: boolean;
	readonly places: Places;
}

const timelineKey = Symbol('kontour-timeline');
export const provideTimeline = (timeline: TimelineContext): void => void setContext(timelineKey, timeline);
/** The timeline an item is in, or `undefined` for one by itself. */
export const enclosingTimeline = (): TimelineContext | undefined => getContext(timelineKey);

/** What a `TimelineRow` needs of the list or the history it is in. */
export interface RowsContext {
	readonly disabled: boolean;
	readonly style: TimelineListStyle;
	readonly containerColour: Colour | undefined;
	/** Where a row's node is. On its label's first line, unless this says. */
	readonly nodeAlignment?: TimelineNodeAlignment;
	/** Whether the last row's own connector is left out: there is nothing after it to join. */
	readonly ends: boolean;
	/** Whether a node is solid where a row doesn't say. */
	readonly filledByDefault: boolean;
	add(stop: RailStop): RowRail;
}

/** Where a row is, and what it draws. */
export interface RowRail {
	readonly node: RailNode;
	readonly lane: number;
	readonly legs: readonly RailLeg[];
	/** What leaves the last row in place of its own connector. Which row is last is for CSS to say. */
	readonly leadOut?: RailLeg;
	readonly place?: Attachment<HTMLElement>;
}

const rowsKey = Symbol('kontour-timeline-rows');
export const provideRows = (rows: RowsContext): void => void setContext(rowsKey, rows);
export function useRows(name: string): RowsContext {
	const rows = getContext<RowsContext | undefined>(rowsKey);
	if (!rows) throw new Error(`<${name}> goes in a <TimelineList> or a <BranchTimeline>.`);
	return rows;
}

/**
 * Which way a timeline's journey is going, as attributes and variables for its element.
 * CSS runs everything that moves along it, and hands over to script only while arrows
 * that are moving turn round. Call it while the component is being set up.
 */
export function journeyWay(journey: Pick<Journey, 'progress' | 'motion' | 'reversed'>, motion: ThemeMotion) {
	const facing = $derived(journey.reversed);
	let turning = $state.raw<{ travel: number; heading: number }>();
	let turn: RailTurn | undefined;

	$effect(() => {
		const reversed = facing;
		if (journey.progress === undefined || motion.reduceMotion) {
			// Still, so there is nothing to turn, and it is simply the other way from here.
			turn = undefined;
			turning = undefined;
			return;
		}
		if (!turn) {
			turn = new RailTurn(reversed);
			return;
		}
		const current = turn;
		let frame: number;
		const draw = (now: number) => {
			const time = railTime(now);
			if (current.settled(time)) {
				turning = undefined;
				return;
			}
			turning = { travel: current.travel(time), heading: current.heading(time) };
			frame = requestAnimationFrame(draw);
		};
		// Now, and not in the next frame, or CSS would have run the other way for one.
		const now = Number(document.timeline.currentTime ?? performance.now());
		current.steer(reversed, railTime(now), {
			flips: journey.motion !== 'band',
			// A run of arrows looks the same a spacing on, and one arrow, or the band, only a whole loop on.
			period: journey.motion === 'arrows' ? 1 / arrowsPerLoop : 1,
			by: motion.spring('bouncy'),
		});
		draw(now);
		return () => cancelAnimationFrame(frame);
	});

	return {
		get turning() {
			return turning ? '' : undefined;
		},
		get styles(): Record<string, string | number | undefined> {
			return {
				'--k-rail-way': facing ? 'reverse' : 'normal',
				'--k-rail-heading': `${turning?.heading ?? (facing ? 180 : 0)}deg`,
				'--k-rail-turning': turning?.travel,
			};
		},
	};
}

