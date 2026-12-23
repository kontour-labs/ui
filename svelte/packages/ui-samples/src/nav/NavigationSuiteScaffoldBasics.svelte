<script lang="ts">
	import { Badge, NavigationSuiteScaffold, NavItem } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconStar } from '@tabler/icons-svelte-runes';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<!-- A bar on a phone, a rail on a tablet, a sidebar on a desktop, chosen from
     the window's width, so the page in it says nothing about which. -->
<NavigationSuiteScaffold railExpandable>
	{#snippet destinations()}
		<NavItem label="Home" icon={IconHome} href="/" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
		<NavItem label="Alerts" icon={IconBell} href="/alerts">
			{#snippet badge()}<Badge count={3} />{/snippet}
		</NavItem>
	{/snippet}

	<main data-k-page style="padding-bottom: var(--k-navigation-suite-bottom)">
		{@render children()}
	</main>
</NavigationSuiteScaffold>
