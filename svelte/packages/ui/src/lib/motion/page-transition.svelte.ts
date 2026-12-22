import { getContext, setContext } from 'svelte';

/** The `PageTransition` a component is in. */
export interface PageTransitionStatus {
	/** Whether one page is giving way to another now. */
	readonly active: boolean;
}

const key = Symbol('kontour-page-transition-status');
const still: PageTransitionStatus = { active: false };

export function providePageTransition(status: PageTransitionStatus): void {
	setContext(key, status);
}

/**
 * The page change a component is part of, to be read where it is used:
 *
 * ```svelte
 * {#if !change.active}<Map />{/if}
 * ```
 *
 * where `change` is `usePageTransition()`, called as the component is set up.
 *
 * Never `active` outside a `PageTransition`, so a page can ask without knowing
 * whether it is in one.
 */
export function usePageTransition(): PageTransitionStatus {
	return getContext<PageTransitionStatus | undefined>(key) ?? still;
}
