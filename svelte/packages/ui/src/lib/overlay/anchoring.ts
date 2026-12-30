/**
 * Where a menu, a popover or a tooltip goes beside its anchor: Compose's
 * `Anchoring.kt`, held to the same answers by `design/fixtures/anchoring.json`.
 *
 * Nothing here touches the DOM. Every rectangle is in the overlay host's own
 * coordinates, and a place or a room is a whole pixel, rounded towards zero, so
 * a panel is never told of room that isn't there.
 */

/**
 * The side of its anchor an overlay prefers. It opens on another where it has
 * no room there. `start` and `end` follow the reading direction.
 */
export type OverlaySide = 'top' | 'bottom' | 'start' | 'end';

/** How an overlay lines up along the edge it sits on. */
export type OverlayAlignment = 'start' | 'centre' | 'end';

/** An `OverlaySide` once the reading direction is known. */
export type ResolvedSide = 'above' | 'below' | 'left' | 'right';

/** What a `DOMRect` has too. */
export interface Rect {
	/** From the left of the box it is measured in, in pixels. */
	left: number;
	/** From the top of the same box. */
	top: number;
	/** Where its right edge is, from the left of the box and not from its right. */
	right: number;
	/** Where its bottom edge is, from the top of the box. */
	bottom: number;
}

export interface Size {
	width: number;
	height: number;
}

export interface Point {
	x: number;
	y: number;
}

/** What each edge of the container is taken up by. Physical edges, because what they are compared with is. */
export type Insets = Rect;

/** What a panel may be measured against. A maximum is `Infinity` in a container with no end that way. */
export interface PanelBounds {
	minWidth: number;
	maxWidth: number;
	maxHeight: number;
}

export interface AnchoredPlacement extends Point {
	side: ResolvedSide;
}

const noInsets: Insets = { left: 0, top: 0, right: 0, bottom: 0 };

/**
 * The least room a side may have and still be opened on, unless a panel asks for
 * more. A panel's padding and a line of text: there is nothing to read in less.
 */
export const defaultMinimumPanel = 64;

/** Towards zero, as Kotlin's `toInt()`, and never the `-0` that `Math.trunc` can give. */
const whole = (value: number) => Math.trunc(value) + 0;
const clamp = (value: number, least: number, most: number) => Math.min(most, Math.max(least, value));

export function resolveSide(side: OverlaySide, rtl: boolean): ResolvedSide {
	if (side === 'top') return 'above';
	if (side === 'bottom') return 'below';
	return (side === 'start') === rtl ? 'right' : 'left';
}

const opposites = { above: 'below', below: 'above', left: 'right', right: 'left' } as const;

/** The side an overlay flips to. */
export const oppositeSide = (side: ResolvedSide): ResolvedSide => opposites[side];

/** Whether an overlay on this side opens up or down. */
export const isVertical = (side: ResolvedSide): boolean => side === 'above' || side === 'below';

/** How far each edge of a host is from the same edge of the window. Nothing where the host runs past it. */
export function edgesFromRoot(host: Rect, root: Size): Insets {
	const edge = (distance: number) => Math.max(0, Math.round(distance));
	return {
		left: edge(host.left),
		top: edge(host.top),
		right: edge(root.width - host.right),
		bottom: edge(root.height - host.bottom),
	};
}

/**
 * The part of the window's insets that reaches into a host. A phone's status bar
 * takes nothing off a card half-way down its page.
 */
export function insetsWithin(window: Insets, fromRoot: Insets): Insets {
	return {
		left: Math.max(0, window.left - fromRoot.left),
		top: Math.max(0, window.top - fromRoot.top),
		right: Math.max(0, window.right - fromRoot.right),
		bottom: Math.max(0, window.bottom - fromRoot.bottom),
	};
}

export interface Beside {
	anchor: Rect;
	container: Size;
	/** Between the anchor and the panel. */
	gap: number;
	/** The least there is between the panel and the container's edges, beyond the insets. */
	margin: number;
	insets?: Insets;
}

/**
 * The room beside the anchor. It doesn't depend on the panel, so a panel can be
 * measured against it rather than measured first and then made to fit.
 */
export function roomBeside(side: ResolvedSide, { anchor, container, gap, margin, insets = noInsets }: Beside): number {
	switch (side) {
		case 'above':
			return whole(anchor.top - margin - insets.top - gap);
		case 'below':
			return whole(container.height - margin - insets.bottom - anchor.bottom - gap);
		case 'left':
			return whole(anchor.left - margin - insets.left - gap);
		case 'right':
			return whole(container.width - margin - insets.right - anchor.right - gap);
	}
}

export interface PositionOptions extends Beside {
	content: Size;
	side: OverlaySide;
	alignment: OverlayAlignment;
	rtl: boolean;
	/** A side to stay on whatever the room: it has been chosen already, or the overlay is leaving. */
	keepSide?: ResolvedSide | undefined;
}

/**
 * Where a panel of a known size goes. It takes the other side if only that one
 * holds it, or the roomier if neither does, and then slides until it is inside
 * the container. Being lined up with the anchor, and even being clear of it, give
 * way to being on the screen.
 */
export function positionAnchored(options: PositionOptions): AnchoredPlacement {
	const { anchor, container, content, alignment, rtl, gap, margin, insets = noInsets } = options;
	const side = options.keepSide ?? sideFor(options);

	let x: number;
	let y: number;
	if (isVertical(side)) {
		const toLeft = alignment === (rtl ? 'end' : 'start');
		x = alignment === 'centre' ? (anchor.left + anchor.right - content.width) / 2 : toLeft ? anchor.left : anchor.right - content.width;
		y = side === 'above' ? anchor.top - gap - content.height : anchor.bottom + gap;
	} else {
		x = side === 'left' ? anchor.left - gap - content.width : anchor.right + gap;
		y =
			alignment === 'centre'
				? (anchor.top + anchor.bottom - content.height) / 2
				: alignment === 'start'
					? anchor.top
					: anchor.bottom - content.height;
	}

	// The lead wins where the content is larger than the container, so that its start is what shows.
	const shift = (value: number, lead: number, last: number) => Math.max(lead, Math.min(last, whole(value)));
	const [left, right] = [margin + insets.left, container.width - margin - insets.right - content.width];
	return {
		// Which is its right, read right to left.
		x: rtl && right < left ? right : shift(x, left, right),
		y: shift(y, margin + insets.top, container.height - margin - insets.bottom - content.height),
		side,
	};
}

function sideFor(options: PositionOptions): ResolvedSide {
	const { content } = options;
	const preferred = resolveSide(options.side, options.rtl);
	const opposite = oppositeSide(preferred);
	const needed = isVertical(preferred) ? content.height : content.width;
	const room = roomBeside(preferred, options);
	const across = roomBeside(opposite, options);
	return room < needed && (across >= needed || across > room) ? opposite : preferred;
}

/**
 * What the container leaves a panel, less its margins. The least width gives way
 * to it: a select as wide as a phone asks for a menu wider than there is room for.
 */
export function overlayBounds(container: Size, margin: number, minWidth: number, insets: Insets = noInsets): PanelBounds {
	const maxWidth = Math.max(0, container.width - margin * 2 - insets.left - insets.right);
	const maxHeight = Math.max(0, container.height - margin * 2 - insets.top - insets.bottom);
	return { minWidth: clamp(minWidth, 0, maxWidth), maxWidth, maxHeight };
}

/**
 * `bounds`, held to the room on one side, which the panel then scrolls within.
 * No room leaves them alone: a panel over its anchor can be read, and a sliver
 * beside it can't. A menu as wide as its field stays that wide.
 */
export function withinSideRoom(bounds: PanelBounds, room: number, vertical: boolean): PanelBounds {
	if (room <= 0) return bounds;
	if (vertical) return bounds.maxHeight === Infinity ? bounds : { ...bounds, maxHeight: Math.min(bounds.maxHeight, room) };
	return bounds.maxWidth === Infinity ? bounds : { ...bounds, maxWidth: Math.max(bounds.minWidth, Math.min(bounds.maxWidth, room)) };
}

/** What has to be known of a panel to choose its side. Each is asked only when it matters, as each is a layout. */
export interface PanelSizes {
	/** How tall it is at this width, with nothing scrolled away. CSS's `width: min(max-content, …)`. */
	heightAt(width: number): number;
	/** Its `min-content` width: its longest word. */
	narrowest(): number;
	/** Its `max-content` width: all of it on one line. */
	widest(): number;
}

/**
 * The first side the panel fits on without scrolling: the one asked for, its
 * opposite, and then the two across from it, the roomier first. For a tooltip,
 * which is read at a glance. `floor` keeps one from being wrapped down a sliver.
 */
export function sideWhereWhole(
	beside: Beside,
	preferred: ResolvedSide,
	bounds: PanelBounds,
	floor: number,
	panel: PanelSizes,
): { side: ResolvedSide; room: number } | undefined {
	const roomOn = (side: ResolvedSide) => roomBeside(side, beside);
	const across: ResolvedSide[] = isVertical(preferred) ? ['left', 'right'] : ['above', 'below'];
	across.sort((a, b) => roomOn(b) - roomOn(a));
	for (const side of [preferred, oppositeSide(preferred), ...across]) {
		const room = roomOn(side);
		if (room <= 0 || (across.includes(side) && room < floor)) continue;
		if (isVertical(side)) {
			if (panel.heightAt(bounds.maxWidth) <= room) return { side, room };
		} else {
			// A card with 74px beside its anchor isn't wrapped into it, whichever side was asked for.
			if (room < floor && panel.widest() > room) continue;
			const width = Math.min(room, bounds.maxWidth);
			if (panel.narrowest() <= width && panel.heightAt(width) <= bounds.maxHeight) return { side, room };
		}
	}
	return undefined;
}

/** A panel the host can measure. */
export interface Panel extends PanelSizes {
	/** Gives the panel these bounds and says how large it then is. */
	measure(bounds: PanelBounds): Size;
}

export interface AnchoredOptions extends Beside {
	side: OverlaySide;
	alignment: OverlayAlignment;
	rtl: boolean;
	/** How far an arrow stands out of the panel, which is set back by as much. */
	arrowHeight?: number;
	/** For a list as wide as its field. */
	minWidth?: number;
	/** The least room a side may have and still be the one opened on. A panel smaller than it needs only its own size. */
	minimumPanel?: number;
	/** Opens on any side the whole panel fits before scrolling it on the one asked for. */
	fitWhole?: boolean;
	/**
	 * What this last returned, once the overlay is leaving. It keeps its side and
	 * its size, or a menu flipped above for the keyboard jumps back under its field
	 * as the two go together.
	 */
	leaving?: AnchoredLayout | undefined;
	/**
	 * What this last returned, while the overlay is showing. Its side is kept while
	 * only what is in it changes, or a panel that grows goes under its anchor for as
	 * long as it fits whole there, and back once it doesn't. Where the side has less
	 * than the least room for what is in it now, or anything else has changed, the
	 * side is chosen again.
	 */
	showing?: AnchoredLayout | undefined;
}

export interface AnchoredLayout extends AnchoredPlacement {
	size: Size;
	/** What the panel was measured against. */
	bounds: PanelBounds;
	/** What its side was chosen for. */
	place: Beside & { preferred: ResolvedSide };
	/** What it grows out of, as shares of the container: the middle of the anchor. */
	origin: Point;
}

/** All of it in order: which side, how large the panel may be there, and where it goes. */
export function layoutAnchored(options: AnchoredOptions, panel: Panel): AnchoredLayout {
	const { anchor, container, margin, insets, leaving, showing, fitWhole = false, minimumPanel = defaultMinimumPanel } = options;
	const beside: Beside = { anchor, container, margin, insets: insets ?? noInsets, gap: options.gap + whole(options.arrowHeight ?? 0) };
	const preferred = resolveSide(options.side, options.rtl);
	const place = { ...beside, preferred };
	let bounds = leaving?.bounds;
	let keepSide = leaving?.side;

	if (!bounds) {
		const all = overlayBounds(container, margin, options.minWidth ?? 0, insets);
		const vertical = isVertical(preferred);
		const room = roomBeside(preferred, beside);
		const across = roomBeside(oppositeSide(preferred), beside);
		const wantsMore = minimumPanel > defaultMinimumPanel;
		const natural =
			wantsMore || (!fitWhole && across > room) ? (vertical ? panel.heightAt(all.maxWidth) : panel.widest()) : undefined;
		const floor = wantsMore && natural !== undefined ? clamp(natural, defaultMinimumPanel, minimumPanel) : minimumPanel;

		const kept = !fitWhole && showing && samePlace(showing.place, place) ? showing.side : undefined;
		const keptRoom = kept ? roomBeside(kept, beside) : 0;

		const fits = fitWhole ? sideWhereWhole(beside, preferred, all, floor, panel) : undefined;
		if (fits) {
			keepSide = fits.side;
			bounds = withinSideRoom(all, fits.room, isVertical(fits.side));
		} else if (kept && keptRoom >= floor) {
			keepSide = kept;
			bounds = withinSideRoom(all, keptRoom, isVertical(kept));
		} else if (!fitWhole && natural !== undefined && natural > room && natural <= across) {
			// Cut short on the side asked for, and whole on the other.
			keepSide = oppositeSide(preferred);
			bounds = withinSideRoom(all, across, vertical);
		} else {
			bounds = withinSideRoom(all, room >= floor ? room : across >= floor ? across : 0, vertical);
		}
	}

	const size = panel.measure(bounds);
	const placement = positionAnchored({ ...options, ...beside, content: size, keepSide });
	return { ...placement, size, bounds, place, origin: growthOrigin(anchor, container, size) };
}

function samePlace(one: AnchoredLayout['place'], other: AnchoredLayout['place']): boolean {
	const sameRect = (a: Rect, b: Rect) => a.left === b.left && a.top === b.top && a.right === b.right && a.bottom === b.bottom;
	return (
		one.preferred === other.preferred &&
		one.gap === other.gap &&
		one.margin === other.margin &&
		one.container.width === other.container.width &&
		one.container.height === other.container.height &&
		sameRect(one.anchor, other.anchor) &&
		sameRect(one.insets ?? noInsets, other.insets ?? noInsets)
	);
}

function growthOrigin(anchor: Rect, container: Size, content: Size): Point {
	const share = (middle: number, extent: number, fallback: number) =>
		clamp(middle / Math.max(1, extent === Infinity ? fallback : extent), 0, 1);
	return {
		x: share((anchor.left + anchor.right) / 2, container.width, content.width),
		y: share((anchor.top + anchor.bottom) / 2, container.height, content.height),
	};
}
