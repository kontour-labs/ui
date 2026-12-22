import { getContext, setContext } from 'svelte';
import type { BorderStroke, Colour, Shape } from '../../theme/css.ts';
import { ease, springAt, type Tween } from '../../theme/motion.ts';
import type { Spring } from '../../theme/generated/tokens.ts';
import type { FabSize } from './fab.ts';

/**
 * How a `FabMenu`'s items are arranged round the button they came out of.
 *
 * - `vertical`: a column, nearest first, with room for a label beside each.
 * - `horizontal`: a row, with the labels above it and turned.
 * - `fan`: a quarter of a circle. The showiest, with the least room: a label at
 *   a diagonal has nowhere to go that isn't over the next item.
 */
export type FabMenuLayout = 'vertical' | 'horizontal' | 'fan';

/**
 * What is behind something that is over the page.
 *
 * - `none`: nothing. The page is as it was, and can still be used.
 * - `transparent`: nothing that is seen, but a press anywhere outside closes.
 * - `dimmed`: the same, with the page darkened.
 */
export type ScrimStyle = 'none' | 'transparent' | 'dimmed';

export interface Point {
	x: number;
	y: number;
}

/** Between the button and the first item, and between items. */
export const gap = 12;
/** Between an item and its label. */
export const labelGap = 12;
/** How close an item may come to the edge of the window. */
export const screenMargin = 16;
/**
 * How long each item waits after the one before it. Enough that each is felt
 * landing by itself, and that the eye follows a wave outward.
 */
export const stagger = 50;

export interface FabMenuRoom {
	layout: FabMenuLayout;
	count: number;
	/** The middle of the button, and the size of what the menu may open into. */
	centre: Point;
	width: number;
	height: number;
	anchorRadius: number;
	/** How much room an item takes up, which for a finger is more than it looks. */
	footprint: number;
}

export interface FabMenuGeometry {
	/** Where each item goes, from the middle of the button. */
	points: Point[];
	/** Whether a label goes to the left of its item. */
	labelOnLeft: boolean;
}

/**
 * Where everything goes, from where the button is in the window: one in the
 * bottom corner opens up, and nothing has to be told which corner it is in.
 *
 * Up and to the left wherever the run fits there, and only otherwise to
 * whichever side has more room. Going by the side with more room alone would turn
 * the menu over as the page scrolled its button past the middle of the window.
 *
 * A run longer than its room is closed up, never piled up: the first still clears
 * the button, and the rest divide what is left.
 */
export function fabMenuGeometry({ layout, count, centre, width, height, anchorRadius, footprint }: FabMenuRoom): FabMenuGeometry {
	const half = footprint / 2;
	const clearance = anchorRadius + gap + half;
	const up = centre.y - screenMargin;
	const down = height - screenMargin - centre.y;
	const left = centre.x - screenMargin;
	const right = width - screenMargin - centre.x;

	const quarter = Math.PI / 2;
	// Wide enough that neighbours on the arc don't touch, so more of them make a larger fan.
	const wanted = count > 1 ? Math.max(((footprint + gap) * (count - 1)) / quarter, clearance) : clearance;
	const needed = layout === 'fan' ? wanted + half : clearance + (count - 1) * (footprint + gap) + half;

	const upward = up >= needed || up >= down;
	const leftward = left >= needed || left >= right;
	const alongY = upward ? up : down;
	const alongX = leftward ? left : right;
	const [signX, signY] = [leftward ? -1 : 1, upward ? -1 : 1];

	const run = (room: number): number[] => {
		const reach = Math.max(0, room - half);
		const first = Math.min(clearance, reach);
		const step = count > 1 ? Math.min(footprint + gap, (reach - first) / (count - 1)) : 0;
		return Array.from({ length: count }, (_, index) => first + index * step);
	};

	let points: Point[];
	if (layout === 'vertical') points = run(alongY).map((at) => ({ x: 0, y: signY * at }));
	else if (layout === 'horizontal') points = run(alongX).map((at) => ({ x: signX * at, y: 0 }));
	else {
		const radius = Math.min(wanted, Math.max(0, Math.min(alongY, alongX) - half));
		points = Array.from({ length: count }, (_, index) => {
			const angle = quarter * (count > 1 ? index / (count - 1) : 0.5);
			return { x: signX * Math.sin(angle) * radius, y: signY * Math.cos(angle) * radius };
		});
	}
	return { points, labelOnLeft: left >= right };
}

/**
 * How far a turned label has to move along to stay in the window. Turned by 45°
 * about its bottom corner, one `w` by `h` reaches `w / √2` the way it reads and
 * `h / √2` back the other way.
 */
export function turnedLabelShift(x: number, label: { width: number; height: number }, width: number, rtl: boolean): number {
	const ahead = label.width * Math.SQRT1_2;
	const behind = label.height * Math.SQRT1_2;
	const low = screenMargin + (rtl ? ahead : behind);
	const high = Math.max(low, width - screenMargin - (rtl ? behind : ahead));
	return Math.min(high, Math.max(low, x)) - x;
}

/**
 * When an item is felt to land, in milliseconds after it sets off: at 85% of the
 * way, because a haptic reaches the hand a little after it is asked for.
 */
export function landingTime(movement: Spring | Tween): number {
	const at = (ms: number) => ('duration' in movement ? ease(movement.easing, ms / movement.duration) : springAt(movement, ms / 1000));
	let ms = 0;
	while (ms < 3000 && at(ms) < 0.85) ms += 4;
	return ms;
}

/** The `index`th landing: each a little softer than the one before, to a floor. */
export const landingStrength = (index: number): number => Math.max(0.6, 1 - 0.1 * index);

/** What a menu tells each of its items. */
export interface FabMenuContext {
	readonly size: FabSize;
	readonly shape: Shape;
	readonly containerColour: Colour;
	readonly contentColour: Colour;
	readonly border: BorderStroke | null;
	readonly showLabels: boolean;
	readonly layout: FabMenuLayout;
	/** Where an item is, and where its label goes. */
	place(item: HTMLElement | undefined): { index: number; last: number; point: Point; labelOnLeft: boolean; labelRoom: number; centre: Point; width: number };
	dismiss(): void;
}

const key = Symbol('kontour-fab-menu');

export function provideFabMenu(menu: FabMenuContext): void {
	setContext(key, menu);
}

export function useFabMenu(): FabMenuContext {
	const menu = getContext<FabMenuContext | undefined>(key);
	if (!menu) throw new Error('A FabMenuItem goes in a FabMenu, which says where it goes and closes when it is pressed.');
	return menu;
}
