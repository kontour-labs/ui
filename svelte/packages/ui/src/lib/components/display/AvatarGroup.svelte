<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';
	import type { AvatarSize } from './avatar.ts';

	export interface AvatarGroupProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** Everyone in it. The first `max` are drawn, and the rest are a number. */
		names: readonly string[];
		/** How large each avatar is. */
		size?: AvatarSize | Length;
		/** The most to show. The rest are a count at the end. */
		max?: number;
		/** What a screen reader hears: how many people there are where it is left out, or the name of the only one. */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import { provideNamedByContent } from '../../a11y/named-by-content.ts';
	import { bidiIsolated } from '../../locale/text.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import Avatar from './Avatar.svelte';
	import { diameterValue } from './avatar.ts';

	const theme = useTheme();
	// The group says who is there. Each saying its own name as well would be a crowd.
	provideNamedByContent(() => true);

	let { names, size = 'small', max = 4, 'aria-label': label, class: className, style, ...rest }: AvatarGroupProps = $props();

	const shown = $derived(names.slice(0, max));
	const more = $derived(names.length - shown.length);
	const said = $derived(label ?? (names.length === 1 ? names[0] : theme.strings.peopleCount(theme.formats.quantity(names.length))));
</script>

<!--
@component
Several people, overlapping, with a count for those there isn't room for.

```svelte
<AvatarGroup names={travellers.map((it) => it.name)} />
```
-->
{#if names.length}
	<span {...rest} class={['group', className]} style={styles({ '--_diameter': diameterValue(size) }, style)}>
		<!-- By index, since two people may well have one name. -->
		{#each shown as name, index (index)}
			<span class="person" aria-hidden="true"><Avatar {name} {size} /></span>
		{/each}
		{#if more > 0}
			<span class="person more k-type-label-small" aria-hidden="true">
				{bidiIsolated(theme.strings.moreCount(theme.formats.quantity(more)))}
			</span>
		{/if}
		<span class="said">{said}</span>
	</span>
{/if}

<style>
	.group {
		position: relative;
		display: inline-flex;
		flex: none;
		vertical-align: middle;
	}
	.person {
		position: relative;
		display: flex;
		flex: none;
		width: var(--_diameter);
		height: var(--_diameter);
	}
	.person + .person {
		margin-inline-start: calc(var(--_diameter) / -3);
	}
	/* What parts one from the next. */
	.person::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width-strong) solid var(--k-colour-surface);
		border-radius: var(--k-shape-pill);
	}
	.more {
		/* What is over what in here is its own affair, and never over what covers the page. */
		isolation: isolate;
		align-items: center;
		justify-content: center;
		border-radius: var(--k-shape-pill);
		background-color: var(--k-colour-surface-sunken);
		color: var(--k-colour-content-muted);
		/* The same rule as the initials beside it. */
		font-size: calc(var(--_diameter) * 0.3125 + 2.5px);
		line-height: 1;
		white-space: nowrap;
	}
	/* The edge that high contrast gives it, over the ring. */
	.more::before {
		content: '';
		position: absolute;
		z-index: 1;
		inset: 0;
		border: calc(var(--k-sizing-border-width) * var(--k-high-contrast)) solid var(--k-colour-outline);
		border-radius: inherit;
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
