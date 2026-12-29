<script lang="ts" module>
	import type { OnNavigate } from '$app/navigation';
	import type { Snippet } from 'svelte';
	import type { PageMotionKind } from './page-motion.ts';

	export interface KontourKitProps {
		/** The app, with its bars and its `data-k-page`. */
		children: Snippet;
		/**
		 * How each navigation moves the page. Left out, further into the app is a push,
		 * further out a pop, and another section a fade. `'none'` for no movement, or
		 * a function, which is told the usual one.
		 */
		pageMotion?: 'none' | ((navigation: OnNavigate, usual: PageMotionKind) => PageMotionKind);
		/** Which feel a push and a pop have: a third of the way with a fade, or one page sliding over another. */
		backStyle?: 'predictive' | 'swipe';
		/**
		 * Where back goes from a page, for a page whose place in the app isn't its
		 * address: a path, or `undefined` for none. Left out, it is the nearest page
		 * above it, except the front page.
		 */
		pageAbove?: (url: URL) => string | undefined;
	}
</script>

<script lang="ts">
	import '@kontour-labs/ui/view-transitions.css';
	import { routes } from '$app/manifest';
	import { afterNavigate, goto, onNavigate } from '$app/navigation';
	import { resolve } from '$app/paths';
	import { navigating, page } from '$app/state';
	import { provideBackStyle, provideCurrentPage, providePageBack } from '@kontour-labs/ui';
	import { pageAbove as nearestAbove } from './page-above.ts';
	import { provideWays } from './list-page.ts';
	import { pageMotionFor } from './page-motion.ts';

	let { children, pageMotion, backStyle = 'predictive', pageAbove }: KontourKitProps = $props();

	provideCurrentPage(
		() => page.url,
		() => navigating.to?.url,
	);

	provideBackStyle(() => backStyle);

	const pages = routes.filter((route) => route.page).map((route) => route.id as string);

	/** The path of a route with a page's own parameters in it. */
	const pathOf = resolve as (id: string, params: object) => string;
	interface Place {
		url: URL;
		params: object | null;
		route: { id: string | null };
	}
	const bare = (path: string) => path.replace(/(?<=.)\/+$/, '');

	/** A page's path, and those of the pages above it. */
	function trail({ url, params, route }: Place): string[] {
		const paths = [bare(url.pathname)];
		if (pageAbove) {
			for (let at: string | undefined; (at = pageAbove(new URL(paths.at(-1)!, url))) !== undefined && !paths.includes(bare(at)); ) paths.push(bare(at));
		} else {
			for (let id: string | undefined = route.id ?? undefined; id !== undefined && (id = nearestAbove(id, pages)) !== undefined; ) {
				// On the server an address may be written as from this page, `../trips`.
				paths.push(bare(new URL(pathOf(id, params ?? {}), url).pathname));
			}
		}
		return paths;
	}
	const here = $derived(trail(page as unknown as Place));
	const above = $derived(here[1]);

	/** Where one step back leads. The browser knows, in the ones that say; otherwise only what came before this page is. */
	let before: URL | undefined;
	afterNavigate(({ type, from }) => {
		before = type === 'popstate' ? undefined : (from?.url ?? undefined);
	});
	function previous(): URL | undefined {
		const history = 'navigation' in window ? window.navigation : undefined;
		const index = history?.currentEntry?.index;
		if (!history || index === undefined) return before;
		const url = history.entries()[index - 1]?.url;
		return url ? new URL(url) : undefined;
	}

	function go(to: string) {
		const target = new URL(to, page.url.href);
		const last = previous();
		// Back to the list as it was left, scrolled and sorted, and not to a new one.
		if (last && last.origin === target.origin && bare(last.pathname) === bare(target.pathname)) history.back();
		else void goto(target);
	}
	// The same one each time, so that a bar can tell that it is the page's.
	const back = () => {
		if (above !== undefined) go(above);
	};
	providePageBack(() => (above === undefined ? undefined : back));
	provideWays({ trail: () => here, go });

	onNavigate((navigation) => {
		const { from, to, shallow, type } = navigation;
		if (shallow || !from || !to || pageMotion === 'none' || !document.startViewTransition) return;
		// The browser has moved the page already, under the reader's finger.
		if (type === 'popstate' && navigation.event.hasUAVisualTransition) return;
		const usual = pageMotionFor(trail(from as Place), trail(to as Place), type === 'popstate' ? navigation.delta : 1);
		const kind = pageMotion ? pageMotion(navigation, usual) : usual;
		if (kind === 'none') return;

		const root = document.documentElement;
		const pageTop = () => document.querySelector('[data-k-page]')?.getBoundingClientRect().top ?? 0;
		const panes = document.querySelector('[data-k-page] .k-panes');
		root.dataset.kPageMotion = kind;
		root.dataset.kBackStyle = backStyle;
		return new Promise<void>((ready) => {
			const transition = document.startViewTransition(async () => {
				const top = pageTop();
				ready();
				await navigation.complete.catch(() => {});
				// The same list, with something else beside it: the panes see to that themselves.
				if (panes?.isConnected) root.dataset.kPageMotion = 'none';
				// It has been scrolled since the old one was drawn, which would jump by as much.
				root.style.setProperty('--k-page-shift', `${pageTop() - top}px`);
			});
			// Skipped, by another navigation or a hidden tab, isn't a fault.
			transition.ready.catch(() => {});
			void transition.finished
				.catch(() => {})
				.finally(() => {
					if (current !== transition) return;
					delete root.dataset.kPageMotion;
					delete root.dataset.kBackStyle;
					root.style.removeProperty('--k-page-shift');
				});
			current = transition;
		});
	});
	let current: ViewTransition | undefined;
</script>

<!--
@component
Ties kui to a SvelteKit app. Once, in the root layout, inside the theme:

```svelte
<KontourTheme>
	<KontourKit>
		<OverlayHost>
			<main data-k-page>{@render children()}</main>
		</OverlayHost>
	</KontourKit>
</KontourTheme>
```

- A destination with an `href`, in a bar, a rail or a row of tabs, knows when it
  is the page that is open.
- Pages move as they do in Compose. **`data-k-page` says what moves**, on the one
  element that holds the page: bars outside it stay where they are.
- `usePageBack()`, and so a `TopBar`, has a way back wherever a page is under
  another.
-->
{@render children()}

<style>
	/* Only while it moves: a name makes the element what fixed things inside it are placed by. */
	:global(html[data-k-page-motion] [data-k-page]) {
		view-transition-name: k-page;
	}
</style>
