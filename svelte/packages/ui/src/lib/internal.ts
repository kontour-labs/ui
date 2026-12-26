// What the library's other packages build with, and an app shouldn't: it can
// change in any release without notice. `@kontour-labs/ui-charts` is made with it.

export { default as SlotContent } from './foundation/SlotContent.svelte';
export { levelRamp } from './components/datetime/activity-marks.ts';
export { byKeyboard, byTouch, hearInput } from './input/input-kind.ts';
export { hoverDelay, touchDuration } from './overlay/tooltip-parts.ts';
export { colourValue, lengthValue, styles, typeClass } from './theme/css.ts';
export { sizing, spacing, shapes, typography } from './theme/generated/tokens.ts';
export { SpringValue } from './theme/spring-value.ts';
export { useMotion, type ThemeMotion } from './theme/theme-motion.ts';
export { hapticPress } from '@kontour-labs/haptics';
