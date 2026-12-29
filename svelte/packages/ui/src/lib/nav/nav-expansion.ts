import { getContext, setContext } from 'svelte';

/** How much room there is where a component is, for one that is drawn both in a rail and in a bar. */
export interface NavExpansion {
	/** Whether there is room for words. A rail says so from halfway through growing. */
	readonly expanded: boolean;
	/** How far a rail has grown, 0 to 1. It changes with every frame, so read it where you draw. */
	readonly progress: number;
	/** Whether it is on a surface of the navigation's own, and not on the page. */
	readonly onSurface: boolean;
}

const key = Symbol('kontour-nav-expansion');
const onThePage: NavExpansion = { expanded: true, progress: 1, onSurface: false };

/** What a bar says to what is in its slots. */
export const barExpansion: NavExpansion = { expanded: false, progress: 1, onSurface: true };
/** What a modal rail says. It is always at its widest. */
export const drawerExpansion: NavExpansion = { expanded: true, progress: 1, onSurface: true };

/**
 * How much room there is, for something of your own in a `NavSlot` or a rail's
 * header. Call it while the component is being set up.
 *
 * ```ts
 * const room = useNavExpansion();
 * const words = $derived(room.expanded);
 * ```
 */
export const useNavExpansion = (): NavExpansion => getContext<NavExpansion | undefined>(key) ?? onThePage;

/**
 * Says how much there is, for a navigation surface of your own. Give it getters, where it changes.
 *
 * @param expansion How much room there is on your surface, for what is inside to read.
 */
export function provideNavExpansion(expansion: NavExpansion): void {
	setContext(key, expansion);
}

const columnKey = Symbol('kontour-rail-column');

/** How wide the column of glyphs in a rail is, to what is in its header or footer. */
export const provideRailColumn = (width: () => number): void => void setContext(columnKey, width);
export const enclosingRailColumn = (): (() => number) | undefined => getContext<(() => number) | undefined>(columnKey);
