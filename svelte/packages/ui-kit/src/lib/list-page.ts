import { getContext, setContext } from 'svelte';
import { providePageBack } from '@kontour-labs/ui';

/** What a page's way back comes from, given by `KontourKit`. */
export interface Ways {
	/** The page being shown, and those above it, nearest first. */
	trail: () => readonly string[];
	/** To a page, by the history where it is the step before. */
	go: (to: string) => void;
}
const key = Symbol('kontour-ways');
export const provideWays = (ways: Ways) => setContext(key, ways);

/**
 * Says, in the layout of a list and what is opened from it, which page the list
 * is. Beside its list a detail has no way back, and the list's own is to the page
 * above *it*, however many details have been opened. Answers with the way to the
 * list, which is where the scaffold goes back to where there is one pane:
 *
 * ```svelte
 * <script lang="ts">
 *   const toList = provideListPage('/trips');
 *   let { children } = $props();
 * </script>
 *
 * <ListDetailPaneScaffold focus={page.params.id ? 'detail' : 'list'} onBack={toList}>
 *   {#snippet list()}…{/snippet}
 *   {#snippet detail()}{@render children()}{/snippet}
 * </ListDetailPaneScaffold>
 * ```
 *
 * @param list The list's address. A function where it changes, as with a parameter in it.
 */
export function provideListPage(list: string | (() => string)): () => void {
	const ways = getContext<Ways | undefined>(key);
	if (!ways) throw new Error('provideListPage needs a KontourKit round the app.');
	const address = () => (typeof list === 'function' ? list() : list);
	const above = () => {
		const trail = ways.trail();
		const at = trail.indexOf(address());
		return at < 0 ? undefined : trail[at + 1];
	};
	const back = () => {
		const to = above();
		if (to !== undefined) ways.go(to);
	};
	providePageBack(() => (above() === undefined ? undefined : back));
	return () => ways.go(address());
}
