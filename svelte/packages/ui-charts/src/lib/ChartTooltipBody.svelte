<script lang="ts" generics="T extends { name: string; value: string }">
	import type { Snippet } from 'svelte';
	import { HorizontalDivider, useTheme } from '@kontour-labs/ui';

	let { title, rows, swatch, total }: { title?: string; rows: readonly T[]; swatch: Snippet<[row: T]>; total?: { name: string; value: string } } = $props();

	const theme = useTheme();
	// Heard as one, joined the reader's way.
	const said = (row: { name: string; value: string }) => (row.name.trim() ? theme.strings.labelledValue(row.name, row.value) : row.value);
</script>

<!-- The place, quieter than its figures, a line for each series, and what they come to. -->
{#snippet line(row: { name: string; value: string }, mark?: T)}
	<span class="said">{said(row)}</span>
	<span class="line" aria-hidden="true">
		{#if mark}{@render swatch(mark)}{/if}
		<span class="name">{row.name}</span>
		<span class="value k-type-label-medium">{row.value}</span>
	</span>
{/snippet}

<span class="body">
	{#if title?.trim()}<span class="title k-type-label-small">{title}</span>{/if}
	{#each rows as row, index (index)}{@render line(row, row)}{/each}
	{#if total}
		<HorizontalDivider colour="outlineSubtle" />
		{@render line(total)}
	{/if}
</span>

<style>
	.body {
		position: relative;
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-xxs);
		width: max-content;
		max-width: 100%;
	}
	.title {
		padding-bottom: var(--k-spacing-xxs);
		color: var(--k-colour-content-muted);
	}
	.line {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.name {
		flex: 1;
		min-width: 0;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}
	.value {
		padding-inline-start: var(--k-spacing-xs);
		white-space: nowrap;
		font-variant-numeric: tabular-nums;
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
