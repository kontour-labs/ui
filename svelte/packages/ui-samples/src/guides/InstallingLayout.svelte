<!-- src/routes/+layout.svelte -->
<script lang="ts">
	import '@kontour-labs/ui/fonts.css';
	import { KontourTheme, OverlayHost } from '@kontour-labs/ui';
	import { Appearance, KontourKit, type AppearanceChoices } from '@kontour-labs/ui-kit';
	import { untrack, type Snippet } from 'svelte';

	let { children, data }: { children: Snippet; data: { appearance: AppearanceChoices } } = $props();

	// What the reader has chosen, which `appearance.choose({ darkTheme: true })` changes.
	const appearance = untrack(() => new Appearance(data.appearance));
</script>

<KontourTheme {...appearance.choices}>
	<KontourKit>
		<OverlayHost>
			<div data-k-page>{@render children()}</div>
		</OverlayHost>
	</KontourKit>
</KontourTheme>

<style>
	:global(html) {
		background-color: var(--k-colour-background);
	}
	:global(body) {
		margin: 0;
	}
</style>
