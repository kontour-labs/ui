import type { Colour, Length } from '../../theme/css.ts';
import type { LaneEdge, LaneGraph } from './lane-layout.ts';
import { bentEarly, layOutLanes, reachedRows } from './lane-layout.ts';

/**
 * How the leg after a stop is drawn: `solid` for a ride or a step that is done, `dashed`
 * for a gap such as a walk, `dotted` for a lighter one such as a wait, and `none` for a
 * break or after the last.
 */
export type ConnectorStyle = 'solid' | 'dashed' | 'dotted' | 'none';

/**
 * How the leg a journey is on moves: a `band` sweeping it, one `arrow` at a time
 * travelling it towards the stop ahead, or a run of `arrows` moving on together.
 */
export type TimelineMotion = 'band' | 'arrow' | 'arrows';

/**
 * Where a `HorizontalTimeline`'s words go: `below` its rail, `above` it, or
 * `alternating`, the first below and the next above, which fits more across a phone.
 */
export type TimelineLabelPlacement = 'below' | 'above' | 'alternating';

/** How a `TimelineList`'s rows are drawn: clear on the page, or as one group with the rail running through it. */
export type TimelineListStyle = 'plain' | 'grouped';

/**
 * Where a `TimelineList`'s nodes sit in their rows: on the middle of the label's
 * `firstLine`, beside the stop's name whatever is above or below it, or in the `centre`
 * of the whole row, level with a time in its `leading`.
 */
export type TimelineNodeAlignment = 'firstLine' | 'centre';

/** The colours a `Timeline` is drawn in. */
export interface TimelineColours {
	/** A stop's node, unless it has its own. */
	node: Colour;
	/** The legs, unless a stop has its own, and the nodes not reached yet where there is a `progress`. */
	rail: Colour;
	/** What has been passed, the halo round the stop the journey is at, and what moves on the leg it is on. */
	progress: Colour;
}

/** The colours a `BranchTimeline` is drawn in. */
export interface BranchTimelineColours {
	/** What the lanes take in turn as branches open. */
	lanes: readonly Colour[];
	/** The commits and lines that a `BranchProgress` hasn't reached. */
	muted: Colour;
}

/**
 * How far a history has got: to the commit `reached`, and on towards `towards`, one of
 * its children. A commit that isn't in the history is passed over.
 */
export interface BranchProgress {
	/** The commit it has got to, by its id. */
	reached: unknown;
	/** The child it is on its way to, by its id. None where it has stopped at `reached`. */
	towards?: unknown;
}

export const timelineColours = (own: Partial<TimelineColours> | undefined): TimelineColours => ({
	node: 'primary',
	rail: 'inactive',
	progress: 'primary',
	...own,
});

export const branchColours = (own: Partial<BranchTimelineColours> | undefined): BranchTimelineColours => ({
	lanes: ['primary', 'info.solid', 'success.solid', 'warning.solid', 'danger.solid', 'contentMuted'],
	muted: 'inactive',
	...own,
});

/** The most nodes a group bunches together, however many stops it stands for. */
const mostBunched = 3;

/** How many nodes stand for so many stops. */
export function bunched(count: number): number {
	if (!(count >= 1)) throw new RangeError(`A node group stands for at least one stop, not ${count}`);
	return Math.min(Math.trunc(count), mostBunched);
}

/** Where a stop stands against a journey, counted in stops. */
export interface StopProgress {
	/** The journey has got this far. */
	reached: boolean;
	/** The journey is at it, and not between two. */
	here: boolean;
	/** How much of the leg after it has been travelled, from whichever end the journey came in at. */
	legPassed: number;
	/** The journey is on the leg after it. */
	legBand: boolean;
}

/** How near a stop counts as at it. */
const slack = 0.001;

export function stopProgress(progress: number | undefined, index: number, reversed = false): StopProgress | undefined {
	if (progress === undefined) return undefined;
	return {
		reached: reversed ? index >= progress - slack : index <= progress + slack,
		here: Math.abs(progress - index) <= slack,
		legPassed: Math.min(1, Math.max(0, reversed ? index + 1 - progress : progress - index)),
		legBand: progress > index + slack && progress < index + 1 - slack,
	};
}

/**
 * The part of a whole connector that a leg is. A connector is 0 at one node and 1 at the
 * next, and a row draws a piece of it: `from` is where the end it is drawn from is on
 * that scale, and `to` the other. Two rows that draw halves of one connector so agree
 * where the journey is along it.
 */
export interface LegTravel {
	from: number;
	to: number;
	/** How much of the connector is behind the journey. */
	passed: number;
	/** The journey is on it. */
	band: boolean;
	motion: TimelineMotion;
	reversed: boolean;
	/** What has been travelled is drawn in this. */
	colour: Colour;
	/** What moves is drawn in this: the leg's own colour, where it has one. */
	ink: Colour;
}

/** One leg of a row's rail. It is drawn from its node, or from the row's top where it goes by. */
export interface RailLeg {
	/** Up from the node, down from it (or along, across the page), or straight through the row. */
	side: 'above' | 'below' | 'through';
	/** The lane at the end it is drawn from, and at the other. */
	from: number;
	to: number;
	/** Whether it ends at the next node, and not where this row hands it to the next. */
	whole?: boolean;
	style: ConnectorStyle;
	colour: Colour;
	width?: Length;
	travel?: LegTravel;
}

export interface RailNode {
	colour: Colour;
	filled: boolean;
	here: boolean;
	reached: boolean;
}

/** What a row says of its own node, and of the leg after it. */
export interface RailStop {
	nodeColour?: Colour;
	filled: boolean;
	connector: ConnectorStyle;
	connectorColour?: Colour;
	connectorWidth?: Length;
}

/** How a timeline is being travelled. */
export interface Journey {
	progress: number | undefined;
	motion: TimelineMotion;
	reversed: boolean;
	colours: TimelineColours;
}

/** A stop's node: in its own colour, or the timeline's, or, while that is travelled, by whether it has been reached. */
export function stopNode(stop: RailStop, index: number, { progress, reversed, colours }: Journey): RailNode {
	const at = stopProgress(progress, index, reversed);
	return {
		colour: stop.nodeColour ?? (at ? (at.reached ? colours.progress : colours.rail) : colours.node),
		filled: stop.filled,
		here: at?.here ?? false,
		reached: at?.reached ?? true,
	};
}

/** The leg after the stop at `index`, or the part of it that goes `from` one place on it `to` another. */
export function stopLeg(
	stop: RailStop,
	index: number,
	{ progress, motion, reversed, colours }: Journey,
	[side, from, to]: readonly ['above' | 'below', number, number],
	style: ConnectorStyle = stop.connector,
): RailLeg {
	const at = stopProgress(progress, index, reversed);
	return {
		side,
		from: 0,
		to: 0,
		whole: Math.abs(to - from) === 1,
		style,
		colour: stop.connectorColour ?? colours.rail,
		width: stop.connectorWidth,
		travel: at && {
			from,
			to,
			passed: at.legPassed,
			band: at.legBand,
			motion,
			reversed,
			colour: colours.progress,
			ink: stop.connectorColour ?? colours.progress,
		},
	};
}

/** A history's lanes, and how far a `BranchProgress` has got through them, by row. */
export interface BranchShape {
	graph: LaneGraph;
	/** The rows that what was reached descends from, or `undefined` without a progress. */
	reached: readonly boolean[] | undefined;
	reachedRow: number;
	/** The child that is being moved on to, or -1. */
	towardsRow: number;
}

export function branchShape(ids: readonly unknown[], parents: readonly (readonly unknown[])[], progress: BranchProgress | undefined): BranchShape {
	const reached = progress && reachedRows(ids, parents, progress.reached);
	const towards = progress?.towards === undefined ? -1 : ids.indexOf(progress.towards);
	return {
		graph: bentEarly(layOutLanes(ids, parents)),
		reached,
		reachedRow: progress && reached ? ids.indexOf(progress.reached) : -1,
		towardsRow: towards >= 0 && parents[towards]!.includes(progress!.reached) ? towards : -1,
	};
}

/**
 * The rail of a history's row: the lanes that go by it, those that close into its
 * commit and those that leave it, each in the style of the commit whose line to a
 * parent it is. `stopAt` answers with what a row says of itself, and is only asked
 * about this one and those above it.
 *
 * A line that two commits share is in the style of the first of them that progress has
 * reached, or else of the one that opened the lane. What moves along the line up to
 * `towards` is counted from the parent's node in half rows, so a line one row long is
 * split where the rows meet as a `TimelineList`'s is.
 */
export function branchRail(
	{ graph, reached, reachedRow, towardsRow }: BranchShape,
	index: number,
	stopAt: (row: number) => RailStop | undefined,
	colours: BranchTimelineColours,
	motion: TimelineMotion,
): { lane: number; node: RailNode; legs: RailLeg[] } {
	const row = graph.rows[index]!;
	const ink = (turn: number) => colours.lanes[turn % colours.lanes.length] ?? colours.muted;
	const muted = ({ owners }: LaneEdge) => reached !== undefined && !owners.some((owner) => reached[owner]);

	const leg = (edge: LaneEdge, side: RailLeg['side'], [from, to]: readonly [number, number], along: (span: number) => readonly [number, number]): RailLeg => {
		const owner = (reached && edge.owners.find((it) => reached[it])) ?? edge.owners[0];
		const stop = owner === undefined ? undefined : stopAt(owner);
		const own = stop?.connectorColour;
		const moving = towardsRow >= 0 && edge.owners.includes(towardsRow) && edge.parent === reachedRow;
		const [start, end] = along(edge.parent - towardsRow);
		return {
			side,
			from,
			to,
			style: stop?.connector ?? 'solid',
			colour: own ?? (muted(edge) ? colours.muted : ink(edge.ink)),
			width: stop?.connectorWidth,
			travel: moving
				? { from: start, to: end, passed: 0, band: true, motion, reversed: false, colour: own ?? ink(edge.ink), ink: own ?? ink(edge.ink) }
				: undefined,
		};
	};

	const up = (edge: LaneEdge) => edge.parent - index;
	// Its own colour goes over the others that arrive with it, and what isn't reached under them all.
	const order = (edge: LaneEdge) => (muted(edge) ? 0 : 2) + (edge.ink === row.ink ? 1 : 0);
	const stop = stopAt(index);
	const isReached = reached?.[index] ?? true;
	return {
		lane: row.node,
		legs: [
			...row.passing.map((edge) => leg(edge, 'through', [edge.from, edge.to], (span) => [(up(edge) + 0.5) / span, (up(edge) - 0.5) / span])),
			...[...row.incoming].sort((a, b) => order(a) - order(b)).map((edge) => leg(edge, 'above', [edge.to, edge.from], (span) => [0, 0.5 / span])),
			...row.outgoing.map((edge) => leg(edge, 'below', [edge.from, edge.to], (span) => [1, (span - 0.5) / span])),
		],
		node: {
			colour: stop?.nodeColour ?? (isReached ? ink(row.ink) : colours.muted),
			filled: stop?.filled ?? true,
			here: index === reachedRow,
			reached: isReached,
		},
	};
}
