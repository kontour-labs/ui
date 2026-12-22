<!-- What every page of it is in: the destinations stand still, and the page moves. -->
<script lang="ts">
	import { page } from '$app/state';
	import { isCurrentPage, Scaffold, TopBar, usePageBack } from '@kontour-labs/ui';

	let { children } = $props();
	const back = usePageBack();
	// A trip has a bar of its own beside the list, and is the whole page on a phone.
	const bar = $derived(!page.params.id || !page.url.pathname.startsWith('/app/trips'));
	const links = [
		{ href: '/app/stops', name: 'Stops' },
		{ href: '/app/trips', name: 'Trips' },
		{ href: '/app/saved', name: 'Saved' },
		{ href: '/app/account', name: 'Account' },
	];
</script>

<Scaffold>
	{#snippet bottomBar()}
		<nav aria-label="Main">
			{#each links as { href, name } (href)}
				<a {href} aria-current={isCurrentPage(href, page.url) ? 'page' : undefined}>{name}</a>
			{/each}
		</nav>
	{/snippet}
	<div class="page" data-k-page>
		{#if bar}<TopBar label={page.data.title} onBack={back.current} />{/if}
		<main>{@render children()}</main>
	</div>
</Scaffold>

<style>
	nav {
		display: flex;
		gap: var(--k-spacing-md);
		padding: var(--k-spacing-md);
		background-color: var(--k-colour-surface);
	}
	.page {
		flex: 1;
		background-color: var(--k-colour-background);
	}
	main {
		display: grid;
		gap: var(--k-spacing-md);
		padding: var(--k-spacing-md);
	}
</style>
