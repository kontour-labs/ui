import { getContext, setContext } from 'svelte';

/**
 * How a destination's `href` is compared with the page: `page` is that page and
 * no other, and `section` is it and everything under it.
 */
export type CurrentMatch = 'page' | 'section';

/** An address to read: a `URL`, or what a router gives in its place, as SvelteKit's `page.url` is. */
export interface PageUrl {
	/** The whole address. */
	readonly href: string;
	/** The site it is on, without the path. */
	readonly origin: string;
	/** The path alone. */
	readonly pathname: string;
	/** What is after the question mark. */
	readonly searchParams: { getAll(name: string): string[] };
}

/** Where the app is. Only its path is compared, unless a link has a query of its own. */
export interface CurrentPage {
	readonly url: PageUrl;
	/** Where it is on its way to, while the page there is still loading. */
	readonly pending: PageUrl | undefined;
}

const key = Symbol('kontour-current-page');

/**
 * Tells the navigation inside which page is open, so that a destination with an
 * `href` knows whether it is the one. `ui-kit`'s `KontourKit` does it for a
 * SvelteKit app. Functions, so that they can change. `pending` is where the app is
 * going while the page there loads, so that a marker dragged to a destination
 * waits on it rather than going back.
 *
 * @param url The address of the page that is open.
 * @param pending The address of the page that is loading, or `undefined` while none is.
 */
export function provideCurrentPage(url: () => PageUrl, pending: () => PageUrl | undefined = () => undefined): void {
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

/**
 * Whether `href` is where the app is. The root is only ever itself, or it would be the section of everything.
 *
 * @param href The link's address, which can be relative to the page's.
 * @param current The address of the page that is open.
 * @param match Whether a page under the link's counts as well, as it does unless this is `page`.
 */
export function isCurrentPage(href: string, current: PageUrl, match: CurrentMatch = 'section'): boolean {
	const link = new URL(href, current.href);
	if (link.origin !== current.origin) return false;
	for (const [name, value] of link.searchParams) if (!current.searchParams.getAll(name).includes(value)) return false;
	const [to, at] = [bare(link.pathname), bare(current.pathname)];
	return to === at || (match === 'section' && to !== '/' && at.startsWith(`${to}/`));
}
