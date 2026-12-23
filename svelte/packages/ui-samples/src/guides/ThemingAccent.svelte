<script lang="ts">
	import { KontourTheme } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<!-- One set of colours for light and one for dark. What is left out keeps the default. -->
<KontourTheme
	colours={{
		light: {
			accent: { solid: '#0B6E99', onSolid: '#FFFFFF', container: '#E3F2FA', onContainer: '#083D55', border: '#BEE0EF' },
			focusRing: '#0B6E99',
		},
		dark: {
			accent: { solid: '#4FC3F7', onSolid: '#002E3F', container: '#0A2A38', onContainer: '#B3E5FC', border: '#17495E' },
			focusRing: '#4FC3F7',
		},
	}}
>
	{@render children()}
</KontourTheme>
