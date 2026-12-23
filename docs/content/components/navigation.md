# Navigation

| | For | Instead of |
|---|---|---|
| [`NavigationSuiteScaffold`](navigation-suite-scaffold.md) | **Start here.** Destinations, placed by window size | Picking a surface by hand |
| [`NavScope`](nav-scope.md) | The destinations, written once for every surface | A copy per surface |
| [`NavBar`](nav-bar.md) | Compact windows, at the bottom of the screen | — |
| [`NavRail`](nav-rail.md) | Medium windows and up, on the leading edge: collapsed, or a sidebar | — |
| [`ModalNavRail`](modal-nav-rail.md) | The sidebar over the content, behind a menu button | `NavBar`, when there are only three or four |
| [`NavSearch`](nav-search.md) | A search in a bar or a rail | A search screen for the bar's one field |
| [`TopBar`](top-bar.md) | A title and its actions | Anything holding destinations |
| [`TabBar`](tab-bar.md) | Views of *one* screen | `SegmentedControl`, when switching a value |
| [`DocumentTabs`](document-tabs.md) | Open documents, a browser's or an editor's, closed and moved along the strip | `TabBar`, whose views are fixed |
| [Navigation 3 scenes](../navigation3.md) | A list and its detail, or a supporting pane, from a back stack | Laying the panes out by hand in every destination |
| [`Breadcrumbs`](breadcrumbs.md) | Where you are in a hierarchy | — |
| [`Pagination`](pagination.md) | Numbered pages | `LoadMore`, in an app |

<!--compose-->
`DocumentTabs` can also be dragged between panes.

Routes and the back stack are your app's, or Navigation 3's through
[`ui-nav3`](../navigation3.md). These are the surfaces that draw them.
<!--/compose-->

<!--svelte-->
In Svelte the routes are SvelteKit's, and these are the surfaces that draw them.
`KontourKit`, from `@kontour-labs/ui-kit`, ties the two together. Put it once in the
root layout, and mark the element that holds the page:

```svelte
<KontourTheme>
	<KontourKit>
		<OverlayHost>
			<main data-k-page>{@render children()}</main>
		</OverlayHost>
	</KontourKit>
</KontourTheme>
```

A destination or a tab with an `href` then knows when its page is the one that is
open. The marked element moves as pages change, while the bars outside it stay where
they are. `usePageBack()` has the way back for a `TopBar`.

By default a phone's back button leaves the page. To have it close a sheet or a full
dialog instead, bind its `visible` to that of a `new OverlayHistory('filters')`,
from the same package.
<!--/svelte-->
