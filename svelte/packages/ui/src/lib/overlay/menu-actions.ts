import { getContext, setContext } from 'svelte';

export interface MenuActions {
	/** Whether each action has a ground of its own. */
	readonly filled: boolean;
}

const key = Symbol('kontour-menu-actions');

export const provideMenuActions = (actions: MenuActions): void => {
	setContext(key, actions);
};

export function useMenuActions(): MenuActions {
	const actions = getContext<MenuActions | undefined>(key);
	if (!actions) throw new Error('A MenuAction goes in a MenuActionRow.');
	return actions;
}

/** The most a line of them holds. Past four, each word has too little of the menu's width to be read. */
export const mostActions = 4;
