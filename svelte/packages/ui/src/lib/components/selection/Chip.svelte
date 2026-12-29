<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';

	export interface ChipProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The label: words, an `<Icon>` before them, a `<ChipTag>` after. */
		children: Snippet;
		/** Where it goes, which makes it a link. */
		href?: string;
		/** It can't be pressed. */
		disabled?: boolean;
		/** What the chip is showing now. Give it when that changes, and the one fades to the other as the chip takes its new width. */
		contentKey?: unknown;
	}
</script>

<script lang="ts">
	import { press } from '../../interaction/press.ts';
	import ChipContent from './ChipContent.svelte';
	import './chip.css';

	let { children, href, disabled = false, contentKey, type = 'button', class: className, onclick, ...rest }: ChipProps = $props();

	const classes = ['chip', 'k-chip', 'k-press', 'k-focus-ring', 'k-touch-target', 'k-type-label-medium'];
</script>

<!--
@component
A small thing to press: a suggestion, a shortcut, something recent.

```svelte
<Chip onclick={() => goTo(home)}><Icon icon={IconHome} /> Home</Chip>

<ChipGroup>
	{#each recent as place (place.id)}
		<Chip href="/places/{place.id}">{place.name}</Chip>
	{/each}
</ChipGroup>
```

One that is chosen or not is a `FilterChip`, and one that can be taken away an
`InputChip`.
-->
{#if href !== undefined}
	<a
		{...rest as HTMLAnchorAttributes}
		class={[...classes, className]}
		href={disabled ? undefined : href}
		role={disabled ? 'link' : undefined}
		aria-disabled={disabled || undefined}
		onclick={disabled ? undefined : (onclick as unknown as HTMLAnchorAttributes['onclick'])}
		{@attach press}
	>
		<ChipContent {contentKey} {children} />
	</a>
{:else}
	<button {...rest} class={[...classes, className]} {type} {disabled} {onclick} {@attach press}>
		<ChipContent {contentKey} {children} />
	</button>
{/if}

<style>
	.chip:is(:disabled, [aria-disabled='true']) {
		background-color: transparent;
		color: var(--k-colour-content-disabled);
	}
	.chip:is(:active, [data-k-pressed]):not(:disabled, [aria-disabled='true']) {
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast),
			scale var(--k-motion-spring-snappy);
	}
</style>
