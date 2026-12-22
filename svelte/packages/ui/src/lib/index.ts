// The whole of what an app may import. Anything not named here can change
// without notice, and the parity check reads this file to know what exists.

export { default as KontourTheme, type KontourThemeProps } from './theme/KontourTheme.svelte';
export { useTheme, type ContrastLevel, type Theme } from './theme/context.svelte.ts';
export type { BorderStroke, Colour, Length, Shadow, Shape } from './theme/css.ts';
export type { ThemeColours, ThemeTokens } from './theme/variables.ts';
export type { Strings } from './theme/generated/strings.ts';
export type { ColourScheme } from './theme/generated/tokens.ts';
export { darkColours, highContrastDarkColours, highContrastLightColours, lightColours } from './theme/generated/tokens.ts';
export type { Slot } from './foundation/slot.ts';
export type { IconData, IconSource } from './icons/icon-data.ts';
export type { SystemIcons } from './icons/system-icons.ts';

export { default as Text, type TextOverflow, type TextProps } from './foundation/Text.svelte';
export { default as Icon, type IconProps } from './foundation/Icon.svelte';
export { default as Surface, type SurfaceProps } from './foundation/Surface.svelte';
export { groupPosition, type GroupPosition } from './foundation/group-position.ts';
export * from './a11y/contrast.ts';
export { brandIsSafeForText, contrastFailures, type ContrastFailure } from './a11y/scheme-contrast.ts';

export { default as Button, type ButtonProps } from './components/action/Button.svelte';
export type { ButtonColours, ButtonMetrics, ButtonSize, ButtonVariant } from './components/action/button.ts';
export { default as Spinner, type SpinnerProps } from './components/display/Spinner.svelte';
export { default as ListItem, type ListItemProps } from './components/list/ListItem.svelte';
export { default as TextField, type TextFieldProps } from './components/text/TextField.svelte';
export type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './components/text/text-field.ts';
