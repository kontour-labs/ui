<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { AvatarCorner } from './avatar.ts';

	export interface AvatarCountProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** The number in it. */
		value: number;
		/** What a screen reader says after the name: "3 new" where it is left out. */
		'aria-label'?: string;
		/** Which corner of the avatar it is on. */
		at?: AvatarCorner;
		/** The most it shows. More than this is "99+". */
		max?: number;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import AvatarDecoration from './AvatarDecoration.svelte';
	import Badge from './Badge.svelte';

	const theme = useTheme();

	let { value, at = 'topEnd', max = 99, 'aria-label': label, ...rest }: AvatarCountProps = $props();

	const said = $derived(
		label ?? (value > max ? theme.strings.moreThan(theme.formats.quantity(max)) : theme.strings.newCount(theme.formats.quantity(value))),
	);
</script>

<!--
@component
A count on the rim of an `Avatar`, as a `Badge` shows one.

```svelte
<AvatarCount value={unread} aria-label="{unread} unread" />
```
-->
<AvatarDecoration {...rest} {at} aria-label={said}>
	<span class="ring"><Badge count={value} {max} /></span>
</AvatarDecoration>

<style>
	.ring {
		display: grid;
		padding: var(--k-sizing-border-width-strong);
		border-radius: calc(var(--k-shape-capsule) + var(--k-sizing-border-width-strong));
		background-color: var(--k-ground, var(--k-colour-background));
	}
</style>
