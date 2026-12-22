import type { ButtonColours, ButtonMetrics } from './button.ts';
import { lengthValue, shadowValue, type BorderStroke, type Colour } from '../../theme/css.ts';

/** How large a `FloatingActionButton` is. */
export type FabSize = 'small' | 'medium' | 'large';

/**
 * How tall one of each size is, in pixels, and an `ExtendedFloatingActionButton`
 * of it: the room a list leaves under its last row for one.
 */
export const fabHeights: Readonly<Record<FabSize, number>> = { small: 40, medium: 56, large: 72 };

const glyphs: Record<FabSize, number> = { small: 20, medium: 24, large: 32 };

export interface FabLook {
	size: FabSize;
	disabled: boolean;
	containerColour: Colour;
	contentColour: Colour;
	border?: BorderStroke | null;
}

/**
 * What makes a `Button` a floating one. Disabled it is a `Button`'s own: the
 * sunken ground, and an edge at high contrast. It has no shadow then, since what
 * can't be pressed shouldn't be what floats highest off the page.
 */
export function fabLook({ size, disabled, containerColour, contentColour, border }: FabLook): {
	colours: Partial<ButtonColours>;
	metrics: Partial<ButtonMetrics>;
	style: Record<string, string | false | undefined>;
} {
	const [height, glyph] = [fabHeights[size], glyphs[size]];
	return {
		colours: { container: containerColour, content: contentColour, border: border?.colour, borderDisabled: border?.colour },
		// The same at the sides whether there is a label or not, so that the glyph stays where it is as one arrives.
		metrics: { height, horizontalPadding: (height - glyph) / 2, iconSize: glyph, gap: 0, textStyle: 'labelLarge' },
		style: {
			'--_border-width': lengthValue(border?.width) ?? 'var(--k-sizing-border-width)',
			'--_press-scale': `var(--k-press-scale-${size === 'small' ? 'small' : 'medium'})`,
			'box-shadow': !disabled && shadowValue('medium'),
			flex: 'none',
		},
	};
}
