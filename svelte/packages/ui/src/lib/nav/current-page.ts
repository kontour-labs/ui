import { getContext, setContext } from 'svelte';

/**
 * How a destination's `href` is compared with the page: `page` is that page and
 * no other, and `section` is it and everything under it.
 */
export type CurrentMatch = 'page' | 'section';

/** Where the app is. Only its path is compared, unless a link has a query of its own. */
export interface CurrentPage {
	readonly url: URL;
	/** Where it is on its way to, while the page there is still loading. */
	readonly pending: URL | undefined;
}

const key = Symbol('kontour-current-page');

/**
 * Tells the navigation inside which page is open, so that a destination with an
 * `href` knows whether it is the one. `ui-kit`'s `KontourKit` does it for a
 * SvelteKit app. Functions, so that they can change. `pending` is where the app is
 * going while the page there loads, so that a marker dragged to a destination
 * waits on it rather than going back.
 */
export function provideCurrentPage(url: () => URL, pending: () => URL | undefined = () => undefined): void {
	setContext<CurrentPage>(key, {
		get url() {
			return url();
		},
		get pending() {
			return pending();
		},
	});
}

export const enclosingCurrentPage = (): CurrentPage | undefined => getContext<CurrentPage | undefined>(key);

const bare = (path: string) => (path.length > 1 ? path.replace(/\/+$/, '') : path);

/** Whether `href` is where the app is. The root is only ever itself, or it would be the section of everything. */
export function isCurrentPage(href: string, current: URL, match: CurrentMatch = 'section'): boolean {
	const link = new URL(href, current);
	if (link.origin !== current.origin) return false;
	for (const [name, value] of link.searchParams) if (!current.searchParams.getAll(name).includes(value)) return false;
	const [to, at] = [bare(link.pathname), bare(current.pathname)];
	return to === at || (match === 'section' && to !== '/' && at.startsWith(`${to}/`));
}
