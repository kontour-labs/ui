import type { Component } from 'svelte';

/** One path of a glyph, on a 24 by 24 grid: stroked two wide with round ends, or filled. */
export interface IconPath {
	readonly d: string;
	readonly filled?: boolean;
}

/** A glyph as its paths, which is how the library keeps its own: no component for each. */
export interface IconData {
	/** What is drawn, first to last, on a grid of 24 by 24. */
	readonly paths: readonly IconPath[];
}

/**
 * Anything `Icon` can draw: a component that renders an `<svg>`, such as any of
 * Tabler's for Svelte, or a glyph's paths.
 */
// Whatever props the component has, none is given to it, so what they are does not matter.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
/** What a component takes for an icon: a component that draws one, as Tabler's are, or an `IconData`. */
export type IconSource = Component<any, any, any> | IconData;

export function isIconData(icon: IconSource): icon is IconData {
	return typeof icon === 'object' && 'paths' in icon;
}
