import { describe, expect, test } from 'vitest';
import fixture from '../../../../../../design/fixtures/anchoring.json' with { type: 'json' };
import {
	edgesFromRoot,
	insetsWithin,
	layoutAnchored,
	overlayBounds,
	positionAnchored,
	resolveSide,
	roomBeside,
	withinSideRoom,
	type AnchoredOptions,
	type OverlayAlignment,
	type OverlaySide,
	type Panel,
	type PanelBounds,
	type Point,
	type Rect,
	type ResolvedSide,
	type Size,
} from './anchoring.ts';
import { arrowDepth, arrowFlanks, arrowInset, arrowTriangle } from './arrow.ts';

const rect = ([left, top, right, bottom]: number[]): Rect => ({ left: left!, top: top!, right: right!, bottom: bottom! });
const size = ([width, height]: (number | null)[]): Size => ({ width: width ?? Infinity, height: height ?? Infinity });
const bounds = ([minWidth, maxWidth, maxHeight]: (number | null)[]): PanelBounds => ({
	minWidth: minWidth!,
	maxWidth: maxWidth ?? Infinity,
	maxHeight: maxHeight ?? Infinity,
});

/** What the cases have in common, whichever of it they give. */
interface Case {
	container?: (number | null)[];
	gap?: number;
	margin?: number;
	side?: string;
	alignment?: string;
	rtl?: boolean;
	insets?: number[];
}

const common = (it: Case) => ({
	container: size(it.container ?? fixture.defaults.container),
	gap: it.gap ?? fixture.defaults.gap,
	margin: it.margin ?? fixture.defaults.margin,
	side: it.side as OverlaySide,
	alignment: it.alignment as OverlayAlignment,
	rtl: it.rtl ?? false,
	insets: rect(it.insets ?? [0, 0, 0, 0]),
});

/** A panel that wraps as words do. */
function words({ widest, narrowest, line }: { widest: number; narrowest: number; line: number }): Panel {
	const heightAt = (width: number) => Math.ceil(widest / Math.max(width, narrowest)) * line;
	return {
		heightAt,
		narrowest: () => narrowest,
		widest: () => widest,
		measure({ minWidth, maxWidth, maxHeight }) {
			const width = Math.min(maxWidth, Math.max(minWidth, widest));
			return { width, height: Math.min(maxHeight, heightAt(width)) };
		},
	};
}

describe('beside an anchor', () => {
	test.each(fixture.sides)('$side, rtl $rtl: $why', ({ side, rtl, resolved }) =>
		expect(resolveSide(side as OverlaySide, rtl)).toBe(resolved),
	);

	test.each(fixture.hostEdges)('$why', ({ host, root, edges }) => expect(edgesFromRoot(rect(host), size(root))).toEqual(rect(edges)));

	test.each(fixture.rooms)('$why', (it) => {
		for (const [side, room] of Object.entries(it.room))
			expect(roomBeside(side as ResolvedSide, { ...common(it), anchor: rect(it.anchor) }), side).toBe(room);
	});

	test.each(fixture.positions)('$why', (it) =>
		expect(
			positionAnchored({
				...common(it),
				anchor: rect(it.anchor),
				content: size(it.content),
				keepSide: it.keepSide as ResolvedSide | undefined,
			}),
		).toEqual(it.placed),
	);

	test.each(fixture.bounds)('$why', (it) => {
		const { container, margin, insets } = common(it);
		expect(overlayBounds(container, margin, it.minWidth, insets)).toEqual(bounds(it.bounds));
	});

	test.each(fixture.budgets)('$why', (it) =>
		expect(withinSideRoom(bounds(it.from), it.room, it.vertical)).toEqual(bounds(it.bounds)),
	);

	test.each(fixture.layouts)('$why', (it) => {
		const insets = (safeArea = [0, 0, 0, 0]) => insetsWithin(rect(safeArea), rect(it.edges ?? [0, 0, 0, 0]));
		const { arrowHeight, minWidth, minimumPanel, fitWhole, changed, leaving } = it;
		const options: AnchoredOptions = {
			...common(it),
			anchor: rect(it.anchor),
			insets: insets(it.safeArea),
			...(arrowHeight !== undefined && { arrowHeight }),
			...(minWidth !== undefined && { minWidth }),
			...(minimumPanel !== undefined && { minimumPanel }),
			...(fitWhole !== undefined && { fitWhole }),
		};
		let panel = words(it.panel);
		let laid = layoutAnchored(options, panel);
		if (changed) {
			const now = changed as { panel?: typeof it.panel; anchor?: number[]; safeArea?: number[] };
			if (now.panel) panel = words(now.panel);
			laid = layoutAnchored({ ...options, anchor: rect(now.anchor ?? it.anchor), insets: insets(now.safeArea ?? it.safeArea), showing: laid }, panel);
		}
		if (leaving) {
			const { anchor = it.anchor, safeArea = it.safeArea } = leaving as { anchor?: number[]; safeArea?: number[] };
			laid = layoutAnchored({ ...options, anchor: rect(anchor), insets: insets(safeArea), leaving: laid }, panel);
		}
		expect([laid.x, laid.y, laid.x + laid.size.width, laid.y + laid.size.height]).toEqual(it.placed);
		expect(laid.origin.x).toBeCloseTo(it.origin[0]!, 3);
		expect(laid.origin.y).toBeCloseTo(it.origin[1]!, 3);
	});
});

describe('an arrow', () => {
	test.each(fixture.arrowInsets)('$why', ({ radius, content, inset, depth, ...arrow }) => {
		expect(arrowInset(radius ?? undefined, size(content), arrow)).toBeCloseTo(inset, 3);
		expect(arrowDepth(radius ?? undefined, size(content), arrow)).toBeCloseTo(depth, 3);
	});

	test.each(fixture.arrows)('$why', ({ placed, content, anchor, triangle, buried, radius, ...arrow }) => {
		const { x, y } = placed;
		const placement = { x, y, side: placed.side as ResolvedSide };
		same(arrowTriangle(placement, size(content), rect(anchor), arrow), triangle);
		same(arrowTriangle(placement, size(content), rect(anchor), arrow, arrowDepth(radius, size(content), arrow)), buried);
	});

	const pointer = { width: 14, height: 7, overlap: 1 };
	const panel = { width: 200, height: 100 };
	const [radius, top] = [22, 300];
	/** How far down the panel's edge is, `along` from its end. */
	const edge = (along: number) => top + (along >= radius ? 0 : radius - Math.sqrt(radius ** 2 - (radius - along) ** 2));
	const under = (along: number) => ({ left: 100 + along - 5, right: 100 + along + 5, top: 250, bottom: 290 });
	const placement = { x: 100, y: top, side: 'below' as ResolvedSide };

	test.each([12, 19.2, 22, 28, 40, 100, 178])('%f in from a corner, its flanks meet the panel’s edge, and are inside it below that', (along) => {
		const arrow = { ...pointer, inset: arrowInset(radius, panel, pointer) };
		const [left, tip, right] = arrowFlanks(placement, panel, under(along), arrow, radius) as [Point, Point, Point];
		expect(tip).toEqual({ x: 100 + Math.min(200 - arrow.inset, Math.max(arrow.inset, along)), y: top - 7 });
		const [, , base] = arrowTriangle(placement, panel, under(along), arrow, arrowDepth(radius, panel, pointer)) as [Point, Point, Point];
		// Each goes on into the panel by the overlap.
		expect(left.y - 1).toBeCloseTo(edge(left.x + 7 / 8 - 100), 1);
		expect(right.y - 1).toBeCloseTo(edge(200 - (right.x - 7 / 8 - 100)), 1);
		expect(base.y).toBeGreaterThanOrEqual(edge(base.x - 100));
	});

	/** By x, then y, as the fixture has them, whichever way round they are drawn. */
	function same(points: Point[], corners: number[][]) {
		const near = (value: number) => Math.round(value * 1000);
		const sorted = points.map(({ x, y }) => [near(x), near(y)] as const).sort((a, b) => a[0] - b[0] || a[1] - b[1]);
		expect(sorted).toHaveLength(corners.length);
		corners.forEach(([x, y], at) => {
			expect(Math.abs(sorted[at]![0] - x! * 1000)).toBeLessThanOrEqual(1);
			expect(Math.abs(sorted[at]![1] - y! * 1000)).toBeLessThanOrEqual(1);
		});
	}
});
