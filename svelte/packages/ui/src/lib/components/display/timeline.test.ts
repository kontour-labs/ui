import { readFileSync } from 'node:fs';
import { describe, expect, test } from 'vitest';
import { bentEarly, layOutLanes, reachedRows, type LaneEdge } from './lane-layout.ts';
import { RailTurn } from './rail-motion.ts';
import { branchColours, branchRail, branchShape, bunched, stopProgress, type RailStop, type StopProgress } from './timeline.ts';

type Edge = [from: number, to: number, ink: number, owners: number[], parent: number];
interface Cases {
	histories: {
		name: string;
		commits: [string, string[]][];
		width: number;
		nodes: number[];
		reached: string;
		reachable: boolean[] | null;
		bent: [node: number, ink: number, incoming: Edge[], passing: Edge[], outgoing: Edge[]][];
	}[];
	stops: { progress: number; reversed: boolean; at: StopProgress[] }[];
}
const cases = JSON.parse(readFileSync(new URL('../../../../../../../design/fixtures/timelines.json', import.meta.url), 'utf8')) as Cases;
const written = ({ from, to, ink, owners, parent }: LaneEdge) => [from, to, ink, owners, parent];

describe.each(cases.histories)('$name', ({ commits, width, nodes, reached, reachable, bent }) => {
	const [ids, parents] = [commits.map(([id]) => id), commits.map(([, from]) => from)];
	const graph = layOutLanes(ids, parents);

	test('each commit is in its lane', () => {
		expect(graph.width).toBe(width);
		expect(graph.rows.map((row) => row.node)).toEqual(nodes);
		const rows = bentEarly(graph).rows.map((row) => [row.node, row.ink, row.incoming.map(written), row.passing.map(written), row.outgoing.map(written)]);
		expect(rows).toEqual(bent);
	});

	test('what leaves a row arrives at the next', () => {
		for (const { rows } of [graph, bentEarly(graph)]) {
			for (let at = 1; at < rows.length; at++) {
				const lanes = (edges: number[]) => [...new Set(edges)].sort();
				const leaving = [...rows[at - 1]!.passing, ...rows[at - 1]!.outgoing].map((it) => it.to);
				expect(lanes([...rows[at]!.incoming, ...rows[at]!.passing].map((it) => it.from)), `row ${at}`).toEqual(lanes(leaving));
			}
		}
	});

	test('what has been reached is what it descends from', () => {
		expect(reachedRows(ids, parents, reached) ?? null).toEqual(reachable);
	});
});

test.each(cases.stops)('a journey at $progress, reversed: $reversed', ({ progress, reversed, at }) => {
	at.forEach((expected, index) => {
		const { legPassed, ...rest } = stopProgress(progress, index, reversed)!;
		expect({ ...rest, legPassed: Number(legPassed.toFixed(5)) }, `stop ${index}`).toEqual({ ...expected, legPassed: Number(expected.legPassed.toFixed(5)) });
	});
});

test('a timeline that isn’t being travelled has no progress', () => {
	expect(stopProgress(undefined, 0)).toBeUndefined();
});

test('up to three nodes stand for any number of stops, and none for none', () => {
	expect([1, 2, 3, 40].map(bunched)).toEqual([1, 2, 3, 3]);
	expect(() => bunched(0)).toThrow('at least one stop');
});

describe('a history’s rail', () => {
	const commits: [string, string[]][] = [
		['m', ['b', 'f']],
		['f', ['a']],
		['b', ['a']],
		['a', []],
	];
	const stops: Record<number, RailStop> = { 1: { filled: true, connector: 'dashed', connectorColour: 'green' } };
	const railAt = (row: number, progress?: { reached: string; towards?: string }) =>
		branchRail(
			branchShape(commits.map(([id]) => id), commits.map(([, from]) => from), progress),
			row,
			(at) => stops[at] ?? { filled: true, connector: 'solid' },
			branchColours({ lanes: ['one', 'two'], muted: 'quiet' }),
			'band',
		);

	test('a line is in the style and colour of the commit it is from, past every row it goes by', () => {
		expect(railAt(1).legs.find((leg) => leg.side === 'below')).toMatchObject({ style: 'dashed', colour: 'green' });
		expect(railAt(2).legs.find((leg) => leg.side === 'through')).toMatchObject({ style: 'dashed', colour: 'green', from: 1, to: 0 });
		expect(railAt(2).legs.find((leg) => leg.side === 'below')).toMatchObject({ style: 'solid', colour: 'one' });
	});

	test('what progress hasn’t reached is muted', () => {
		const nodes = [0, 1, 2, 3].map((row) => railAt(row, { reached: 'b' }).node);
		expect(nodes.map((node) => node.colour)).toEqual(['quiet', 'quiet', 'one', 'one']);
		expect(nodes.map((node) => node.here)).toEqual([false, false, true, false]);
	});

	test('what moves goes from the parent up, in halves of a row', () => {
		const travel = (row: number, side: string) => railAt(row, { reached: 'b', towards: 'm' }).legs.find((leg) => leg.side === side && leg.travel)?.travel;
		expect(travel(2, 'above')).toMatchObject({ from: 0, to: 0.25 });
		expect(travel(1, 'through')).toMatchObject({ from: 0.75, to: 0.25 });
		expect(travel(0, 'below')).toMatchObject({ from: 1, to: 0.75 });
	});

	test('one that isn’t a child of what was reached isn’t moved on to', () => {
		const { legs } = railAt(0, { reached: 'a', towards: 'm' });
		expect(legs.some((leg) => leg.travel)).toBe(false);
	});
});

describe('turning round', () => {
	const by = { stiffness: 380, dampingRatio: 0.55 };
	/** How far apart two places in the loop look, in a picture that is the same again every `period` of it. */
	const near = (a: number, b: number, period = 1) => Math.min(Math.abs(a - b) % period, period - (Math.abs(a - b) % period));

	test('arrows stop, turn where they are and set off the other way', () => {
		const turn = new RailTurn(false);
		const at = 350;
		turn.steer(true, at, { flips: true, period: 0.5, by });
		expect(turn.heading(at)).toBeCloseTo(0);
		expect(turn.travel(at + 100)).toBe(turn.travel(at));
		expect(turn.heading(at + 100)).toBeGreaterThan(20);
		// It isn't settled until it is back on the clock that every other rail goes by.
		expect(turn.settled(at + 2000)).toBe(false);
		expect(turn.heading(at + 5000)).toBe(180);
		expect(turn.settled(at + 5000)).toBe(true);
		expect(near(turn.travel(at + 5000), 1 - (((at + 5000) / 1400) % 1))).toBeLessThan(1e-6);
	});

	test('nothing jumps from one frame to the next, whichever way it is turned and when', () => {
		const turn = new RailTurn(false);
		const steers: Record<number, boolean> = { 500: true, 560: false, 3000: true };
		let before = turn.travel(0);
		for (let time = 10; time < 9000; time += 10) {
			if (time in steers) turn.steer(steers[time]!, time, { flips: true, period: 0.5, by });
			const now = turn.travel(time);
			expect(near(now, before, 0.5), `at ${time}`).toBeLessThan(0.0125);
			before = now;
		}
	});

	test('a band has nothing to turn, so it goes at once', () => {
		const turn = new RailTurn(false);
		turn.steer(true, 350, { flips: false, period: 1, by });
		expect(turn.heading(351)).toBe(180);
		expect(turn.travel(360)).not.toBe(turn.travel(350));
	});
});
