import type { Shapes } from './generated/tokens.ts';

export interface SquareShapesOptions {
	/** One corner for everything, in pixels. */
	corner?: number;
	/** Whether what is round because of what it is, an avatar or a badge, stays round. */
	roundPills?: boolean;
	/** How the end of a drawn line is finished. */
	lineCap?: Shapes['lineCap'];
}

/** The roundest a checkbox's box gets. Any rounder and it is a circle, which is a radio button. */
const markMost = 6;

/**
 * The shapes of a square theme, in one call:
 *
 * ```svelte
 * <KontourTheme shapes={squareShapes({ corner: 4 })}>
 * ```
 *
 * Every shape has the same `corner`, pills and the ends of drawn lines among
 * them, because one round badge in a square app looks like a mistake.
 */
export function squareShapes({ corner = 0, roundPills = false, lineCap = 'butt' }: SquareShapesOptions = {}): Partial<Shapes> {
	return {
		extraSmall: corner,
		small: corner,
		medium: corner,
		large: corner,
		extraLarge: corner,
		capsule: corner,
		field: corner,
		pill: roundPills ? Infinity : corner,
		mark: Math.min(Math.max(corner, 0), markMost),
		lineCap,
	};
}
