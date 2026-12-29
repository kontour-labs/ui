import type { Colour, Length } from '../../theme/css.ts';
import type { TypeStyleName } from '../../theme/generated/tokens.ts';

/**
 * How much weight a button carries on the screen it sits on.
 *
 * Pick by importance, not by appearance. A screen should have at most one
 * `primary`: if two things look equally important, the reader has to decide
 * which matters, which is the job the design was supposed to do.
 *
 * - `primary`: the one action the screen exists for. Solid, near-black.
 * - `secondary`: a real alternative to the primary action. Outlined.
 * - `tertiary`: supporting actions that should not compete. A soft ground.
 * - `accent`: the brand, as an action, in place of `primary` rather than beside it.
 * - `ghost`: the lowest weight, for a toolbar or an inline "edit". No ground until it is pointed at.
 * - `destructive`: deletes, cancels a booking, ends a trip. Solid, in the danger tone.
 * - `destructiveGhost`: a destructive action that should not shout, in a menu or a row.
 */
export type ButtonVariant =
	| 'primary'
	| 'secondary'
	| 'tertiary'
	| 'accent'
	| 'ghost'
	| 'destructive'
	| 'destructiveGhost';

/**
 * How large a button is. `medium` covers most cases. `large` and `xLarge` are
 * for a screen's single main action, and `xSmall` and `small` for dense places:
 * a table's rows, a toolbar.
 */
export type ButtonSize = 'xSmall' | 'small' | 'medium' | 'large' | 'xLarge';

/** A button's colours. Any left out is the variant's own. */
export interface ButtonColours {
	/** The ground. */
	container: Colour;
	/** The words and the glyphs. */
	content: Colour;
	/** The line round it. */
	border: Colour;
	/** The ground while it can't be pressed. */
	containerDisabled: Colour;
	/** The words and the glyphs while it can't be pressed. */
	contentDisabled: Colour;
	/** The line round it while it can't be pressed. */
	borderDisabled: Colour;
}

/** A button's measurements. Any left out is the size's own. */
export interface ButtonMetrics {
	/** The least it is tall, which larger text can take it past. */
	height: Length;
	/** The room at each side of the words. */
	horizontalPadding: Length;
	/** How large its glyphs are. */
	iconSize: Length;
	/** The room between a glyph and the words. */
	gap: Length;
	/** The type style of its words. */
	textStyle: TypeStyleName;
}

export const buttonTextStyles: Record<ButtonSize, TypeStyleName> = {
	xSmall: 'labelSmall',
	small: 'labelMedium',
	medium: 'labelMedium',
	large: 'labelLarge',
	xLarge: 'labelLarge',
};
