<script lang="ts">
	import { KontourTheme, useTheme } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
	const theme = useTheme();
</script>

<KontourTheme formats={theme.formats.withConventions({ hourCycle: 'h23' })}>{@render children()}</KontourTheme>
