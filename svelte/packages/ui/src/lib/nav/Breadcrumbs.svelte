<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Crumb } from './breadcrumbs.ts';

	export interface BreadcrumbsProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** From the top down. The last is where the reader is, and is never a link. */
		crumbs: readonly Crumb[];
		/** What is drawn between two of them. The theme's chevron, pointing on by the reading direction, where it is left out. */
		separator?: IconSource;
		/** What a screen reader calls the trail. There may be other navigation on the page: "Breadcrumbs". */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import Icon from '../foundation/Icon.svelte';
	import Words from '../foundation/Words.svelte';
	import { press } from '../interaction/press.ts';
	import { useTheme } from '../theme/context.svelte.ts';

	const theme = useTheme();
	let { crumbs, separator, class: className, ...rest }: BreadcrumbsProps = $props();
</script>

<!--
@component
Where the reader is in a hierarchy, and the way back up it.

```svelte
<Breadcrumbs
	aria-label="Breadcrumbs"
	crumbs={[{ label: 'Routes', href: '/routes' }, { label: 'Route 950', href: '/routes/950' }, { label: 'Stops' }]}
/>
```

It scrolls sideways where it doesn't fit, rather than leaving out the middle,
which is what the reader is trying to get back to.
-->
<nav {...rest} class={['crumbs', className]}>
	<ol>
		{#each crumbs as crumb, index (index)}
			{const last = $derived(index === crumbs.length - 1)}
			<li>
				{#if last || (crumb.href === undefined && !crumb.onclick)}
					<span class="crumb k-type-body-small" data-current={last ? '' : undefined} aria-current={last ? 'page' : undefined}><Words>{crumb.label}</Words></span>
				{:else if crumb.href !== undefined}
					<a class="crumb way k-press k-focus-ring k-touch-target k-type-body-small" href={crumb.href} onclick={crumb.onclick} {@attach press}><Words>{crumb.label}</Words></a>
				{:else}
					<button class="crumb way k-press k-focus-ring k-touch-target k-type-body-small" type="button" onclick={crumb.onclick} {@attach press}><Words>{crumb.label}</Words></button>
				{/if}
				{#if !last}
					<span class="separator" data-turns={separator ? undefined : ''}>
						<Icon icon={separator ?? theme.icons.chevronRight} size="var(--k-sizing-icon-small)" tint="contentSubtle" />
					</span>
				{/if}
			</li>
		{/each}
	</ol>
</nav>

<style>
	.crumbs {
		box-sizing: border-box;
		max-width: 100%;
		padding-block: var(--k-spacing-xxs);
		overflow: auto hidden;
		overscroll-behavior-x: contain;
		scrollbar-width: none;
	}

	ol,
	li {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
	}
	ol {
		width: max-content;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	.crumb {
		flex: none;
		padding-inline: var(--k-spacing-xs);
		color: var(--k-colour-content-muted);
		text-box: var(--k-text-box, trim-both text);
		white-space: nowrap;
	}
	.crumb[data-current] {
		color: var(--k-colour-content);
	}

	.way {
		--_press-scale: var(--k-press-scale-small);
		/* A line of its type, and the padding: `text-box` has the rest off. */
		--_height: 24px;
		position: relative;
		box-sizing: border-box;
		min-height: var(--_height);
		margin-inline: 0;
		padding-block: var(--k-spacing-xxs);
		border: 0;
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape-capsule);
		background: none;
		text-decoration: underline transparent;
	}
	/* Its colour is all that sets it apart from the page the reader is on, and at high contrast the two are nearly one. */
	.way {
		text-decoration-color: color-mix(in srgb, currentColor calc(var(--k-high-contrast) * 100%), transparent);
	}
	/* The trail cuts off what is outside it, a ring among them. */
	.way:focus-visible {
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}

	.separator {
		display: flex;
	}
	/* Only CSS knows which way the page reads before the script has run. */
	.separator[data-turns] {
		scale: var(--k-direction, 1) 1;
	}
</style>
