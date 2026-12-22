import { getContext, setContext } from 'svelte';
import type { WindowWidthClass } from '../adaptive/window-size-class.ts';

/**
 * Where an app's destinations are: a `bar` along the bottom, a `rail` of glyphs
 * down the side, an `expandedRail` with their names, or a `modalRail`, which is
 * out of sight until it is asked for and is never chosen for you.
 */
export type NavigationSuiteType = 'bar' | 'rail' | 'expandedRail' | 'modalRail';

/** The one for a window this wide. */
export function navigationSuiteTypeFor(width: WindowWidthClass): NavigationSuiteType {
	if (width === 'compact') return 'bar';
	return width === 'medium' ? 'rail' : 'expandedRail';
}

/** Whether a scaffold's modal rail is out, and whether its rail has been grown. */
export class NavigationSuiteState {
	#modalVisible = $state(false);
	#railExpanded = $state(false);

	constructor({ railExpanded = false }: { railExpanded?: boolean } = {}) {
		this.#railExpanded = railExpanded;
	}

	get modalVisible(): boolean {
		return this.#modalVisible;
	}
	get railExpanded(): boolean {
		return this.#railExpanded;
	}
	showModal(): void {
		this.#modalVisible = true;
	}
	hideModal(): void {
		this.#modalVisible = false;
	}
	expandRail(): void {
		this.#railExpanded = true;
	}
	collapseRail(): void {
		this.#railExpanded = false;
	}
}

/**
 * What a scaffold's bar covers of the page, in pixels. It is measured, so until
 * the page's script has run it is 0. For a style there is
 * `var(--k-navigation-suite-bottom)`, which is right from the first paint.
 */
export interface NavigationSuitePadding {
	readonly top: number;
	readonly bottom: number;
	readonly start: number;
	readonly end: number;
}

const key = Symbol('kontour-navigation-suite-padding');
const none: NavigationSuitePadding = { top: 0, bottom: 0, start: 0, end: 0 };

export const provideNavigationSuitePadding = (padding: NavigationSuitePadding): void => void setContext(key, padding);

/**
 * What the `NavigationSuiteScaffold` a component is in covers of the page, for
 * one too far down to be handed it. Call it while the component is being set up,
 * and read from it where it is used. Nothing where there is no scaffold.
 */
export const navigationSuitePadding = (): NavigationSuitePadding => getContext<NavigationSuitePadding | undefined>(key) ?? none;
