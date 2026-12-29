<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface NavSectionProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'title'> {
		/** What the destinations under it have in common. */
		title: string;
		/** The destinations it is the title of. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import HorizontalDivider from '../foundation/HorizontalDivider.svelte';
	import Words from '../foundation/Words.svelte';
	import MenuSectionHeader from '../overlay/MenuSectionHeader.svelte';
	import { useNavSurface } from './nav-surface.svelte.ts';

	let { title, children, class: className, ...rest }: NavSectionProps = $props();
	const surface = useNavSurface('NavSection');
</script>

<!--
@component
Destinations that belong together, under a title. In a rail too narrow for words
the title is a line of the same height, so that nothing under it moves as the
rail grows, and in a bar there is neither.

```svelte
<NavSection title="Travel">
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconRoute} href="/plan" />
</NavSection>
```
-->
{#if surface.kind === 'rail'}
	<!-- Named for the title, so that the title isn't read again by itself. -->
	<div role="group" {...rest} aria-label={title} class={['section', className]} style:--_nest={surface.nest || undefined}>
		<div class="title" aria-hidden="true">
			{#if !surface.settled}<div class="rule"><HorizontalDivider /></div>{/if}
			{#if surface.words}<span class="words k-type-label-small"><Words>{title}</Words></span>{/if}
		</div>
		{@render children()}
	</div>
{:else if surface.kind === 'menu'}
	<MenuSectionHeader {...rest} class={className} {title} />
	{@render children()}
{:else}
	{@render children()}
{/if}

<style>
	.section {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xxs);
	}
	.title {
		position: relative;
		display: flex;
		align-items: flex-end;
		box-sizing: border-box;
		min-height: 32px;
		padding-inline-start: calc(var(--k-nav-nest-indent) * var(--_nest, 0) * var(--k-nav-reveal, 1));
	}
	.rule {
		position: absolute;
		inset: 0;
		display: grid;
		align-items: center;
		padding: 0 var(--k-spacing-sm);
		opacity: calc(1 - var(--k-nav-fade, 1));
	}
	.words {
		min-width: 0;
		padding: 0 0 var(--k-spacing-xxs);
		padding-inline-start: var(--k-spacing-sm);
		overflow: hidden;
		color: var(--k-colour-content-muted);
		text-overflow: ellipsis;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
		opacity: var(--k-nav-fade, 1);
	}
</style>
