import { colourValue, styles, type Colour } from '../theme/css.ts';
import './fill-pattern.css';

/** Which way a pattern's lines run: `rising` as a `/`, `falling` as a `\\`. */
export type PatternDirection = 'rising' | 'falling' | 'horizontal' | 'vertical';

/**
 * How a surface is filled over its colour, as a second cue beside it: a chart's
 * series, a tentative meeting beside a confirmed one. Colour alone never carries
 * a meaning in this library, and this says it again for a reader who can't see
 * the difference.
 *
 * One of the named ones, or your own, with lengths in pixels:
 *
 * ```ts
 * 'diagonal';
 * // Hatching twice as open, in heavier lines.
 * { lines: ['rising'], spacing: 14, weight: 2 };
 * // Like a halftone.
 * { dots: 3, spacing: 8, staggered: true };
 * // A tile of SVG, repeated: a little plus.
 * { tile: '<path d="M5 2v6M2 5h6" stroke="currentColor" stroke-width="2" />', width: 10, height: 10 };
 * ```
 *
 * `spacing` is how far it repeats along a side. A `weight`, or the size of a dot,
 * that is left out goes with the theme's borders, and so is heavier at high
 * contrast. Two directions of lines cross.
 */
export type FillPattern =
	| 'solid'
	| 'diagonal'
	| 'reverseDiagonal'
	| 'horizontal'
	| 'vertical'
	| 'crossHatch'
	| 'grid'
	| 'dots'
	| { lines: readonly PatternDirection[]; spacing?: number; weight?: number }
	| { dots: number | 'auto'; spacing?: number; staggered?: boolean }
	| { tile: string; width: number; height: number };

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

/** Tight enough to read on a sliver of a bar. */
const usualSpacing = 7;
/** Half again a border, so that it reads as texture and not as an edge. */
const usualWeight = 'var(--k-sizing-border-width) * 1.5';
/** A dot is wider than a line, to be as dark. */
const dotShare = 2.2;
/** Any tighter and a pattern is a smear. */
const tightest = 3;

export interface FillPatternOptions {
	/** How big it is drawn, as a share of its own size: smaller in a legend's key than on what it is the key to. */
	scale?: number;
}

/**
 * A pattern over an element's own background and under its content, as a style
 * to give it beside any other:
 *
 * ```svelte
 * <div class="event" style={fillPattern('diagonal', 'color-mix(in srgb, currentColor 25%, transparent)')}>…</div>
 * ```
 *
 * It is cut to the element's `border-radius`. A wash of the colour of the words
 * is the one to draw it in, because that reads over the ground without fighting
 * them. It uses the element's `::before`.
 *
 * @param pattern What to draw.
 * @param colour The pattern's colour: a wash of the content's colour reads over the ground without fighting the text on it.
 */
export function fillPattern(pattern: FillPattern, colour: Colour, { scale = 1 }: FillPatternOptions = {}): string {
	const drawn = typeof pattern === 'string' ? named[pattern] : pattern;
	if (!drawn) return '';
	const ink = colourValue(colour)!;
	if ('tile' in drawn) {
		const { tile, width, height } = drawn;
		const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" width="${width}" height="${height}">${tile}</svg>`;
		return styles({
			'--k-pattern': `linear-gradient(${ink}, ${ink})`,
			// A picture can't be given one of the theme's colours, so it says where the colour goes.
			'--k-pattern-mask': `url("data:image/svg+xml,${encodeURIComponent(svg).replace(/[()']/g, (it) => `%${it.charCodeAt(0).toString(16)}`)}")`,
			'--k-pattern-size': `${width * scale}px ${height * scale}px`,
		})!;
	}
	const spacing = Math.max(tightest, Math.round((drawn.spacing ?? usualSpacing) * scale));
	return styles({
		'--k-pattern': 'lines' in drawn ? lines(drawn.lines, ink, drawn.weight) : dots(drawn.dots, ink, drawn.staggered),
		'--k-pattern-size': `${spacing}px ${spacing}px`,
		'--k-pattern-position': 'dots' in drawn && drawn.staggered ? `0 0, ${spacing / 2}px ${spacing / 2}px` : undefined,
	})!;
}

/** Either side of an edge, so that a slanted one is smooth. */
const soft = '0.35px';

function lines(directions: readonly PatternDirection[], ink: string, weight?: number): string {
	const half = `${weight === undefined ? usualWeight : `${weight}px`} / 2`;
	const band = (soften: string) =>
		`transparent calc(50% - ${half} - ${soften}), ${ink} calc(50% - ${half} + ${soften}), ${ink} calc(50% + ${half} - ${soften}), transparent calc(50% + ${half} + ${soften})`;
	const straight = { horizontal: 'to bottom', vertical: 'to right' };
	const slanted = { rising: '135deg', falling: '45deg' };
	return [...new Set(directions)]
		.map((direction) => {
			if (direction === 'horizontal' || direction === 'vertical') return `linear-gradient(${straight[direction]}, ${band('0px')})`;
			// The line across the middle, and the halves of the next two at the corners, so that the repeat has no seam.
			const corner = (at: string, sign: string) => `calc(${at} ${sign} (${half} - ${soft}))`;
			const past = (at: string, sign: string) => `calc(${at} ${sign} (${half} + ${soft}))`;
			return `linear-gradient(${slanted[direction]}, ${ink} ${corner('0%', '+')}, transparent ${past('0%', '+')}, ${band(soft)}, transparent ${past('100%', '-')}, ${ink} ${corner('100%', '-')})`;
		})
		.join(', ');
}

function dots(size: number | 'auto', ink: string, staggered = false): string {
	const radius = size === 'auto' ? `${usualWeight} * ${dotShare / 2}` : `${size / 2}px`;
	const dot = `radial-gradient(circle, ${ink} calc(${radius} - ${soft}), transparent calc(${radius} + ${soft}))`;
	return staggered ? `${dot}, ${dot}` : dot;
}
