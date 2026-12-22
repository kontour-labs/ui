<script lang="ts">
	import { page } from '$app/state';
	import { KontourTheme, OverlayHost, type ContrastLevel } from '@kontour-labs/ui';
	import '@kontour-labs/ui/fonts.css';

	let { children } = $props();

	// In the address, so that a test, or somebody sharing what they see, gets
	// the same page. Nothing there follows the reader's device.
	const asked = (name: string) => page.url.searchParams.get(name);
	const dark = $derived(asked('theme') === null ? undefined : asked('theme') === 'dark');
	const contrast = $derived((asked('contrast') as ContrastLevel | null) ?? undefined);
	// For the tests, which have to know when a press will be heard.
	$effect(() => {
		document.documentElement.dataset.hydrated = '';
	});

	const reduceMotion = $derived(asked('motion') === null ? undefined : asked('motion') === 'reduced');
</script>

<KontourTheme darkTheme={dark} {contrast} {reduceMotion} locale={asked('locale') ?? undefined}>
	<!-- The page about letting go of the focus does it for itself, and shows it not being done. -->
	<OverlayHost clearFocusOnTap={!page.url.pathname.endsWith('/clear-focus-on-tap')}>{@render children()}</OverlayHost>
</KontourTheme>

<style>
	:global(html) {
		background-color: var(--k-colour-background);
	}
	:global(body) {
		margin: 0;
	}
</style>
