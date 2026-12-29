<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface NavSlotProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What is in the slot, in place of a destination. */
		children: Snippet;
		/** Its share of the room the destinations leave, up to 320px. 0 for as wide as what is in it. */
		weight?: number;
	}
</script>

<script lang="ts">
	import { barExpansion, provideNavExpansion } from './nav-expansion.ts';
	import { useNavSurface } from './nav-surface.svelte.ts';

	let { children, weight = 0, class: className, ...rest }: NavSlotProps = $props();
	const surface = useNavSurface('NavSlot');
	provideNavExpansion(barExpansion);
</script>

<!--
@component
Something in a `NavBar` that isn't a destination: a search, a button. It goes
where it is written.

```svelte
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavSlot weight={1}><NavSearch state={search} onQuery={find} /></NavSlot>
	<NavItem label="Saved" icon={IconStar} href="/saved" />
</NavBar>
```
-->
{#if surface.kind === 'bar'}
	<div {...rest} class={['slot', className]} data-k-nav-slot={weight > 0 ? 'shares' : 'fixed'} style:--k-nav-weight={weight || undefined}>{@render children()}</div>
{/if}

<style>
	.slot {
		min-width: 0;
	}
</style>
