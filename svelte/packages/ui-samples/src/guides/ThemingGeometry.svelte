<script lang="ts">
	import { KontourTheme, squareShapes } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<KontourTheme shapes={squareShapes({ corner: 3 })} componentDefaults={{ uppercaseLabels: true, buttonPaddingMedium: 16, navRailExpandedWidth: 240 }}>
	{@render children()}
</KontourTheme>
