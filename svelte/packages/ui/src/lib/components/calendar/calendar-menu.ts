import { getContext, setContext } from 'svelte';
import type { CalendarScope, EditMenu } from './calendar-scope.svelte.ts';

/** The menu open on a calendar, for the rows of the calendar's own in it. */
export interface CalendarMenu {
	readonly scope: CalendarScope;
	/** What it was opened on, which is still so once a row has closed it. */
	readonly menu: EditMenu;
}

const key = Symbol('kontour-event-calendar-menu');
export const provideMenu = (menu: CalendarMenu): CalendarMenu => setContext(key, menu);
export function useCalendarMenu(part: string, snippet: string): CalendarMenu {
	const menu = getContext<CalendarMenu | undefined>(key);
	if (!menu) throw new Error(`${part} is a row of an event calendar's menu: put it in the calendar's \`${snippet}\`.`);
	return menu;
}
