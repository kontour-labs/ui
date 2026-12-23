import type { FillPattern, PatternDirection } from '@kontour-labs/ui';

/** One repeat of a pattern, to fill an SVG shape with: `fillPattern`'s own, which is for an element's background. */
export interface PatternTile {
	width: number;
	height: number;
	/** Lines to stroke. */
	lines?: string;
	/** How heavy, where the pattern says: the theme's otherwise. */
	weight?: number;
	dots?: { at: readonly (readonly [x: number, y: number])[]; size?: number };
	/** SVG of an app's own. */
	markup?: string;
}

const named: Record<Extract<FillPattern, string>, Exclude<FillPattern, string> | undefined> = {
	solid: undefined,
	diagonal: { lines: ['rising'] },
	reverseDiagonal: { lines: ['falling'] },
	horizontal: { lines: ['horizontal'] },
	vertical: { lines: ['vertical'] },
	crossHatch: { lines: ['rising', 'falling'] },
	grid: { lines: ['horizontal', 'vertical'] },
	dots: { dots: 'auto' },
};

/** Compose's `FillPatternDefaults.Spacing`, and the tightest a pattern may be before it is a smear. */
const [usual, tightest] = [7, 3];

export function tileOf(pattern: FillPattern): PatternTile | undefined {
	const drawn = typeof pattern === 'string' ? named[pattern] : pattern;
	if (!drawn) return undefined;
	if ('tile' in drawn) return { width: drawn.width, height: drawn.height, markup: drawn.tile };
	const size = Math.max(tightest, drawn.spacing ?? usual);
	const half = size / 2;
	if ('dots' in drawn) {
		// The second of a staggered pair is at the corners, where four tiles meet.
		const corners = [[0, 0], [size, 0], [0, size], [size, size]] as const;
		return { width: size, height: size, dots: { at: drawn.staggered ? [[half, half], ...corners] : [[half, half]], size: drawn.dots === 'auto' ? undefined : drawn.dots } };
	}
	// A slanted one has the ends of its neighbours at the corners, so that the repeat has no seam.
	const slanted = (up: 1 | -1) =>
		[-1, 0, 1].map((step) => (up > 0 ? `M${step * size - 1} ${size + 1}L${(step + 1) * size + 1} -1` : `M${step * size - 1} -1L${(step + 1) * size + 1} ${size + 1}`)).join('');
	const line: Record<PatternDirection, string> = {
		horizontal: `M0 ${half}H${size}`,
		vertical: `M${half} 0V${size}`,
		rising: slanted(1),
		falling: slanted(-1),
	};
	return { width: size, height: size, lines: [...new Set(drawn.lines)].map((it) => line[it]).join(''), weight: drawn.weight };
}
