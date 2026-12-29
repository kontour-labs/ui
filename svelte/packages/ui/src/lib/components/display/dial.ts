import type { Colour } from '../../theme/css.ts';
import { colourValue } from '../../theme/css.ts';
import { clamp } from '../../interaction/clamp.ts';
import type { ScaleColours } from './scale-colours.ts';

/** A dial's colours. Any left out is the theme's. */
export interface DialColours {
	/** The filled part of the arc. */
	indicator: ScaleColours;
	/** The rest of it. */
	track: Colour;
	/** The marks along the scale. */
	tick: Colour;
	/** The words at the ticks. */
	tickLabel: Colour;
	/** The hand of a gauge, and the notch on a knob. */
	needle: Colour;
	/** A thumb on the arc, and a knob's face. */
	thumb: Colour;
	/** The line round it. */
	thumbRing: Colour;
	/** The capsule behind what is written in the middle, where it is asked for. */
	contentBackground: Colour;
}

export const dialColours = (colours: Partial<DialColours> | undefined): Record<string, string | undefined> => ({
	'--_track': colourValue(colours?.track),
	'--_tick': colourValue(colours?.tick),
	'--_tick-label': colourValue(colours?.tickLabel),
	'--_needle': colourValue(colours?.needle),
	'--_thumb': colourValue(colours?.thumb),
	'--_thumb-ring': colourValue(colours?.thumbRing),
	'--_content-background': colourValue(colours?.contentBackground),
});

// The rest is shared by the dials, and is not the library's API.

export interface Point {
	x: number;
	y: number;
}

/** Where things are round a dial. Degrees go clockwise from three o'clock, as they do in SVG. */
export class DialGeometry {
	readonly start: number;
	readonly sweep: number;

	/** The gap is at the bottom, whatever the sweep. */
	constructor(
		readonly centre: number,
		readonly radius: number,
		sweep: number,
	) {
		this.sweep = clamp(sweep, 30, 360);
		this.start = 90 + (360 - this.sweep) / 2;
	}

	angleAt(fraction: number): number {
		return this.start + this.sweep * fraction;
	}

	pointAt(fraction: number, radius = this.radius): Point {
		const radians = (this.angleAt(fraction) * Math.PI) / 180;
		return { x: this.centre + Math.cos(radians) * radius, y: this.centre + Math.sin(radians) * radius };
	}

	/** The path of the arc between two places. In halves, because the ends of a whole turn are one point, and an arc between them is nothing. */
	arc(from: number, to: number): string {
		const middle = (from + to) / 2;
		const point = (at: number) => {
			const { x, y } = this.pointAt(at);
			return `${round(x)} ${round(y)}`;
		};
		const { radius } = this;
		return `M${point(from)}A${radius} ${radius} 0 0 1 ${point(middle)}A${radius} ${radius} 0 0 1 ${point(to)}`;
	}
}

const round = (value: number) => Math.round(value * 1000) / 1000;
