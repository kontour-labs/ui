<script lang="ts">
	import type { Snippet } from 'svelte';
	import { providePageBack } from '../motion/page-back.ts';

	let { back, children }: { back: () => (() => void) | undefined; children: Snippet } = $props();

	providePageBack(() => back());
</script>

{@render children()}
