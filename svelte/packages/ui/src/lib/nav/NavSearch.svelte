<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Colour } from '../theme/css.ts';
	import type { NavExpandPlacement } from './NavExpandingSlot.svelte';
	import type { NavSearchState as State } from './search-state.svelte.ts';

	export interface NavSearchProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'results'> {
		/** `new NavSearchState()`. Give the same one to a bar's and a rail's. */
		state: State;
		/** It can't be typed in, and doesn't open. */
		disabled?: boolean;
		/** Whether it is typed in where it is, rather than opening. Where there is room for words, unless you say. */
		editInPlace?: boolean;
		/** Where it opens, when it isn't typed in where it is: over the keyboard at the foot of the window, or at its top. Typed in where it is, its results are under it. */
		placement?: NavExpandPlacement;
		/** What it searches, "Search stops". It is the search's name too. */
		placeholder?: string;
		/** `null` for none. */
		searchIcon?: IconSource | null;
		/** The ground of the pill, or of the field it is typed in where it is, focused or not. Each has its own, unless you say. */
		containerColour?: Colour;
		/** The words and glyph of the pill, or of the field it is typed in where it is, "Search" among them. Each has its own, unless you say. */
		contentColour?: Colour;
		/** Called when the typing has stopped for a moment. */
		onQuery?: (query: string) => void;
		/** Called when Enter, or the keyboard's Search, is pressed. */
		onSearch?: (query: string) => void;
		/** What was found, one under another. */
		results?: Snippet;
	}
</script>

<script lang="ts">
	import { flushSync } from 'svelte';
	import SearchField from '../components/text/SearchField.svelte';
	import Icon from '../foundation/Icon.svelte';
	import Surface from '../foundation/Surface.svelte';
	import Text from '../foundation/Text.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import { enclosingRailColumn, useNavExpansion } from './nav-expansion.ts';
	import NavMorphSlot, { type MorphTarget } from './NavMorphSlot.svelte';
	import { scrollbar } from '../components/list/scrollbar.ts';

	const theme = useTheme();
	const room = useNavExpansion();
	const column = enclosingRailColumn();
	const id = $props.id();
	let {
		state: search,
		disabled = false,
		editInPlace,
		placement = 'aboveKeyboard',
		placeholder = theme.strings.search,
		searchIcon = theme.icons.search,
		containerColour,
		contentColour,
		onQuery,
		onSearch,
		results,
		class: className,
		style,
		...rest
	}: NavSearchProps = $props();

	const inPlace = $derived(editInPlace ?? room.expanded);
	/** Not in the first of a rail's growing, when there is room for the glyph and no more. */
	const worded = $derived(room.progress > 0.01);

	const target = (panel: HTMLElement): MorphTarget | undefined => {
		const input = document.getElementById(`${id}-field`);
		const frame = input?.closest<HTMLElement>('.frame');
		return input && frame && panel.contains(frame) ? { element: frame, icon: frame.querySelector('.icon') ?? undefined, word: input } : undefined;
	};
	function focus() {
		document.getElementById(`${id}-field`)?.focus({ preventScroll: true });
	}
	// It shuts with what was looked for still in it, which the pill then says, where a field on a page would be cleared.
	const shuts = (event: KeyboardEvent) => {
		if (event.key !== 'Escape' || event.isComposing) return;
		event.preventDefault();
		search.collapse();
	};
	const expandedChange = (expanded: boolean) => {
		if (!expanded) return search.collapse();
		// Within the press, which is the only time a phone will bring its keyboard up.
		flushSync(() => search.expand());
		focus();
	};
	// And for one that was opened by the app.
	$effect(() => {
		if (!search.expanded || inPlace) return;
		const frame = requestAnimationFrame(() => {
			const field = document.getElementById(`${id}-field`);
			if (field && !field.closest('[role=dialog]')?.contains(document.activeElement?.closest('input, button') ?? null)) focus();
		});
		return () => cancelAnimationFrame(frame);
	});
</script>

<!--
@component
A search among an app's destinations. In a bar, or a rail with no room for words,
it is a pill that opens into a field over the page. In a sidebar it is the field.

```svelte
<script lang="ts">
	const search = new NavSearchState();
	const found = $derived(stops.filter((stop) => stop.name.includes(search.text)));
</script>

<NavSlot weight={1}>
	<NavSearch state={search} placeholder="Search stops">
		{#snippet results()}
			{#each found as stop (stop.id)}<ListItem label={stop.name} href="/stops/{stop.id}" onclick={() => search.collapse(true)} />{/each}
		{/snippet}
	</NavSearch>
</NavSlot>
```

Closed, it says what was last looked for.
-->
{#snippet found()}
	{#if results}
		<div class="results">
			<Surface shape="panel" containerColour="surface" style="overflow: hidden auto; max-height: 100%" {@attach scrollbar({ cornerInset: 'panel' })}>
				<div class="list">{@render results()}</div>
			</Surface>
		</div>
	{/if}
{/snippet}

{#if inPlace}
	<div {...rest} class={['in-place', className]} {style}>
		<SearchField
			bind:value={search.text}
			{disabled}
			{placeholder}
			{searchIcon}
			{onQuery}
			{onSearch}
			shape="field"
			colours={{
				...(containerColour && { container: containerColour, containerFocused: containerColour, containerDisabled: containerColour }),
				...(contentColour && { content: contentColour, placeholder: contentColour, label: contentColour }),
			}}
			metrics={column && { iconPadding: `max(var(--k-spacing-xs), calc((${column()}px - var(--k-sizing-icon-medium)) / 2))` }}
		/>
		{@render results?.()}
	</div>
{:else}
	<NavMorphSlot
		{...rest as Record<string, unknown>}
		aria-label={rest['aria-label'] ?? (worded ? undefined : search.text || placeholder)}
		class={['k-nav-search', className]}
		{style}
		expanded={search.expanded}
		onExpandedChange={expandedChange}
		{disabled}
		{placement}
		{containerColour}
		{contentColour}
		{target}
	>
		{#if searchIcon}
			<span data-k-morph="icon" class="glyph" data-column={column && worded ? '' : undefined} data-own={contentColour ? '' : undefined} data-off={disabled ? '' : undefined}><Icon icon={searchIcon} /></span>
		{/if}
		{#if worded}
			<span data-k-morph="word" class="word" data-empty={search.text || contentColour ? undefined : ''} data-off={disabled ? '' : undefined}><Text maxLines={1} overflow="ellipsis">{search.text || placeholder}</Text></span>
		{/if}
		{#snippet expandedContent()}
			{#if placement === 'aboveKeyboard'}{@render found()}{/if}
			<SearchField id="{id}-field" bind:value={search.text} {placeholder} {searchIcon} {onQuery} {onSearch} shape="field" onkeydown={shuts} />
			{#if placement === 'top'}{@render found()}{/if}
		{/snippet}
	</NavMorphSlot>
{/if}

<style>
	.in-place {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.glyph,
	.word {
		display: flex;
		flex: none;
		color: var(--k-colour-content-muted);
	}
	.word {
		flex: 0 1 auto;
		min-width: 0;
		color: inherit;
	}
	.word[data-empty] {
		color: var(--k-colour-content-muted);
	}
	.glyph[data-own] {
		color: inherit;
	}
	.glyph[data-off],
	.word[data-off] {
		color: var(--k-colour-content-disabled);
	}
	/* On the rail's column of glyphs, as it grows. */
	.glyph[data-column] {
		padding-inline-start: max(0px, calc((var(--k-nav-inline-glyph) - var(--k-sizing-icon-medium)) / 2 - var(--k-spacing-sm)));
	}
	.results {
		position: relative;
		display: flex;
		flex: 0 1 auto;
		flex-direction: column;
		min-height: 0;
		opacity: var(--k-morph-results, 1);
	}
	.list {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-md);
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-outline);
		border-radius: inherit;
	}
</style>
