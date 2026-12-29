/** Which side of an item a bar is pinned to. `start` and `end` follow the reading direction. */
export type IndicatorEdge = 'top' | 'bottom' | 'start' | 'end';

/**
 * How the marker is sized and placed against the item it marks, in pixels:
 *
 * - `'fill'`: exactly the item. A segmented control, a drawer's row.
 * - `{ inset }`: the item, less this much on each side, or on each axis.
 * - `{ width, height }`: a set size, centred across the item. `verticalBias` is
 *   where in its height: `0.5`, the middle, unless it says; `0` is the top, for
 *   a marker that belongs on an icon with a label under it.
 * - `{ edge, thickness }`: a bar along one side, drawn in by `inset` at its ends.
 */
export type IndicatorSizing =
	| 'fill'
	| { inset: number | { horizontal: number; vertical: number } }
	| { width: number; height: number; verticalBias?: number }
	| { edge: IndicatorEdge; thickness: number; inset?: number };

/** Pixels from the group's own corner. */
export interface Rect {
	left: number;
	top: number;
	width: number;
	height: number;
}

/** Where the marker goes for an item at `item`. The stylesheet of `SelectionIndicatorBox` says the same, in CSS. */
export function resolveIndicatorBounds(sizing: IndicatorSizing, item: Rect, rightToLeft: boolean): Rect {
	if (sizing === 'fill') return item;
	if ('edge' in sizing) {
		const { edge, thickness, inset = 0 } = sizing;
		if (edge === 'top' || edge === 'bottom') {
			const top = edge === 'top' ? item.top : item.top + item.height - thickness;
			return { left: item.left + inset, top, width: item.width - inset * 2, height: thickness };
		}
		const left = (edge === 'start') !== rightToLeft ? item.left : item.left + item.width - thickness;
		return { left, top: item.top + inset, width: thickness, height: item.height - inset * 2 };
	}
	if ('inset' in sizing) {
		const { horizontal, vertical } = bothInsets(sizing.inset);
		// Never past the middle, or an item smaller than its insets turns inside out.
		const x = Math.min(horizontal, item.width / 2);
		const y = Math.min(vertical, item.height / 2);
		return { left: item.left + x, top: item.top + y, width: item.width - x * 2, height: item.height - y * 2 };
	}
	const { width, height, verticalBias = 0.5 } = sizing;
	return { left: item.left + (item.width - width) / 2, top: item.top + (item.height - height) * verticalBias, width, height };
}

const bothInsets = (inset: number | { horizontal: number; vertical: number }) =>
	typeof inset === 'number' ? { horizontal: inset, vertical: inset } : inset;

/** What the stylesheet needs to put the marker there on its own: which rule, and its numbers. */
export function sizingAttributes(sizing: IndicatorSizing): { rule: string; variables: Partial<Record<'x' | 'y' | 'width' | 'height' | 'bias' | 'thickness' | 'inset', string>> } {
	const pixels = (value: number) => `${value}px`;
	if (sizing === 'fill') return { rule: 'inset', variables: {} };
	if ('edge' in sizing) {
		return { rule: sizing.edge, variables: { thickness: pixels(sizing.thickness), inset: pixels(sizing.inset ?? 0) } };
	}
	if ('inset' in sizing) {
		const { horizontal, vertical } = bothInsets(sizing.inset);
		return { rule: 'inset', variables: { x: pixels(horizontal), y: pixels(vertical) } };
	}
	return {
		rule: 'fixed',
		variables: { width: pixels(sizing.width), height: pixels(sizing.height), bias: String(sizing.verticalBias ?? 0.5) },
	};
}

/** Where the marker reaches toward before it goes: a finger dragging it, or an item being pressed. */
export interface IndicatorReach {
	/** Pixels from the group's corner. Left out, the reach is along the other axis alone. */
	x?: number;
	y?: number;
	/** The share of the distance it leans. */
	pull: number;
	/** Whether the distance counts for at most the marker's own length, so that a press on the far end is a nudge and not a trip. */
	withinSpan?: boolean;
}

/** What the box and its marker know about each other. For the library's own controls: see `indicatorParts`. */
export interface IndicatorParts {
	/** Where the marker is now, travelling or not, from the group's corner. Not observed: read it where you draw. */
	drawn: () => Rect;
	/** Leans the marker, or lets it go. A `key` says whose reach it is, so that only its owner's release lets it go. */
	reach: (to: IndicatorReach | undefined, key?: string) => void;
}

/** The parts of a state, which an app has no need of. */
export let indicatorParts: (state: SelectionIndicatorState) => IndicatorParts;

/**
 * Where a group's marker is, and where it is going.
 *
 * `SelectionIndicatorBox` makes one for itself. Give it one to share it with a
 * control that draws something of its own from the marker.
 */
export class SelectionIndicatorState {
	#parts: IndicatorParts = { drawn: () => ({ left: 0, top: 0, width: 0, height: 0 }), reach: () => {} };

	static {
		indicatorParts = (state) => state.#parts;
	}
}

/**
 * Marks an element as one of the items of the `SelectionIndicatorBox` round it,
 * however deep, and says whether it is the chosen one. Spread it:
 *
 * ```svelte
 * <button {...selectionIndicatorItem(tab.id, tab.id === current)}>
 * ```
 *
 * Attributes and not an attachment, because the server has to write them for the
 * marker to be in its place before JavaScript. Outside a box they do nothing.
 *
 * `key` is which item it is. A new one means that the selection moved, and the
 * marker travels; the same one somewhere else means that the page changed shape,
 * and the marker is simply there.
 *
 * @param key Which item this is. It has to stay the same for as long as it is that item, so not its place in the list.
 * @param selected Whether this is the item to mark.
 */
export function selectionIndicatorItem(key: string | number, selected: boolean): Record<string, string | undefined> {
	return { 'data-k-indicator-item': String(key), 'data-k-indicator-selected': selected ? '' : undefined };
}

/** The most a marker stretches as it leans, as a share of its own length. */
const mostStretch = 0.2;
/** How far toward a pressed item it leans: a promise of where it is about to go, and not the trip. */
export const anticipationPull = 0.12;

export interface Lean {
	across: boolean;
	/** Pixels, along x where it is `across` and y where it isn't. */
	by: number;
	stretch: number;
}

/** How a marker at `live` leans toward `reach`, by `engaged` of it, inside a group of this size. */
export function leanOf(live: Rect, width: number, height: number, reach: IndicatorReach, engaged: number): Lean | undefined {
	const dx = reach.x === undefined ? 0 : reach.x - (live.left + live.width / 2);
	const dy = reach.y === undefined ? 0 : reach.y - (live.top + live.height / 2);
	const across = Math.abs(dx) >= Math.abs(dy);
	const [span, start, room, distance] = across ? [live.width, live.left, width, dx] : [live.height, live.top, height, dy];
	if (span <= 0) return undefined;
	const counted = reach.withinSpan ? Math.max(-span, Math.min(span, distance)) : distance;
	// Never past the group's own edges.
	const by = Math.max(-start, Math.min(Math.max(room - start - span, -start), counted * reach.pull * engaged));
	return { across, by, stretch: 1 + Math.min(Math.abs(by) / span, mostStretch) };
}

/** Where a marker laid out at `rect` is drawn while it leans. It stretches from the edge it is leaving. */
export function leant(rect: Rect, { across, by, stretch }: Lean): Rect {
	const grown = (length: number) => (by < 0 ? length * (1 - stretch) : 0);
	return across
		? { ...rect, left: rect.left + by + grown(rect.width), width: rect.width * stretch }
		: { ...rect, top: rect.top + by + grown(rect.height), height: rect.height * stretch };
}
