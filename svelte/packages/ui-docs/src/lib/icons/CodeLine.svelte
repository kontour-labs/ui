<!-- A line of code that scrolls sideways if it has to, with a button that says it has copied it. -->
<script lang="ts">
	import { IconCheck, IconCopy } from '@tabler/icons-svelte-runes';
	import { IconButton } from '@kontour-labs/ui';
	import Scroller from '#lib/docs/Scroller.svelte';

	let { code, what }: { code: string; what: string } = $props();

	let copied = $state(false);
	let wait: ReturnType<typeof setTimeout>;
	async function copy() {
		await navigator.clipboard.writeText(code);
		copied = true;
		clearTimeout(wait);
		wait = setTimeout(() => (copied = false), 2000);
	}
</script>

<div class="line">
	<Scroller label="The {what}" class="scrolls"><code>{code}</code></Scroller>
	<IconButton size="small" icon={copied ? IconCheck : IconCopy} aria-label={copied ? 'Copied' : `Copy the ${what}`} onclick={copy} />
</div>

<style>
	.line {
		display: flex;
		align-items: center;
		border-radius: var(--k-shape-small);
		background: var(--k-colour-surface-sunken);
	}
	.line > :global(.scrolls) {
		flex: 1;
		min-width: 0;
		padding: var(--k-spacing-sm);
		/* Code is read from the left, whatever the page is. */
		direction: ltr;
	}
	code {
		color: var(--k-colour-code-plain);
		font: var(--k-type-body-small-size) / 1.5 var(--k-font-mono);
		white-space: pre;
	}
</style>
