<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';

	/** The parts an `EmptyState`, an `ErrorState` and a `LoadingState` have in common. */
	export interface StateParts extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'title' | 'role'> {
		/** What is going on, in a few words. */
		title?: Slot;
		/** A sentence about why, or what to do. */
		message?: Slot;
		/** The illustration above it all. */
		leading?: Slot;
		/** The way out, as a control. */
		action?: Slot;
	}
</script>

<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';

	let {
		title,
		message,
		leading,
		action,
		tone = 'quiet',
		class: className,
		...rest
	}: StateParts & {
		/** What the illustration is tinted, and whether it is said over whatever is being read. */
		tone?: 'quiet' | 'fault';
	} = $props();
</script>

<!-- A live region, so that a screen that turns out to be empty says so without being looked for. -->
<div {...rest} role={tone === 'fault' ? 'alert' : 'status'} class={['state', className]} data-tone={tone}>
	{#if leading}<span class="leading"><SlotContent content={leading} /></span>{/if}
	{#if title}<div class="title k-type-title-medium"><SlotContent content={title} /></div>{/if}
	{#if message}<div class="message k-type-body-medium"><SlotContent content={message} /></div>{/if}
	{#if action}<div class="action"><SlotContent content={action} /></div>{/if}
</div>

<style>
	.state {
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: var(--k-spacing-xs);
		width: 100%;
		padding: var(--k-spacing-lg);
		text-align: center;
	}

	.leading {
		--k-icon-size: 40px;
		display: flex;
		padding-bottom: var(--k-spacing-xs);
		color: var(--k-colour-content-subtle);
	}

	.state[data-tone='fault'] .leading {
		color: var(--k-colour-danger-on-container);
	}

	.title,
	.message {
		text-box: var(--k-text-box, trim-both text);
	}

	.message {
		max-width: 320px;
		color: var(--k-colour-content-muted);
	}

	.action {
		padding-top: var(--k-spacing-sm);
	}
</style>
