import { px, type Point, type Rect } from './paths.ts';

/** Below this a corner can't be seen, and above that a sector is the whole circle, with no corners to round. */
const [leastCorner, wholeTurn] = [0.5, 359.9];
const radians = (degrees: number) => (degrees * Math.PI) / 180;
const degrees = (turn: number) => (turn * 180) / Math.PI;
/** The hole's radius: never the whole of the circle. */
export const holeOf = (radius: number, innerRadius: number): number => radius * Math.min(0.95, Math.max(0, innerRadius));

/**
 * Where each part of a sector chart is, for finding the one under a pointer and
 * placing what a screen reader reads: from the top, clockwise or, with a
 * `direction` of -1, anticlockwise. By the shares it is on its way to, since a press
 * is aimed at where a sector is going.
 */
export class SectorGeometry {
	readonly #fractions: readonly number[];
	readonly #innerRadius: number;
	readonly #direction: number;

	constructor(fractions: readonly number[], innerRadius: number, direction: number) {
		this.#fractions = fractions;
		this.#innerRadius = innerRadius;
		this.#direction = direction;
	}

	/** The part under a point, and nothing for the hole or outside the circle, which is in the middle of the box. */
	partAt({ x, y }: Point, width: number, height: number): number | undefined {
		if (width <= 0 || height <= 0) return undefined;
		const radius = Math.min(width, height) / 2;
		const [dx, dy] = [x - width / 2, y - height / 2];
		const distance = Math.hypot(dx, dy);
		if (distance > radius || distance < holeOf(radius, this.#innerRadius)) return undefined;
		const turned = (degrees(Math.atan2(dy, dx)) + 90) * this.#direction;
		const along = (((turned % 360) + 360) % 360) / 360;
		let end = 0;
		const index = this.#fractions.findIndex((fraction) => along < (end += fraction));
		return index < 0 ? undefined : index;
	}

	/** A box round the middle of each part's band. */
	boxes(width: number, height: number): Rect[] {
		const radius = Math.min(width, height) / 2;
		const hole = holeOf(radius, this.#innerRadius);
		const half = Math.max(radius - hole, 1) / 2;
		const reach = (hole + radius) / 2;
		let start = 0;
		return this.#fractions.map((fraction) => {
			const middle = radians(-90 + (start + fraction / 2) * 360 * this.#direction);
			start += fraction;
			const [x, y] = [width / 2 + reach * Math.cos(middle), height / 2 + reach * Math.sin(middle)];
			return { left: x - half, right: x + half, top: y - half, bottom: y + half };
		});
	}
}

/** So far round a circle, from the angle given. */
export const around = ({ x, y }: Point, angle: number, distance: number): Point => ({ x: x + distance * Math.cos(radians(angle)), y: y + distance * Math.sin(radians(angle)) });

const write = ({ x, y }: Point) => `${px(x)} ${px(y)}`;
/** To the end of a turn round a circle from `start`. A long one in halves, since an arc that ends where it starts is drawn as nothing. */
function arc(centre: Point, radius: number, start: number, sweep: number): string {
	const parts = Math.abs(sweep) > 180 ? 2 : 1;
	const way = sweep < 0 ? 0 : 1;
	return Array.from({ length: parts }, (_, i) => `A${px(radius)} ${px(radius)} 0 0 ${way} ${write(around(centre, start + (sweep * (i + 1)) / parts, radius))}`).join('');
}

/**
 * A sector of a ring from `start` through `sweep` degrees, each corner where an edge
 * meets an arc rounded: less where the sector is too thin or the ring too narrow to
 * take it, and not at the centre of a pie, where its edges meet each other.
 */
export function sectorPath(centre: Point, radius: number, hole: number, start: number, sweep: number, corner = 0): string {
	const reach = Math.sin(radians(Math.min(90, Math.abs(sweep) / 2)));
	let r = Math.min(corner, (radius - hole) / 2, (radius * reach) / (1 + reach));
	if (hole > 0 && reach < 1) r = Math.min(r, (hole * reach) / (1 - reach));
	const end = start + sweep;
	if (r < leastCorner || Math.abs(sweep) >= wholeTurn) {
		const outer = `${write(around(centre, start, radius))}${arc(centre, radius, start, sweep)}`;
		return hole > 0 ? `M${outer}L${write(around(centre, end, hole))}${arc(centre, hole, end, -sweep)}Z` : `M${write(centre)}L${outer}Z`;
	}
	const way = sweep < 0 ? -1 : 1;
	const fillet = (to: Point) => `A${px(r)} ${px(r)} 0 0 ${way > 0 ? 1 : 0} ${write(to)}`;
	// A corner's circle is r inside the arc, and meets the edge where it is r from it.
	const turn = way * degrees(Math.asin(r / (radius - r)));
	const along = Math.sqrt((radius - r) ** 2 - r * r);
	const outer = `M${write(around(centre, start, along))}${fillet(around(centre, start + turn, radius))}${arc(centre, radius, start + turn, sweep - 2 * turn)}${fillet(around(centre, end, along))}`;
	if (hole <= 0) return `${outer}L${write(centre)}Z`;
	const innerTurn = way * degrees(Math.asin(r / (hole + r)));
	const innerAlong = Math.sqrt((hole + r) ** 2 - r * r);
	return `${outer}L${write(around(centre, end, innerAlong))}${fillet(around(centre, end - innerTurn, hole))}${arc(centre, hole, end - innerTurn, -(sweep - 2 * innerTurn))}${fillet(around(centre, start, innerAlong))}Z`;
}
