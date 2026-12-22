<script lang="ts">
	import type { Snippet } from 'svelte';
	import Words from '../../foundation/Words.svelte';
	import Spinner from '../display/Spinner.svelte';

	/**
	 * What a control says, exchanged for a spinner while it works. One of them for
	 * everything that can be `loading`, so that they all do it alike. It goes in a
	 * grid, whose one cell the two share.
	 */
	let { loading, said, children }: { loading: boolean; /** What a screen reader hears, where the control isn't named by an attribute. */ said?: string; children: Snippet } =
		$props();
</script>

<span class="content" data-loading={loading ? '' : undefined}><Words>{@render children()}</Words></span>
{#if loading}
	<span class="spinner"><Spinner /></span>
	{#if said}<span class="said">{said}</span>{/if}
{/if}

<style>
	.content {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		gap: var(--_gap);
		grid-area: 1 / 1;
		transition:
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-tween-fast);
	}

	/* Still there underneath, and still measured, so that the control keeps its width. */
	.content[data-loading] {
		opacity: 0;
		scale: 0.6;
	}

	.spinner {
		grid-area: 1 / 1;
		transition:
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-tween-fast);
	}

	@starting-style {
		.spinner {
			opacity: 0;
			scale: 0.6;
		}
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
