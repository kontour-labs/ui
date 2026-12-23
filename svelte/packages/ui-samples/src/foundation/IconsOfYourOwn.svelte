<script lang="ts">
	import type { Snippet } from 'svelte';
	import { KontourTheme } from '@kontour-labs/ui';
	import { IconCaretDown, IconSquareX } from '@tabler/icons-svelte-runes';

	let { children }: { children: Snippet } = $props();
</script>

<KontourTheme icons={{ close: IconSquareX, chevronDown: IconCaretDown }}>
	{@render children()}
</KontourTheme>
