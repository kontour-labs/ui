<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';

	export interface KeyValueItemProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What the fact is called. */
		label: Slot;
		/** The fact, where it is only words. */
		value?: string;
		/** The fact, where it is more than words. */
		children?: Snippet;
		/** What a screen reader says for a value that is only a picture: "yes" for a tick. */
		announcement?: string;
	}
</script>

<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';
	import Words from '../../foundation/Words.svelte';
	import { useKeyValueList } from './key-value.ts';

	const list = useKeyValueList();

	let { label, value, children, announcement, class: className, ...rest }: KeyValueItemProps = $props();
</script>

<!--
@component
One fact in a `KeyValueList`.

```svelte
<KeyValueItem label="Fare" value="$3.20" />
```
-->
<div {...rest} class={['row', className]} data-compact={list.compact ? '' : undefined}>
	<dt class={[!list.compact && 'k-type-body-medium']}><span class="lines"><SlotContent content={label} /></span></dt>
	<dd class={[!list.compact && 'k-type-body-medium']}>
		{#if announcement !== undefined}<span class="said">{announcement}</span>{/if}
		<span class="lines" aria-hidden={announcement === undefined ? undefined : 'true'}>
			{#if children}<Words>{@render children()}</Words>{:else}<Words>{value}</Words>{/if}
		</span>
	</dd>
</div>

<style>
	.row {
		display: grid;
		grid-column: 1 / -1;
		grid-template-columns: subgrid;
		align-items: start;
		padding-block: var(--_row);
	}
	/* Between two rows, as each `HorizontalDivider` is in Compose, and part of the height as that is. */
	:global([data-dividers]) > :global(dl) > .row + :global(.row) {
		border-block-start: var(--k-sizing-divider-thickness) solid var(--k-colour-outline);
	}
	:global([data-stacked]) > :global(dl) > .row {
		row-gap: var(--k-spacing-xxs);
	}

	dt,
	dd {
		position: relative;
		display: flex;
		min-width: 0;
		margin: 0;
	}
	dt {
		min-width: var(--_label-width);
		color: var(--k-colour-content-muted);
	}
	:global([data-stacked]) > :global(dl) > .row > dt {
		min-width: 0;
	}
	.row[data-compact] > dt {
		color: inherit;
	}
	dd {
		--k-icon-size: var(--k-sizing-icon-small);
	}

	.lines {
		display: -webkit-box;
		overflow: hidden;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		min-width: 0;
		overflow-wrap: anywhere;
		text-box: var(--k-text-box, trim-both text);
	}
	dd > .lines {
		-webkit-line-clamp: 4;
		line-clamp: 4;
	}
	/* A swatch or an icon beside the words, centred on them. */
	.lines:has(> :global(:is(.icon, svg, img))) {
		display: flex;
		align-items: center;
	}
	.row[data-compact] > dt > .lines {
		gap: var(--k-spacing-xs);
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
