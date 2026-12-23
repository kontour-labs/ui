import { overlaps, type Counted } from './calendar-event.ts';
import { minutesPerDay } from './wall-time.ts';

/** Where one event is in one day's hours. */
export interface TimedPlacement {
	readonly at: Counted;
	/** Minutes after the day's midnight, from none to a whole day. */
	readonly start: number;
	readonly end: number;
	/** Which of the `lanes` side by side it is in, and how many of them it is across. */
	readonly lane: number;
	readonly lanes: number;
	readonly span: number;
	/** How many events it is laid over in its lane. */
	readonly depth: number;
	/** Whether it began on an earlier day, or goes on into a later one. */
	readonly clippedStart: boolean;
	readonly clippedEnd: boolean;
}

interface Segment {
	at: Counted;
	index: number;
	start: number;
	end: number;
	/** As it is drawn, which is no shorter than the least there is. */
	drawnEnd: number;
	lane: number;
	depth: number;
}

/**
 * The timed events on a day, placed in its column. Each is cut to the day, and is
 * at least `least` minutes long as far as overlapping goes, since that is the least
 * it is drawn.
 *
 * Those that overlap share the column. Each takes the first lane that is free when
 * it starts, and is as wide as the lanes beside it are empty. With `cascade`, one
 * that starts that long after everything still going in a lane, and so below their
 * titles, is laid over them, a `depth` deeper, instead of being given another lane:
 * an afternoon of three meetings in a week's narrow column would be a letter wide
 * apiece.
 */
export function layoutTimedDay(day: number, events: readonly Counted[], least: number, cascade?: number): TimedPlacement[] {
	const dayStart = day * minutesPerDay;
	const segments: Segment[] = events
		.map((at, index) => {
			const start = Math.max(at.from - dayStart, 0);
			const end = Math.min(at.to - dayStart, minutesPerDay);
			return { at, index, start, end, drawnEnd: Math.min(Math.max(end, start + least), minutesPerDay), lane: 0, depth: 0 };
		})
		.filter(({ at }) => at.timed && overlaps(at, day, day))
		.sort((a, b) => a.start - b.start || b.end - b.start - (a.end - a.start) || a.index - b.index);

	const placed: TimedPlacement[] = [];
	let cluster: Segment[] = [];
	let lanes: Segment[][] = [];
	let clusterEnd = -Infinity;

	const close = () => {
		for (const { at, start, end, drawnEnd, lane, depth } of cluster) {
			let span = 1;
			while (lane + span < lanes.length && !lanes[lane + span]!.some((other) => other.start < drawnEnd && start < other.drawnEnd)) span++;
			placed.push({
				at,
				start,
				end,
				lane,
				lanes: lanes.length,
				span,
				depth,
				clippedStart: at.from < dayStart,
				clippedEnd: at.to > dayStart + minutesPerDay,
			});
		}
		cluster = [];
		lanes = [];
	};

	for (const segment of segments) {
		if (cluster.length && segment.start >= clusterEnd) close();
		const going = (lane: Segment[]) => lane.filter((it) => it.drawnEnd > segment.start);
		segment.lane = lanes.findIndex((lane) => !going(lane).length);
		if (segment.lane < 0 && cascade !== undefined) {
			// Over the lane whose latest it starts below the title of.
			let latest = -Infinity;
			lanes.forEach((lane, index) => {
				const there = going(lane);
				const start = Math.max(...there.map((it) => it.start));
				if (segment.start - start < cascade || start <= latest) return;
				latest = start;
				segment.lane = index;
				segment.depth = Math.max(...there.map((it) => it.depth)) + 1;
			});
		}
		if (segment.lane < 0) segment.lane = lanes.push([]) - 1;
		lanes[segment.lane]!.push(segment);
		clusterEnd = cluster.length ? Math.max(clusterEnd, segment.drawnEnd) : segment.drawnEnd;
		cluster.push(segment);
	}
	if (cluster.length) close();
	return placed;
}

/** The most of its lanes' width that one laid over others is in from their start. */
export const mostCascade = 0.5;
