import type { Colour, Length } from '../../theme/css.ts';

/**
 * How a field is drawn.
 *
 * - `outlined`: an edge and no ground.
 * - `filled`: a soft ground and no edge.
 * - `plain`: neither, at rest: the value and its icons alone, for the end of a
 *   row or the middle of a sentence. A field with nothing round it is hard to
 *   find, so think twice.
 */
export type TextFieldVariant = 'outlined' | 'filled' | 'plain';

/** A field's colours. Any left out is the variant's own. */
export interface TextFieldColours {
	container: Colour;
	containerFocused: Colour;
	containerDisabled: Colour;
	content: Colour;
	contentDisabled: Colour;
	placeholder: Colour;
	label: Colour;
	labelFocused: Colour;
	border: Colour;
	borderFocused: Colour;
	borderError: Colour;
	borderDisabled: Colour;
	supporting: Colour;
	error: Colour;
	cursor: Colour;
	selectionBackground: Colour;
}

/** A field's measurements. Any left out is the theme's own. */
export interface TextFieldMetrics {
	minHeight: Length;
	horizontalPadding: Length;
	iconPadding: Length;
	verticalPadding: Length;
	gap: Length;
}
