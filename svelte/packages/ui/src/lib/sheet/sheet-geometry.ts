import type { Insets } from '../overlay/anchoring.ts';

const clamp = (value: number, least: number, most: number) => Math.min(Math.max(value, least), most);

/** What a sheet's place on the screen is worked out from: where it would be flush with the bottom, and how far it stands off it. */
export interface SheetPlace {
	/** Its top edge, from the top of its container, before any margin. */
	raw: number;
	container: number;
	floating: boolean;
	/** The margin a floating one keeps. */
	margin: Insets;
	/** The top edge at the lowest place it rests, or `NaN`. */
	lowest: number;
	/** How far a floating one has become one that is flush with the edges, from 0 to 1. */
	edgeness: number;
}

/** How far off the bottom it stands. Nothing at the bottom of the window, or a sheet would come in already lifted. */
export function floatingLift({ raw, container, floating, margin, lowest, edgeness }: SheetPlace): number {
	if (!floating || margin.bottom <= 0) return 0;
	const kept = 1 - edgeness;
	if (Number.isNaN(lowest) || container <= lowest) return margin.bottom * kept;
	return margin.bottom * clamp((container - raw) / (container - lowest), 0, 1) * kept;
}

/** Where its top edge is drawn. */
export function sheetTop(place: SheetPlace): number {
	if (!place.floating) return place.raw;
	return Math.max(place.raw - floatingLift(place), place.margin.top * (1 - place.edgeness));
}

/** How tall a floating one is drawn: down to its margin, and no shorter than at its lowest as it leaves. */
export function floatingHeight(place: SheetPlace): number {
	const { raw, container, margin, lowest } = place;
	if (Number.isNaN(lowest) || raw <= lowest) return clamp(container - floatingLift(place) - sheetTop(place), 0, container);
	return clamp(container - margin.bottom - Math.max(lowest - margin.bottom, margin.top), 0, container);
}

/** How far down what is in a sheet starts, to be clear of a notch the sheet has reached. */
export const topShift = (inset: number, top: number): number => clamp(inset - top, 0, Math.max(0, inset));

/**
 * The margin of something floating: `margin` from the edge of the window, with a
 * home indicator under it and not in it, so that it is as far from the bottom as
 * it looks to be from the sides. Clear of a keyboard.
 */
export function floatingMargin(insets: Insets, handle: number, margin: number): Insets {
	const { left, top, right, bottom } = insets;
	const cleared = bottom <= handle ? 0 : bottom < handle * 2 ? 2 * (bottom - handle) : bottom;
	return { left: Math.max(margin, left), top: Math.max(margin, top), right: Math.max(margin, right), bottom: margin + cleared };
}
