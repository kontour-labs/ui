<!-- The app's destinations, round every page. The bar stays, and the page moves. -->
<script lang="ts">
	import { NavigationSuiteScaffold, NavItem } from '@kontour-labs/ui';
	import { IconMapPin, IconStar } from '@tabler/icons-svelte-runes';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<NavigationSuiteScaffold>
	{#snippet destinations()}
		<NavItem label="Departures" icon={IconMapPin} href="/departures" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
	{/snippet}
	<div class="page" data-k-page>{@render children()}</div>
</NavigationSuiteScaffold>

<style>
	.page {
		padding-bottom: var(--k-navigation-suite-bottom);
		background-color: var(--k-colour-background);
	}
</style>
