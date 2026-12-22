<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';

	export interface NavMoreProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'type' | 'value' | 'name'> {
		/** The destinations with no room of their own. */
		children: Snippet;
		/** On the glyph's corner, for something new behind it. */
		badge?: Snippet;
	}
</script>

<script lang="ts">
	import { useTheme } from '../theme/context.svelte.ts';
	import NavGroup from './NavGroup.svelte';
	import { useNavSurface } from './nav-surface.svelte.ts';

	let { children, badge, ...rest }: NavMoreProps = $props();
	const theme = useTheme();
	const surface = useNavSurface('NavMore');
</script>

<!--
@component
The rest of the destinations, for a surface without the room: a "More" at the end
of a bar that opens a menu of them. A rail has the room, and draws them among the
others.

```svelte
<NavMore>
	<NavItem label="Saved" icon={IconStar} href="/saved" />
	<NavItem label="Tickets" icon={IconTicket} href="/tickets" />
</NavMore>
```
-->
{#if surface.kind === 'bar'}
	<NavGroup {...rest} label={theme.strings.more} icon={theme.icons.more} key="k-nav-more" {badge} {children} />
{:else}
	{@render children()}
{/if}
