<!-- What every page of it is in: the destinations stand still, and the page moves. -->
<script lang="ts">
	import { page } from '$app/state';
	import { NavigationSuiteScaffold, NavItem, TopBar, usePageBack } from '@kontour-labs/ui';
	import { IconMapPin, IconRoute, IconStar, IconUser } from '@tabler/icons-svelte-runes';

	let { children } = $props();
	const back = usePageBack();
	// A trip has a bar of its own beside the list, and is the whole page on a phone.
	const bar = $derived(!page.params.id || !page.url.pathname.startsWith('/app/trips'));
</script>

<NavigationSuiteScaffold>
	{#snippet destinations()}
		<NavItem label="Stops" icon={IconMapPin} href="/app/stops" />
		<NavItem label="Trips" icon={IconRoute} href="/app/trips" />
		<NavItem label="Saved" icon={IconStar} href="/app/saved" />
		<NavItem label="Account" icon={IconUser} href="/app/account" />
	{/snippet}
	<div class="page" data-k-page>
		{#if bar}<TopBar label={page.data.title} onBack={back.current} />{/if}
		<main>{@render children()}</main>
	</div>
</NavigationSuiteScaffold>

<style>
	.page {
		box-sizing: border-box;
		min-height: 100dvh;
		padding-bottom: var(--k-navigation-suite-bottom);
		background-color: var(--k-colour-background);
	}
	main {
		display: grid;
		gap: var(--k-spacing-md);
		padding: var(--k-spacing-md);
	}
</style>
