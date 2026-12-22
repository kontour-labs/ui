<script lang="ts">
	import { page } from '$app/state';
	import { isCurrentPage, Text, usePageBack } from '@kontour-labs/ui';

	let { children } = $props();
	const back = usePageBack();
	const links = [
		{ href: '/app/stops', name: 'Stops' },
		{ href: '/app/trips', name: 'Trips' },
		{ href: '/app/saved', name: 'Saved' },
		{ href: '/app/account', name: 'Account' },
	];
</script>

<nav aria-label="Main">
	{#each links as { href, name } (href)}
		<a {href} aria-current={isCurrentPage(href, page.url) ? 'page' : undefined}>{name}</a>
	{/each}
</nav>
<main data-k-page>
	{#if back.current}<button onclick={back.current}>Back</button>{/if}
	<Text as="h1" textStyle="headlineSmall">{page.data.title}</Text>
	{@render children()}
</main>

<style>
	nav {
		display: flex;
		gap: var(--k-spacing-md);
		padding: var(--k-spacing-md);
	}
	main {
		display: grid;
		gap: var(--k-spacing-md);
		padding: var(--k-spacing-md);
		background-color: var(--k-colour-background);
	}
</style>
