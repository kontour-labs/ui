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
	/** The ground. */
	container: Colour;
	/** The ground while the field has the focus. */
	containerFocused: Colour;
	/** The ground while it is disabled. */
	containerDisabled: Colour;
	/** The text. */
	content: Colour;
	/** The text, the label and the icons while it is disabled. */
	contentDisabled: Colour;
	/** The example that shows while it is empty. */
	placeholder: Colour;
	/** The label and the icons. */
	label: Colour;
	/** The label while the field has the focus. */
	labelFocused: Colour;
	/** The edge. */
	border: Colour;
	/** The edge while the field has the focus. */
	borderFocused: Colour;
	/** The edge while there is an error, focused or not. */
	borderError: Colour;
	/** The edge while it is disabled. */
	borderDisabled: Colour;
	/** The help under the field. */
	supporting: Colour;
	/** The error under the field, and the label while there is one. */
	error: Colour;
	/** The bar where the next letter goes. */
	cursor: Colour;
	/** Behind text that is selected. */
	selectionBackground: Colour;
}

/** A field's measurements. Any left out is the theme's own. */
export interface TextFieldMetrics {
	/** The least the box is tall. */
	minHeight: Length;
	/** The room at each side of the text, where there is no icon. */
	horizontalPadding: Length;
	/** The room outside an icon, in place of `horizontalPadding` on that side. */
	iconPadding: Length;
	/** The room above and below the text. */
	verticalPadding: Length;
	/** The room between an icon and the text. */
	gap: Length;
}
