<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';

	export interface KeyValueListProps extends Omit<HTMLAttributes<HTMLDListElement>, 'children'> {
		/** The rows: a `<KeyValueItem>` each. */
		children: Snippet;
		/** The least the column of labels is wide. A longer label widens it for every row. */
		labelWidth?: Length;
		/** A rule between one row and the next. */
		showDividers?: boolean;
		/** Close together and only as wide as it has to be, in the type and colour of what it is in: for a tooltip. */
		compact?: boolean;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { lengthValue, styles } from '../../theme/css.ts';
	import { provideKeyValueList } from './key-value.ts';

	let { children, labelWidth, showDividers = false, compact = false, class: className, style, ...rest }: KeyValueListProps = $props();

	provideKeyValueList({
		get compact() {
			return compact;
		},
	});

	/** Whether there is no room for two columns, and each value goes under its label. */
	let stacked = $state(false);

	// Asked of a strip as wide as the two columns need, because a container query
	// can't be told a width that is a variable.
	const measured: Attachment<HTMLElement> = (strip) => {
		// Its own `scrollWidth` won't do: what has no height doesn't count as overflowing.
		const needed = strip.firstElementChild as HTMLElement;
		const watching = new ResizeObserver(() => (stacked = needed.offsetWidth > strip.clientWidth));
		watching.observe(strip);
		watching.observe(needed);
		return () => watching.disconnect();
	};
</script>

<!--
@component
Facts about one thing, each with its name, the values in one column.

```svelte
<KeyValueList>
	<KeyValueItem label="Operator" value="Transperth" />
	<KeyValueItem label="Accessible" announcement="yes"><Icon icon={IconCheck} /></KeyValueItem>
</KeyValueList>
```
-->
<div
	class={['list', className]}
	data-dividers={showDividers ? '' : undefined}
	data-compact={compact ? '' : undefined}
	data-stacked={stacked ? '' : undefined}
	style={styles({ '--_label-width': lengthValue(labelWidth === 0 ? '0px' : labelWidth) }, style)}
>
	<dl {...rest}>{@render children()}</dl>
	{#if !compact}<div class="strip" aria-hidden="true" {@attach measured}><div class="needed"></div></div>{/if}
</div>

<style>
	.list {
		--_label-width: var(--k-key-value-label-width);
		--_min-value: var(--k-key-value-min-value-width);
		--_gap: var(--k-spacing-sm);
		--_row: var(--k-spacing-xs);
		box-sizing: border-box;
		width: 100%;
		min-width: 0;
	}
	.list[data-compact] {
		--_min-value: 0px;
		--_row: calc(var(--k-spacing-xxs) / 2);
		width: fit-content;
		max-width: 100%;
	}

	/* The labels' column is the widest label's, as long as that leaves the values enough. */
	dl {
		display: grid;
		grid-template-columns: fit-content(calc(100% - var(--_gap) - var(--_min-value))) minmax(0, 1fr);
		column-gap: var(--_gap);
		margin: 0;
	}
	.list[data-stacked] > dl {
		grid-template-columns: minmax(0, 1fr);
	}

	.strip {
		height: 0;
		overflow: hidden;
	}
	.needed {
		width: calc(var(--_label-width) + var(--_gap) + var(--_min-value));
	}
</style>
