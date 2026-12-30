<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { Length } from '../../theme/css.ts';
	import type { RowHeaderProps } from './RowHeader.svelte';

	export interface ExpandingListItemProps extends RowHeaderProps {
		/** The rows it opens on: `ListItem` or any other that takes a `position`, which they don't need here. */
		children?: Snippet;
		/** Whether it is open. `bind:expanded` keeps yours in step. */
		expanded?: boolean;
		/** Hears each change the reader makes, by a press or by finding a word that is inside it. */
		onExpandedChange?: (expanded: boolean) => void;
		/** Where the whole of it sits in a run of rows, which decides its corners. In a `ListGroup` it knows by itself. */
		position?: GroupPosition;
		/** The gap between its rows. A hairline, where it is left out. */
		spacing?: Length;
	}
</script>

<script lang="ts">
	import { provideGroup } from '../../foundation/group-context.ts';
	import { lengthValue, styles } from '../../theme/css.ts';
	import '../display/unfolds.css';
	import ListItem from './ListItem.svelte';
	import RowHeader from './RowHeader.svelte';

	let { children, expanded = $bindable(false), onExpandedChange, position, spacing, class: className, style, ...header }: ExpandingListItemProps = $props();

	provideGroup();
	let rows = $state<HTMLElement>();

	/** What a row that doesn't open has of it: nothing that a press is for. */
	const plain = $derived.by(() => {
		const { chevron: _, onclick: __, ...rest } = header;
		return rest as object;
	});

	const toggled = (event: Event & { currentTarget: HTMLDetailsElement }) => {
		const { open } = event.currentTarget;
		if (open === expanded) return;
		expanded = open;
		onExpandedChange?.(open);
	};
</script>

<!--
@component
A row that opens on more rows, which join the group it is in.

```svelte
<ExpandingListItem label="Perth Underground" supporting="4 platforms">
	<ListItem label="Platform 1" supporting="Mandurah line" />
	<ListItem label="Platform 2" supporting="Joondalup line" />
</ExpandingListItem>
```

Where what opens is more about the row and not more places to go,
`DisclosureListItem`. It is the browser's own `<details>`, so it opens before
JavaScript has loaded. With no rows in it, it is a row that doesn't open.
-->
{#if children}
	<details
		class={['expanding', 'k-unfolds', className]}
		style={styles({ '--_spacing': lengthValue(spacing) }, style)}
		open={expanded}
		data-k-row
		data-position={position}
		data-disabled={header.disabled ? '' : undefined}
		ontoggle={toggled}
	>
		<RowHeader
			{...header}
			class="k-group-row k-row-ground"
			data-position="grouped"
			data-lines={header.supporting || header.overline ? 'two' : 'one'}
			onclick={(event) => {
				// Rows that were all taken away leave it with nothing to open.
				if (!rows?.childElementCount) event.preventDefault();
				header.onclick?.(event);
			}}
		/>
		<div class="k-fold">
			<div bind:this={rows} class="rows k-group">{@render children()}</div>
		</div>
	</details>
{:else}
	<ListItem
		{...plain}
		class={className}
		{style}
		{position}
		label={header.label}
	/>
{/if}

<style>
	.expanding {
		/* Its own, and not that of a group it is in. */
		--_spacing: initial;
		width: 100%;
	}
	.expanding > :global(summary) {
		transition: border-radius calc(var(--k-motion-duration-default) * var(--k-motion-amount)) var(--k-motion-easing-standard);
	}
	/* Open, there is a row after the header, and the last of the rows ends as the whole of it does. */
	.expanding[open]:has(> .k-fold > .rows > :global(*)) > :global(summary) {
		--k-joined-end: 1;
	}
	.rows {
		--k-group-end: var(--k-joined-end, 0);
		--_gap: var(--_spacing, var(--k-list-item-spacing));
		display: flex;
		flex-direction: column;
		gap: var(--_gap);
		padding-block-start: var(--_gap);
	}
	.rows > :global(*) {
		--k-joined-start: 1;
	}
	.rows > :global(:last-child) {
		--k-joined-end: var(--k-group-end);
	}
	/* A chevron on a row that opens on nothing is a promise it can't keep. */
	.expanding:not(:has(> .k-fold > .rows > :global(*))) > :global(summary) {
		pointer-events: none;
	}
	.expanding:not(:has(> .k-fold > .rows > :global(*))) > :global(summary .k-row-chevron) {
		visibility: hidden;
	}
</style>
