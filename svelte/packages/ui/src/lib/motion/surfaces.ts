import { colourValue, lengthValue, styles, type Colour, type Length } from '../theme/css.ts';
import './scroll-effects.css';

export interface AtmosphereOptions {
	/** 1 is quiet enough to have words on. */
	intensity?: number;
	/** The wash from the top left. */
	primary?: Colour;
	/** The wash from the bottom right. */
	secondary?: Colour;
}

/**
 * Two soft washes of colour from opposite corners, behind a page's opening. A
 * style, to give it beside any other:
 *
 * ```svelte
 * <section style={atmosphere()}>…</section>
 * ```
 *
 * From off the corners, since a glow is brightest at its middle, which would
 * otherwise be behind the words.
 */
export function atmosphere({ intensity = 1, primary = 'accent.solid', secondary = 'brand' }: AtmosphereOptions = {}): string {
	const wash = (colour: Colour, strength: number, at: string) =>
		`radial-gradient(circle closest-side, color-mix(in srgb, ${colourValue(colour)} ${Math.min(100, Math.max(0, strength * intensity))}%, transparent), transparent) ${at} / 220% 220% no-repeat`;
	// Each is 1.1 of the shorter side across from its middle, which is 5% in and
	// 10% above for the first. CSS has no name for the shorter side, except as the
	// circle that just fits: so each is on a sheet 2.2 times the size, moved to be there.
	return styles({ background: `${wash(primary, 22, '87.5% 100%')}, ${wash(secondary, 18, '12.5% 0%')}` })!;
}

export interface VignetteOptions {
	/** How much of what is at the top is faded, from 0 to 1. None where the page is at its top. */
	topFade: number | string;
	/** The same at the bottom, and none where the page is at its end. */
	bottomFade: number | string;
	/** How far in from each edge the fade reaches. 80 pixels where it is left out. */
	height?: Length;
	/** What it fades into, which is what it is on. */
	colour?: Colour;
}

/**
 * Fades what is in a box out against its top and its bottom. Spread it on the box
 * round what scrolls, since it is over the content and doesn't scroll with it:
 *
 * ```svelte
 * <div {...edgeVignette({ topFade: scrolled / 120, bottomFade: 1 })}>
 * 	<div class="scrolls">…</div>
 * </div>
 * ```
 */
export function edgeVignette({ topFade, bottomFade, height = 80, colour = 'background' }: VignetteOptions): { style: string; 'data-k-vignette': '' } {
	return {
		'data-k-vignette': '',
		style: styles({
			'--k-vignette-top': topFade,
			'--k-vignette-bottom': bottomFade,
			'--k-vignette-height': lengthValue(height),
			'--k-vignette-colour': colourValue(colour),
		})!,
	};
}
