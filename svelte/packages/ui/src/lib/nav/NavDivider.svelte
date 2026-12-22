<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export type NavDividerProps = Omit<HTMLAttributes<HTMLDivElement>, 'children'>;
</script>

<script lang="ts">
	import HorizontalDivider from '../foundation/HorizontalDivider.svelte';
	import MenuDivider from '../overlay/MenuDivider.svelte';
	import { useNavSurface } from './nav-surface.svelte.ts';

	let { class: className, ...rest }: NavDividerProps = $props();
	const surface = useNavSurface('NavDivider');
</script>

<!--
@component
A line between one part of a rail and the next, or of a group's menu. A bar has
no room for one, and draws nothing.

```svelte
<NavDivider />
```
-->
{#if surface.kind === 'rail'}
	<div {...rest} class={['divider', className]} style:--_nest={surface.nest || undefined}><HorizontalDivider /></div>
{:else if surface.kind === 'menu'}
	<MenuDivider {...rest} class={className} />
{/if}

<style>
	.divider {
		padding: var(--k-spacing-xxs) var(--k-spacing-sm);
		padding-inline-start: calc(var(--k-spacing-sm) + var(--k-nav-nest-indent) * var(--_nest, 0) * var(--k-nav-reveal, 1));
	}
</style>
