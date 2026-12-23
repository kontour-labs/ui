<script lang="ts">
	import { untrack } from 'svelte';
	import { page } from '$app/state';
	import { KontourTheme, OverlayHost, type ContrastLevel } from '@kontour-labs/ui';
	import { Appearance } from '@kontour-labs/ui-kit';
	import '@kontour-labs/ui/fonts.css';
	import { provideAppearance } from '#lib/appearance.ts';

	let { children, data } = $props();

	const appearance = untrack(() => new Appearance(data.appearance));
	provideAppearance(appearance);

	// In the address, so that a test, or somebody sharing what they see, gets
	// the same page. Nothing there follows the reader's device.
	const asked = (name: string) => page.url.searchParams.get(name);
	const dark = $derived(asked('theme') === null ? appearance.choices.darkTheme : asked('theme') === 'dark');
	const contrast = $derived((asked('contrast') as ContrastLevel | null) ?? undefined);
	// For the tests, which have to know when a press will be heard.
	$effect(() => {
		document.documentElement.dataset.hydrated = '';
	});

	const reduceMotion = $derived(asked('motion') === null ? undefined : asked('motion') === 'reduced');
</script>

<KontourTheme darkTheme={dark} {contrast} {reduceMotion} locale={asked('locale') ?? undefined}>
	{#if asked('host') === 'none'}
		<!-- For the tests of what can do without one. -->
		{@render children()}
	{:else}
		<!-- The host does what this one demo is of, for the whole page. -->
		<OverlayHost clearFocusOnTap={!page.url.pathname.endsWith('/clear-focus-on-tap')}>{@render children()}</OverlayHost>
	{/if}
</KontourTheme>

<style>
	:global(html) {
		background-color: var(--k-colour-background);
	}
	:global(body) {
		margin: 0;
	}
</style>
