import { ease } from '../theme/motion.ts';

/** One control that stands beside the sheet: where it is in the row, and how big. */
export interface BeltControl {
	x: number;
	y: number;
	width: number;
	height: number;
}
/** Where it comes to, and by what share of the way it is there. */
export interface BeltPlan {
	x: number;
	y: number;
	end: number;
}
export interface BeltAround {
	/** Where the top of the safe area is. */
	safe: number;
	rowLeft: number;
	sheetLeft: number;
	sheetRight: number;
	toRight: boolean;
}

export const sideMargin = 16;
/** How far under the safe area a control waits before it goes round. */
export const besideHold = 4;
const sideStack = 8;
const frames = 64;

/** How far along its way out of the row and down the side one is, going round the corner at a square. */
export function alongTheBelt(across: number, down: number, end: number, t: number): [number, number] {
	const h = Math.abs(across);
	const length = h + Math.abs(down);
	if (length <= 0) return [0, 0];
	const u = length * ease([0.4, 0, 0.2, 1], Math.min(1, Math.max(0, t / end)));
	return u <= h ? [Math.sign(across) * u, 0] : [across, Math.sign(down) * (u - h)];
}

/**
 * Where each control ends beside the sheet. The nearest the side goes first, to
 * the foot of the stack, and no faster than it takes for the one behind it never
 * to run into it at the corner.
 */
export function planBelt(controls: readonly BeltControl[], { safe, rowLeft, sheetLeft, sheetRight, toRight }: BeltAround): BeltPlan[] {
	const order = controls.map((control, index) => ({ control, index })).sort((a, b) => (toRight ? b.control.x + b.control.width - a.control.x - a.control.width : a.control.x - b.control.x));
	const top = Math.min(...controls.map(({ y }) => y));
	let y = safe + sideMargin;
	const ways = order.map(({ control }) => ({
		control,
		fromX: rowLeft + control.x,
		fromY: safe + besideHold + control.y - top,
		x: toRight ? sheetRight + sideMargin : sheetLeft - sideMargin - control.width,
		y: 0,
	}));
	for (const way of ways.toReversed()) {
		way.y = y;
		y += way.control.height + sideStack;
	}
	const ends = (spread: number) => ways.map((_, i) => 1 - (ways.length - 1 - i) * spread);
	const clear = (end: number[]) => {
		for (let frame = 1; frame <= frames; frame++) {
			const at = ways.map((way, i) => {
				const [dx, dy] = alongTheBelt(way.x - way.fromX, way.y - way.fromY, end[i]!, frame / frames);
				return { left: way.fromX + dx, top: way.fromY + dy, ...way.control };
			});
			for (const [i, a] of at.entries()) {
				for (const b of at.slice(i + 1)) {
					const apart = a.left + a.width <= b.left + 0.5 || b.left + b.width <= a.left + 0.5 || a.top + a.height <= b.top + 0.5 || b.top + b.height <= a.top + 0.5;
					if (!apart) return false;
				}
			}
		}
		return true;
	};
	let end = ends(0);
	for (let step = 1; ways.length > 1 && !clear(end); step++) {
		const next = ends(step * 0.02);
		if (next[0]! < 0.4) break;
		end = next;
	}
	const plans: BeltPlan[] = [];
	for (const [i, { index }] of order.entries()) plans[index] = { x: ways[i]!.x, y: ways[i]!.y, end: end[i]! };
	return plans;
}
