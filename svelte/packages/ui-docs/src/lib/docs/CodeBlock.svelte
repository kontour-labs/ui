<script lang="ts">
	import { IconCheck, IconCopy } from '@tabler/icons-svelte-runes';
	import { IconButton } from '@kontour-labs/ui';
	import Scroller from './Scroller.svelte';

	let { html, language }: { html: string; language: string } = $props();
	const names: Record<string, string> = { kotlin: 'Kotlin', svelte: 'Svelte', ts: 'TypeScript', js: 'JavaScript', css: 'CSS', html: 'HTML', sh: 'Shell', toml: 'TOML', json: 'JSON', diff: 'Changes' };

	let code = $state<HTMLElement>();
	let copied = $state(false);
	let wait: ReturnType<typeof setTimeout>;
	async function copy() {
		await navigator.clipboard.writeText(code!.textContent);
		// The clipboard can't be seen, so a button that changed nothing would seem to have failed.
		copied = true;
		clearTimeout(wait);
		wait = setTimeout(() => (copied = false), 2000);
	}
</script>

<div class="block">
	<Scroller label="{names[language] ?? 'Text'} code"><pre class="code"><code bind:this={code}>{@html html}</code></pre></Scroller>
	<IconButton class="copy" size="small" icon={copied ? IconCheck : IconCopy} aria-label={copied ? 'Copied' : 'Copy the code'} onclick={copy} />
</div>

<style>
	.block {
		position: relative;
		overflow: hidden;
		border-radius: var(--k-shape-small);
		background: var(--k-colour-surface-sunken);
	}
	pre {
		width: max-content;
		min-width: 100%;
		box-sizing: border-box;
		margin: 0;
		padding: var(--k-spacing-md);
		padding-inline-end: 56px;
		color: var(--k-colour-code-plain);
		font: var(--k-type-body-small-size) / 1.6 var(--k-font-mono);
		/* Code is read from the left, whatever the page is. */
		tab-size: 2;
		direction: ltr;
		text-align: left;
	}
	pre code {
		font: inherit;
	}
	.block :global(.copy) {
		position: absolute;
		top: var(--k-spacing-xxs);
		inset-inline-end: var(--k-spacing-xxs);
		background: var(--k-colour-surface-sunken);
		/* Code that runs on to the edge doesn't come out again beside the button. */
		box-shadow: var(--k-spacing-xs) 0 0 var(--k-colour-surface-sunken);
	}
</style>
