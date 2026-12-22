<script lang="ts">
	import type { Snippet } from 'svelte';
	import { isRedacted } from './redaction.ts';

	let { children }: { children?: Snippet } = $props();
	const redacted = isRedacted();
</script>

<!-- Whatever words a component shows, or a bar for each line of them. No space round them, which would be a word of its own. -->
{#if redacted()}<span class="k-bars" aria-hidden="true">{@render children?.()}</span>{:else}{@render children?.()}{/if}
