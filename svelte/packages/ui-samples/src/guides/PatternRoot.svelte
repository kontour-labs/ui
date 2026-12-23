<!-- Once, in the root `+layout.svelte`: the theme every component reads, and the
     host every dialog, sheet, menu and toast draws in. Not per page. -->
<script lang="ts">
	import { KontourTheme, OverlayHost } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<KontourTheme>
	<OverlayHost>
		{@render children()}
	</OverlayHost>
</KontourTheme>
