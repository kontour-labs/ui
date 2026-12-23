<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { RowHeaderProps } from './RowHeader.svelte';

	export interface DisclosureListItemProps extends RowHeaderProps {
		/** What opens: more about the row, under its words. */
		children: Snippet;
		/** Whether it is open. `bind:expanded` keeps yours in step. */
		expanded?: boolean;
		/** Hears each change the reader makes, by a press or by finding a word that is inside it. */
		onExpandedChange?: (expanded: boolean) => void;
		/** Where the row sits in a run of them, which decides its corners. In a `ListGroup` it knows by itself. */
		position?: GroupPosition;
	}
</script>

<script lang="ts">
	import { inGroup } from '../../foundation/group-context.ts';
	import '../display/unfolds.css';
	import RowHeader from './RowHeader.svelte';

	let { children, expanded = $bindable(false), onExpandedChange, position, class: className, style, ...header }: DisclosureListItemProps = $props();

	const grouped = inGroup();

	/** The browser opens it, for a press and for a word found on the page, and says so afterwards. */
	const toggled = (event: Event & { currentTarget: HTMLDetailsElement }) => {
		const { open } = event.currentTarget;
		if (open === expanded) return;
		expanded = open;
		onExpandedChange?.(open);
	};
</script>

<!--
@component
A row that opens on more of itself, in the one card.

```svelte
<DisclosureListItem label="Why is my train late?">
	<Text>Trains give way to freight between Midland and Bellevue.</Text>
</DisclosureListItem>
```

Where what opens is more rows, `ExpandingListItem`. It is the browser's own
`<details>`, so it opens before JavaScript has loaded, and a word inside it is found
by the browser's search while it is shut.
-->
<details
	class={['card', 'k-unfolds', 'k-group-row', 'k-row-ground', className]}
	{style}
	open={expanded}
	data-position={position ?? (grouped ? 'grouped' : 'only')}
	data-lines={header.supporting || header.overline ? 'two' : 'one'}
	data-disabled={header.disabled ? '' : undefined}
	data-led={header.leading ? '' : undefined}
	ontoggle={toggled}
>
	<RowHeader {...header} class="k-disclosure-header" />
	<div class="k-fold">
		<div class="body k-type-body-medium">{@render children()}</div>
	</div>
</details>

<style>
	.card {
		width: 100%;
	}
	/* The press is the header's, whose foot is square while there is something under it. */
	.card > :global(.k-disclosure-header) {
		--_top: var(--_radius-start, var(--_radius));
		--_foot: var(--_radius-end, var(--_radius));
		border-radius: var(--_top) var(--_top) var(--_foot) var(--_foot);
		corner-shape: inherit;
		transition: border-radius calc(var(--k-motion-duration-default) * var(--k-motion-amount)) var(--k-motion-easing-standard);
	}
	.card[open] > :global(.k-disclosure-header) {
		--_foot: min(var(--_radius), calc(4px * var(--k-corner-scale)));
	}
	/* Inside it, or the edge of the card would look to be the header's. */
	.card > :global(.k-disclosure-header:focus-visible) {
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}
	.body {
		padding: 0 var(--k-spacing-md) var(--k-spacing-md);
		color: var(--k-colour-content-muted);
		overflow-wrap: break-word;
	}
	/* Under the words, and not the glyph. */
	.card[data-led] > .k-fold > .body {
		padding-inline-start: calc(2 * var(--k-spacing-md) + var(--k-sizing-icon-large));
	}
	.card[data-disabled] > .k-fold > .body {
		color: var(--k-colour-content-disabled);
	}
</style>
