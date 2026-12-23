<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { ListItemSplit } from './list-item-split.ts';

	export interface SplitListItemProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Two `ListItem`s: the half at the start, and the half at the end. */
		children: Snippet;
		/** How they share the width. */
		split?: ListItemSplit;
		/** Where the pair sits in a run of rows, which decides its outside corners. In a `ListGroup` it knows by itself. */
		position?: GroupPosition;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { inGroup } from '../../foundation/group-context.ts';
	import { styles } from '../../theme/css.ts';
	import { splitShares } from './list-item-split.ts';

	let { children, split = 'halves', position, class: className, style, ...rest }: SplitListItemProps = $props();

	const grouped = inGroup();
	const shares = $derived(splitShares(split));

	/** How tall the row is, once it has been looked at. */
	let side = $state<number>();
	/**
	 * Keeps the square as wide as the row is tall, which a stylesheet can only do for
	 * a row whose words don't wrap: how tall it is depends on how wide the words are,
	 * and that on the square.
	 */
	const squares: Attachment<HTMLElement> = (pair) => {
		const watching = new ResizeObserver(() => (side = pair.offsetHeight));
		watching.observe(pair);
		return () => watching.disconnect();
	};
</script>

<!--
@component
Two rows side by side as one row of a list, each with its own press.

```svelte
<SplitListItem split="autoSquare">
	<ListItem label="Perth Underground" supporting="Platform 2" onclick={open} />
	<ListItem role="checkbox" selected={saved} aria-label="Save Perth Underground" onclick={save}>
		{#snippet leading()}<Icon icon={IconStar} />{/snippet}
	</ListItem>
</SplitListItem>
```

What a square half holds is in its middle, which is for a glyph or a word or two. One
that is only a glyph needs an `aria-label`.
-->
<div
	{...rest}
	class={['pair', 'k-group-row', className]}
	data-position={position ?? (grouped ? 'grouped' : 'only')}
	data-k-square={shares.square}
	style={styles({ 'grid-template-columns': shares.columns, '--_square': shares.square && side && `${side}px` }, style)}
	{@attach shares.square && squares}
>
	{@render children()}
</div>

<style>
	.pair {
		/* What the halves' outside corners go by: a half's own joins are the pair's to say. */
		--k-pair-start: var(--k-joined-start, 0);
		--k-pair-end: var(--k-joined-end, 0);
		--_square: max(var(--k-list-item-min-height), var(--k-sizing-min-touch-target));
		/* Half a row is narrow: at twice the size, two lines cut a stop's name short. */
		--k-label-lines: none;
		display: grid;
		gap: var(--k-list-item-spacing);
		width: 100%;
	}
	/* A row of two lines is as tall before the page's JavaScript has looked. */
	.pair:has(> :global([data-lines='two'])) {
		--_square: max(var(--k-list-item-two-line-min-height), var(--k-sizing-min-touch-target));
	}
	.pair > :global(.k-group-row:is(:first-child, :last-child)),
	.pair > :global(.k-group-row:is(:first-child, :last-child) > .k-press)::after {
		--_flat: min(var(--_radius), calc(4px * var(--k-corner-scale)));
		--_top: min(var(--_radius), calc(var(--_flat) + (1 - var(--k-pair-start)) * 9999px));
		--_foot: min(var(--_radius), calc(var(--_flat) + (1 - var(--k-pair-end)) * 9999px));
		border-radius: var(--_flat);
	}
	.pair > :global(.k-group-row:first-child),
	.pair > :global(.k-group-row:first-child > .k-press)::after {
		border-start-start-radius: var(--_top);
		border-end-start-radius: var(--_foot);
	}
	.pair > :global(.k-group-row:last-child),
	.pair > :global(.k-group-row:last-child > .k-press)::after {
		border-start-end-radius: var(--_top);
		border-end-end-radius: var(--_foot);
	}
</style>
