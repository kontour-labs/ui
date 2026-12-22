import { getContext, setContext } from 'svelte';
import type { MarkerDrag } from './marker-drag.svelte.ts';

/** What a `Tab` needs to know of the bar it is in. */
export interface TabBarParts {
	/** Whether the bar shares its width out, or scrolls. */
	readonly fixed: boolean;
	/** Whether it is a `<nav>` of links, and not a list of tabs. */
	readonly links: boolean;
	readonly drag: MarkerDrag;
}

const key = Symbol('kontour-tab-bar');

export const provideTabBar = (parts: TabBarParts): void => void setContext(key, parts);

export function enclosingTabBar(): TabBarParts {
	const parts = getContext<TabBarParts | undefined>(key);
	if (!parts) throw new Error('A Tab goes in a TabBar.');
	return parts;
}
