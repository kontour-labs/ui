import { colourValue, styles, type Colour } from '../theme/css.ts';
import '../foundation/placeholder.css';

export interface ShimmerOptions {
	/** The ground. It has to stand apart from whatever it is on, so on a sunken surface give it another. */
	colour?: Colour;
	/** The band of light. `surface` in a light scheme and `outline` in a dark one, where the first would hardly show. */
	highlight?: Colour;
	/** One pass, in milliseconds. */
	duration?: number;
}

/**
 * The moving light a skeleton is drawn with, for a placeholder in a shape of
 * your own: a map tile, a chart, a photo. A style, to give it beside any other:
 *
 * ```svelte
 * <div class="photo" style={shimmer()}></div>
 * ```
 *
 * It is behind the content and says nothing, so the region that is loading needs
 * words of its own. Under reduced motion it is one flat tone.
 */
export function shimmer({ colour = 'surfaceSunken', highlight, duration = 1200 }: ShimmerOptions = {}): string {
	return styles({
		'--k-shimmer': colourValue(colour),
		'--k-shimmer-highlight': colourValue(highlight),
		'--k-shimmer-duration': `${duration}ms`,
	})!;
}
