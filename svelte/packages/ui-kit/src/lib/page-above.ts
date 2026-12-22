/** A route's id without what needn't be in its address: a group's folder, and a part that is optional, as a language is. */
const written = (id: string) => id.replace(/\/(\([^)]+\)|\[\[[^\]]+\]\])/g, '') || '/';

/**
 * The page a page is under: the nearest folder above it that is a page itself,
 * by its route's id. The front page is above nothing, or every destination in a
 * bar would have a way back to it.
 *
 * @param pages The ids of the app's page routes.
 */
export function pageAbove(id: string, pages: readonly string[]): string | undefined {
	const known = new Map(pages.map((page) => [written(page), page]));
	for (let at = written(id); at.lastIndexOf('/') > 0; ) {
		at = at.slice(0, at.lastIndexOf('/'));
		const page = known.get(at);
		if (page !== undefined) return page;
	}
	return undefined;
}
