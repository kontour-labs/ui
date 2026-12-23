/** What a wheel that opens out of a field is told. Every place is in the overlay host's own coordinates. */
export interface WheelPanelMeasure {
	field: { top: number; bottom: number };
	/** Between what the window's edges leave, with a margin. */
	room: { top: number; bottom: number };
	/** How tall a row of the wheel is, and the padding over and under them all. */
	row: number;
	padding: number;
	/** How many rows there are each side of the middle one, opened about the field. */
	reach: number;
	/** How far open it is, from 0 to 1. */
	progress: number;
	/** Which way it opened, once it has. */
	opening?: WheelOpening;
}

/** With its rows about the field's value, or to one side of it, with a sliver of the next on the other. */
export type WheelOpening = 'about' | 'below' | 'above';

export interface WheelPanelLayout {
	opening: WheelOpening;
	top: number;
	height: number;
	/** Where the wheel is in the panel, which is a window onto it. */
	wheel: number;
}

/** How much of the next row is seen on the side it didn't open to. */
export const peek = 0.5;

/**
 * Where an open wheel goes: its middle row on the field's value, and as many
 * rows each side as there is room for. Near an edge of the window it opens away
 * from that edge instead, and only where neither side has the room does it move
 * off the field.
 */
export function layoutWheelPanel({ field, room, row, padding, reach, progress, opening: opened }: WheelPanelMeasure): WheelPanelLayout {
	const centre = (field.top + field.bottom) / 2;
	const about = reach * row + padding;
	const far = reach * 2 * row + padding;
	const near = row * peek;
	const below = room.bottom - (centre + row / 2);
	const above = centre - row / 2 - room.top;

	const choose = (): WheelOpening => {
		if (above >= about && below >= about) return 'about';
		if (below >= far) return 'below';
		if (above >= far) return 'above';
		return below >= above ? 'below' : 'above';
	};
	const opening = opened ?? choose();
	const [over, under] = { about: [about, about], below: [near, far], above: [far, near] }[opening] as [number, number];
	const [top, bottom] = [centre - row / 2 - over, centre + row / 2 + under];
	const shift = top < room.top ? room.top - top : bottom > room.bottom ? Math.max(room.bottom - bottom, room.top - top) : 0;

	const between = (from: number, to: number) => from + (to - from) * progress;
	const panelTop = between(field.top, top + shift);
	const wheelHeight = row * (reach * 4 + 1) + padding * 2;
	return {
		opening,
		top: Math.round(panelTop),
		height: Math.max(0, Math.round(between(field.bottom, bottom + shift) - panelTop)),
		wheel: Math.round(centre + shift - wheelHeight / 2 - panelTop),
	};
}
