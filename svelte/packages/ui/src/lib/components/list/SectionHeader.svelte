<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';

	export interface SectionHeaderProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'title'> {
		/** What the rows under it are. A heading. */
		title?: Slot;
		/** A line under the title. */
		supporting?: Slot;
		/** A control at the end, such as a `TextButton`. */
		action?: Snippet;
		/** What level of heading the title is: 2, under a page's own title. */
		headingLevel?: 1 | 2 | 3 | 4 | 5 | 6;
	}
</script>

<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';

	let { title, supporting, action, headingLevel = 2, class: className, ...rest }: SectionHeaderProps = $props();
</script>

<!--
@component
A heading over a group of rows, which starts where the words of a row do.

```svelte
<SectionHeader title="Nearby" supporting="Within a ten-minute walk" />
```

A `ListSection` has one of its own.
-->
<div {...rest} class={['header', className]}>
	<div class="words">
		{#if title}<svelte:element this={`h${headingLevel}`} class="title k-type-label-medium"><SlotContent content={title} /></svelte:element>{/if}
		{#if supporting}<div class="supporting k-type-body-small"><SlotContent content={supporting} /></div>{/if}
	</div>
	{@render action?.()}
</div>

<style>
	.header {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		width: 100%;
		/* A section says how far in, by what is under it. */
		padding-block: var(--k-spacing-md) var(--k-spacing-xxs);
		padding-inline: var(--k-section-inset, var(--k-spacing-md)) var(--k-spacing-xs);
	}
	.words {
		flex: 1;
		min-width: 0;
		overflow-wrap: break-word;
	}
	.title {
		margin: 0;
		color: var(--k-colour-content-muted);
		text-box: var(--k-text-box, trim-both text);
	}
	.supporting {
		color: var(--k-colour-content-subtle);
		text-box: var(--k-text-box, trim-both text);
	}
</style>
