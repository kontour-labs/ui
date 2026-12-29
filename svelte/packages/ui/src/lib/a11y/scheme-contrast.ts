import type { ContrastLevel } from '../theme/context.svelte.ts';
import type { ColourScheme } from '../theme/generated/tokens.ts';
import { contrastRatio, ContrastThreshold, meetsContrast } from './contrast.ts';

/** One colour on another that can't be read well enough. */
export interface ContrastFailure {
	/** As a reviewer would say it, `contentMuted on surface`, to name the token to change. */
	pair: string;
	/** The contrast the pair has, from 1 for none to 21 for black on white. */
	ratio: number;
	/** The least it should have. */
	required: number;
}

/**
 * Every pairing in `scheme` that a component could draw and that fails `tier`:
 * the check the library's own schemes are held to, for a palette of your own.
 *
 * ```ts
 * expect(contrastFailures(myDarkScheme, 'standard')).toEqual([]);
 * ```
 *
 * Left out on purpose: `contentDisabled`, `outline`, `outlineSubtle` and the
 * tones' `border`, which WCAG exempts; `brand`, which has `brandIsSafeForText`;
 * and the overlays and `scrim`, which lie over whatever is behind them.
 *
 * Its colours have to be `#hex` or `rgb()`.
 *
 * @param scheme The colours to check.
 * @param tier How strict to be: the ratios of `standard`, or the higher ones of `high`.
 */
export function contrastFailures(scheme: ColourScheme, tier: ContrastLevel): ContrastFailure[] {
	const high = tier === 'high';
	const bodyText = high ? ContrastThreshold.BodyTextEnhanced : ContrastThreshold.BodyText;
	const nonText = high ? ContrastThreshold.LargeTextEnhanced : ContrastThreshold.NonText;

	const failures: ContrastFailure[] = [];
	const check = (foreground: string, top: string, background: string, under: string, required: number) => {
		const ratio = contrastRatio(top, under);
		if (ratio < required) failures.push({ pair: `${foreground} on ${background}`, ratio, required });
	};

	// Text, and the edges of controls, on every ground they can be drawn on.
	for (const ground of ['background', 'surface', 'surfaceSunken', 'surfaceRaised'] as const) {
		for (const ink of ['content', 'contentMuted', 'contentSubtle'] as const) check(ink, scheme[ink], ground, scheme[ground], bodyText);
		for (const edge of ['outlineStrong', 'focusRing'] as const) check(edge, scheme[edge], ground, scheme[ground], nonText);
		// As often a link or a focused field's label as it is a fill.
		check('accent', scheme.accent.solid, ground, scheme[ground], bodyText);
	}

	// The chosen segment's label, on the thumb it sits on. Nothing else is drawn there.
	check('content', scheme.content, 'surfaceIndicator', scheme.surfaceIndicator, bodyText);
	check('focusRing', scheme.focusRing, 'surfaceIndicator', scheme.surfaceIndicator, nonText);

	for (const role of ['plain', 'keyword', 'literal', 'comment'] as const) {
		check(`code.${role}`, scheme.code[role], 'surfaceSunken', scheme.surfaceSunken, bodyText);
	}

	// Labels on solid fills, and the fills on the page.
	check('onPrimary', scheme.onPrimary, 'primary', scheme.primary, bodyText);
	check('primary', scheme.primary, 'background', scheme.background, nonText);
	for (const tone of ['accent', 'success', 'warning', 'danger', 'info'] as const) {
		const { solid, onSolid, container, onContainer } = scheme[tone];
		check(`${tone}.onSolid`, onSolid, `${tone}.solid`, solid, bodyText);
		check(`${tone}.solid`, solid, 'background', scheme.background, nonText);
		check(`${tone}.onContainer`, onContainer, `${tone}.container`, container, bodyText);
	}
	check('onSurfaceInverse', scheme.onSurfaceInverse, 'surfaceInverse', scheme.surfaceInverse, bodyText);

	// The other side of the same edge: what tells a chosen chip from the page is
	// the line round it, which has to show against the chip as well. The grounds
	// were done above.
	check('outlineStrong', scheme.outlineStrong, 'accent.container', scheme.accent.container, nonText);

	return failures;
}

/**
 * Whether a scheme's `brand` colour is safe to put words in. It is under no
 * obligation to be, which is why it is a token of its own beside `accent`. When
 * the answer is no, use `accent` for anything with words in it.
 *
 * @param scheme The colours to check: its `brand` is measured on its own `background`.
 */
export function brandIsSafeForText(scheme: ColourScheme): boolean {
	return meetsContrast(scheme.brand, scheme.background, ContrastThreshold.BodyText);
}
