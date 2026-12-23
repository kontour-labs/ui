/*
 * Where a history's branches run: the lanes of a `BranchTimeline`, laid out the way
 * `git log --graph` lays them out, one row at a time from the newest commit down. It
 * is Compose's `LaneLayout.kt`, and `design/fixtures/timelines.json` is run by both.
 */

/** A line through one row, from lane `from` at one end to lane `to` at the other. */
export interface LaneEdge {
	readonly from: number;
	readonly to: number;
	/** Its colour, as a turn in the palette. */
	readonly ink: number;
	/**
	 * The commits, by row, whose line down to a parent this is, the one that opened
	 * the lane first. A lane that two children both wait on one parent through has
	 * both, from the row where the second joined it.
	 */
	readonly owners: readonly number[];
	/** The row of the parent it is going to, or -1 for one that isn't in the list. */
	readonly parent: number;
}

export interface LaneRow {
	/** The lane its commit is in. */
	readonly node: number;
	/** Its commit's colour, which is its lane's. */
	readonly ink: number;
	/** Lanes that arrive at the commit from the row above. */
	readonly incoming: readonly LaneEdge[];
	/** Lanes that go by it. */
	readonly passing: readonly LaneEdge[];
	/** Lanes that leave it for the row below. */
	readonly outgoing: readonly LaneEdge[];
}

export interface LaneGraph {
	readonly rows: readonly LaneRow[];
	/** The most lanes that any row has. */
	readonly width: number;
}

const rowsOf = (ids: readonly unknown[]): Map<unknown, number> => {
	const rows = new Map<unknown, number>();
	ids.forEach((id, row) => {
		if (!rows.has(id)) rows.set(id, row);
	});
	return rows;
};

/**
 * The lanes of the commits `ids`, newest first, whose parents are `parents`, the first
 * of them the one a commit continues.
 *
 * - A commit takes the leftmost lane that waits for it. With none, it is a new tip, in
 *   the leftmost free lane and the palette's next colour.
 * - Any other lane that waits for it ends at it: a branch that forked from here.
 * - Its first parent continues its lane. If another lane waits for that parent too,
 *   both run on and meet at it.
 * - Each other parent is a merge, which joins the lane that waits for it or opens one
 *   to the right.
 * - A commit with no parents ends its lane, and a parent that never comes keeps its
 *   lane running to the bottom.
 */
export function layOutLanes(ids: readonly unknown[], parents: readonly (readonly unknown[])[]): LaneGraph {
	interface Lane {
		expects: unknown;
		ink: number;
		owners: readonly number[];
		parent: number;
	}
	const rowOf = rowsOf(ids);
	const lanes: (Lane | undefined)[] = [];
	let turns = 0;
	let width = 0;

	const freeSlot = (from = 0) => {
		for (let at = from; at < lanes.length; at++) if (!lanes[at]) return at;
		while (lanes.length <= from) lanes.push(undefined);
		if (lanes[lanes.length - 1]) lanes.push(undefined);
		return lanes.length - 1;
	};
	const edge = ({ ink, owners, parent }: Lane, from: number, to: number): LaneEdge => ({ from, to, ink, owners, parent });

	const rows = ids.map((id, index): LaneRow => {
		const waiting: number[] = [];
		const passing: LaneEdge[] = [];
		lanes.forEach((lane, at) => {
			if (lane?.expects === id) waiting.push(at);
			else if (lane) passing.push(edge(lane, at, at));
		});
		const node = waiting[0] ?? freeSlot();
		const ink = waiting.length ? lanes[node]!.ink : turns++;
		const incoming = waiting.map((at) => edge(lanes[at]!, at, node));
		for (const at of waiting) lanes[at] = undefined;

		const outgoing = [...new Set(parents[index] ?? [])].map((parent, turn): LaneEdge => {
			const row = rowOf.get(parent) ?? -1;
			const parentRow = row > index ? row : -1;
			if (turn === 0) {
				lanes[node] = { expects: parent, ink, owners: [index], parent: parentRow };
				return edge(lanes[node]!, node, node);
			}
			const existing = lanes.findIndex((lane, at) => at !== node && lane !== undefined && lane.expects === parent);
			if (existing >= 0) {
				// The bend across is this commit's alone, and from here down the lane is both commits' line.
				const joined = lanes[existing]!;
				lanes[existing] = { ...joined, owners: [...joined.owners, index] };
				return { from: node, to: existing, ink: joined.ink, owners: [index], parent: parentRow };
			}
			const slot = freeSlot(node + 1);
			lanes[slot] = { expects: parent, ink: turns++, owners: [index], parent: parentRow };
			return edge(lanes[slot]!, node, slot);
		});

		width = Math.max(width, node + 1, ...[...incoming, ...passing].map((it) => it.from + 1), ...outgoing.map((it) => it.to + 1));
		while (lanes.length && !lanes[lanes.length - 1]) lanes.pop();
		return { node, ink, incoming, passing, outgoing };
	});
	return { rows, width };
}

/**
 * The same graph, with every lane that closes into a commit bending to it in the row
 * above. A commit is near the top of its row, so a bend in its own would be squashed
 * almost flat, and the row above has its whole height for it.
 */
export function bentEarly({ rows, width }: LaneGraph): LaneGraph {
	const bent = rows.map(({ incoming, passing, outgoing }) => ({ incoming: [...incoming], passing: [...passing], outgoing: [...outgoing] }));
	for (let at = 0; at < rows.length - 1; at++) {
		const [above, below] = [bent[at]!, bent[at + 1]!];
		for (const edge of rows[at + 1]!.incoming) {
			if (edge.from === edge.to) continue;
			const towards = (it: LaneEdge) => (it.to === edge.from ? { ...it, to: edge.to } : it);
			above.passing = above.passing.map(towards);
			above.outgoing = above.outgoing.map(towards);
			below.incoming = below.incoming.map((it) => (it === edge ? { ...it, from: edge.to } : it));
		}
	}
	return { rows: rows.map(({ node, ink }, at) => ({ node, ink, ...bent[at]! })), width };
}

/** Whether `reached` descends from each row, itself among them, or `undefined` where it isn't in the list. */
export function reachedRows(ids: readonly unknown[], parents: readonly (readonly unknown[])[], reached: unknown): boolean[] | undefined {
	const rowOf = rowsOf(ids);
	const start = rowOf.get(reached);
	if (start === undefined) return undefined;
	const seen = ids.map(() => false);
	seen[start] = true;
	const queue = [start];
	for (let row = queue.pop(); row !== undefined; row = queue.pop()) {
		for (const parent of parents[row] ?? []) {
			const next = rowOf.get(parent);
			if (next === undefined || seen[next]) continue;
			seen[next] = true;
			queue.push(next);
		}
	}
	return seen;
}
