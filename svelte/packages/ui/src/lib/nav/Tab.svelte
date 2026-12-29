<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { CurrentMatch } from './current-page.ts';

	export interface TabProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name' | 'role'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What it is called: words, an `<Icon>`, or both. */
		children: Snippet;
		/** Which tab it is, among its bar's. Its `href` where it is left out. */
		key?: string;
		/** Whether it is the chosen one. Left out of a tab with an `href`, it is worked out from the page that is open. */
		selected?: boolean;
		/** Where it goes, which makes it a link. */
		href?: string;
		/** Whether `href` is the page itself, or also everything under it. */
		match?: CurrentMatch;
		/** Called when it is pressed. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** It stays in the row, and can't be chosen. */
		disabled?: boolean;
		/** How many are waiting behind it, beside the label. */
		badge?: number;
	}
</script>

<script lang="ts">
	import { provideNamedByContent } from '../a11y/named-by-content.ts';
	import Badge from '../components/display/Badge.svelte';
	import { selectionIndicatorItem } from '../foundation/selection-indicator.ts';
	import Words from '../foundation/Words.svelte';
	import { press } from '../interaction/press.ts';
	import { enclosingCurrentPage, isCurrentPage } from './current-page.ts';
	import { enclosingTabBar } from './tab-bar.ts';

	const uid = $props.id();
	let {
		children,
		href,
		key = href ?? uid,
		selected,
		match = 'page',
		onclick,
		disabled = false,
		badge,
		class: className,
		...rest
	}: TabProps = $props();

	const bar = enclosingTabBar();
	const page = enclosingCurrentPage();
	provideNamedByContent(() => true);

	const chosen = $derived(selected ?? (href !== undefined && page !== undefined && isCurrentPage(href, page.url, match)));
	/** Whether the pill is on it, which while it is being dragged is not the same. */
	const marked = $derived(bar.drag.marks(key, chosen));

	const shared = $derived({
		...selectionIndicatorItem(key, marked),
		...bar.drag.target(key, { selected: chosen, disabled }),
		// A link in a `<nav>` is a link, and the one that is open is the current one.
		role: bar.links ? undefined : ('tab' as const),
		'aria-selected': bar.links ? undefined : chosen,
		'aria-current': bar.links && chosen ? (href === undefined ? ('true' as const) : ('page' as const)) : undefined,
		class: ['tab', 'k-press', 'k-focus-ring', 'k-type-label-large', className],
		'data-fixed': bar.fixed ? '' : undefined,
		'data-marked': marked ? '' : undefined,
	});
</script>

<!--
@component
One of a `TabBar`'s tabs.

```svelte
<Tab key="alerts" selected={view === 'alerts'} badge={2} onclick={() => (view = 'alerts')}>Alerts</Tab>
```
-->
{#snippet content()}
	<span class="inside">
		<span class="label"><Words>{@render children()}</Words></span>
		{#if badge !== undefined}<Badge count={badge} />{/if}
	</span>
{/snippet}

{#if href !== undefined}
	<a
		{...rest as HTMLAnchorAttributes}
		{...shared}
		href={disabled ? undefined : href}
		role={shared.role ?? (disabled ? 'link' : undefined)}
		aria-disabled={disabled || undefined}
		onclick={disabled ? undefined : onclick}
		{@attach press}
	>
		{@render content()}
	</a>
{:else}
	<button {...rest} {...shared} type="button" {disabled} {onclick} {@attach press}>{@render content()}</button>
{/if}

<style>
	.tab {
		/* The pill comes to it, and a tab that also flinched would be two answers to one press. */
		--_press-scale: 1;
		position: relative;
		display: flex;
		flex: none;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		min-width: 0;
		min-height: max(var(--k-tab-bar-height), var(--k-sizing-min-touch-target));
		margin: 0;
		padding: 0;
		border: 0;
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape-capsule);
		background: none;
		color: var(--k-colour-content-muted);
		text-align: center;
		text-decoration: none;
		transition: color var(--k-motion-tween-fast);
		touch-action: inherit;
	}
	.tab[data-marked] {
		color: var(--k-colour-accent-on-container);
	}
	/* A press that has become a drag of the pill isn't one of the tab it began on. */
	:global([data-k-dragging]) .tab::after {
		background-color: transparent;
	}
	.tab:is(:disabled, [aria-disabled='true']) {
		color: var(--k-colour-content-disabled);
	}

	.inside {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		min-width: 0;
		padding-inline: var(--k-spacing-md);
	}

	/* An equal share each, and the label gives way. */
	.tab[data-fixed] {
		flex: 1 1 0;
		container-type: inline-size;
	}
	/* Its padding never takes more than it leaves the label, or a narrow tab would be all padding and no words. */
	.tab[data-fixed] > .inside {
		width: 100%;
		padding-inline: clamp(0px, (100cqw - 2 * var(--k-spacing-md)) / 2, var(--k-spacing-md));
	}

	/* In a row that scrolls the ring would be cut off at the row's own edges. */
	.tab:not([data-fixed]):focus-visible {
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}

	.label {
		--k-icon-size: var(--k-sizing-icon-medium);
		overflow: hidden;
		min-width: 0;
		text-box: var(--k-text-box, trim-both text);
		text-overflow: ellipsis;
		text-transform: var(--k-label-case);
		white-space: nowrap;
	}
	.tab:not([aria-label]) .label :global(:where(.icon)) {
		margin-inline-end: var(--k-spacing-xs);
	}
</style>
