import { radiusValue, type Shape } from '../theme/css.ts';
import { shapeAliases, type Corner, type ShapeName, type Shapes } from '../theme/generated/tokens.ts';

/** Which edge a side sheet comes in from, by the reading direction. */
export type SheetSide = 'start' | 'end';

const names = ['border-start-start-radius', 'border-start-end-radius', 'border-end-end-radius', 'border-end-start-radius'];
const kept: Record<string, readonly number[]> = { top: [1, 1, 0, 0], leading: [1, 0, 0, 1] };

/** A shape's four corners, round from the top at the start. */
function cornersOf(shape: Shape, own: Partial<Shapes>): string[] {
	const given = own[shape as ShapeName] as Corner | undefined;
	if (Array.isArray(given)) return given.map((each) => radiusValue(each as number)!);
	const alias = given === undefined ? shapeAliases[shape as ShapeName] : undefined;
	const which = alias?.corners && kept[alias.corners];
	if (alias && which) return which.map((keep) => (keep ? radiusValue(alias.from)! : '0'));
	const [a = '0', b = a, c = a, d = b] = listed(radiusValue(shape)!);
	return [a, b, c, d];
}

/** A list in CSS, split at the spaces that aren't inside brackets. */
function listed(value: string): string[] {
	const out = [''];
	let depth = 0;
	for (const each of value.trim()) {
		depth += each === '(' ? 1 : each === ')' ? -1 : 0;
		if (each !== ' ' || depth > 0) out[out.length - 1] += each;
		else if (out.at(-1)) out.push('');
	}
	return out;
}

/**
 * The corners of a sheet at `side`, whose shape is written for the end. By the
 * reading direction and turned round for the start, so that what is rounded is
 * always what faces the page. `own` is what the theme's shapes have been changed to.
 */
export function sideCorners(shape: Shape, side: SheetSide, own: Partial<Shapes> = {}): Record<string, string> {
	const [a, b, c, d] = cornersOf(shape, own);
	const corners = side === 'end' ? [a, b, c, d] : [b, a, d, c];
	return Object.fromEntries(names.map((name, at) => [name, corners[at]!]));
}
