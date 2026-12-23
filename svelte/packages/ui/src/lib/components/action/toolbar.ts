import { getContext, setContext } from 'svelte';

export type ToolbarOrientation = 'horizontal' | 'vertical';

const key = Symbol('kontour-toolbar');

export function provideToolbar(orientation: ToolbarOrientation): void {
	setContext(key, orientation);
}

/** Which way the toolbar round this runs, for a divider to go across it. */
export function toolbarOrientation(): ToolbarOrientation {
	return getContext<ToolbarOrientation | undefined>(key) ?? 'horizontal';
}
