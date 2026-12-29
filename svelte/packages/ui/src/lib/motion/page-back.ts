import { getContext, setContext } from 'svelte';

/** Going back from the page a component is in. */
export interface PageBack {
	/** Goes back, or `undefined` where back wouldn't leave this page: the first one, or a list beside its open detail. */
	readonly current: (() => void) | undefined;
}

const key = Symbol('kontour-page-back');
const nowhere: PageBack = { current: undefined };

/**
 * Going back from this page, for a back button, from whatever hosts the page:
 *
 * ```svelte
 * <TopBar onBack={back.current}>Perth Busport</TopBar>
 * ```
 *
 * where `back` is `const back = usePageBack();`, as the component is set up.
 *
 * Put `data-k-page-back` on a button of your own that is only there for it. The
 * server can't tell a phone from a desktop, where a detail beside its list has no
 * way back, and the scaffold's stylesheet hides what is marked until it is known.
 *
 * A one-pane `ListDetailPaneScaffold` gives its detail one, and `ui-kit`'s
 * `KontourKit` gives one to every page there is somewhere to go back from.
 */
export function usePageBack(): PageBack {
	return getContext<PageBack | undefined>(key) ?? nowhere;
}

/**
 * Says how to go back from the pages inside, for a host of an app's own. A function, so that it can change.
 *
 * @param back Answers with what goes back, or with `undefined` where there is nowhere to go back to.
 */
export function providePageBack(back: () => (() => void) | undefined): void {
	setContext<PageBack>(key, {
		get current() {
			return back();
		},
	});
}
