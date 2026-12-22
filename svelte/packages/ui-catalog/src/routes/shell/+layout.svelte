<!--
A small app in the whole window, whose destinations are its own pages: what no
box in a page can show, which is the first paint, the address, and what is kept
as the window changes. `?surface=` and the rest set the scaffold.
-->
<script lang="ts">
	import { navigating, page } from '$app/state';
	import { Badge, Button, NavGroup, NavigationSuiteScaffold, NavigationSuiteState, NavItem, NavSearch, NavSearchState, provideCurrentPage, Text, TextField, ToastHost, ToastHostState, type NavBarStyle, type NavigationSuitePadding, type NavigationSuiteType } from '@kontour-labs/ui';
	import { IconHome, IconMap, IconRoute, IconStar } from '@tabler/icons-svelte-runes';

	let { children: here } = $props();
	const asked = (name: string) => page.url.searchParams.get(name) ?? undefined;
	provideCurrentPage(
		() => new URL(page.url.href),
		() => (navigating.to ? new URL(navigating.to.url.href) : undefined),
	);
	const suite = new NavigationSuiteState();
	const search = new NavSearchState();
	const toasts = new ToastHostState();
	const to = (path: string) => `/shell${path}${page.url.search}`;
	let open = $state(true);
</script>

{#snippet field()}<NavSearch state={search} placeholder="Search stops" />{/snippet}

<NavigationSuiteScaffold
	state={suite}
	type={asked('surface') as NavigationSuiteType | undefined}
	barStyle={asked('bar') as NavBarStyle | undefined}
	showLabels={asked('labels') !== undefined}
	search={asked('search') === undefined ? undefined : field}
	searchIndex={asked('search') ? Number(asked('search')) : undefined}
	railExpandable
>
	{#snippet destinations()}
		<NavItem label="Home" icon={IconHome} href={to('')} match="page" />
		<NavItem label="Map" icon={IconMap} href={to('/map')}>
			{#snippet badge()}<Badge count={2} />{/snippet}
		</NavItem>
		<NavGroup label="Routes" icon={IconRoute} bind:expanded={open}>
			<NavItem label="950" href={to('/950')} />
			<NavItem label="998" href={to('/998')} />
		</NavGroup>
		<NavItem label="Saved" icon={IconStar} href={to('/saved')} />
	{/snippet}
	{#snippet children(padding: NavigationSuitePadding)}
		<main data-covered={padding.bottom}>
			{@render here()}
			<TextField label="Note" />
			<Button onclick={() => toasts.show('Saved')}>Save</Button>
			{#each { length: 40 }, line (line)}<Text>Line {line + 1}</Text>{/each}
		</main>
	{/snippet}
</NavigationSuiteScaffold>
<ToastHost state={toasts} />

<style>
	main {
		display: grid;
		gap: var(--k-spacing-md);
		padding: var(--k-spacing-md);
		padding-bottom: calc(var(--k-spacing-md) + var(--k-navigation-suite-bottom));
	}
</style>
