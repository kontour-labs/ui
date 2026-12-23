<script lang="ts">
	import { KontourTheme, OverlayHost } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<!-- One host at the root of the window, in `+layout.svelte`. Every dialog, menu,
     popover and tooltip below it draws into this, above everything and clipped
     by nothing. -->
<KontourTheme>
	<OverlayHost>
		{@render children()}
	</OverlayHost>
</KontourTheme>
