<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';
	import type { AvatarCorner } from './avatar.ts';

	export interface AvatarStatusProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** What the dot is filled with. */
		colour: Colour;
		/** What the colour means: "Online". A screen reader says it after the name, and nobody can tell from the dot alone. */
		'aria-label'?: string;
		/** Which corner of the avatar it is on. */
		at?: AvatarCorner;
	}
</script>

<script lang="ts">
	import { colourValue } from '../../theme/css.ts';
	import AvatarDecoration from './AvatarDecoration.svelte';
	import { useAvatar } from './avatar.ts';

	const avatar = useAvatar();

	let { colour, at = 'bottomEnd', ...rest }: AvatarStatusProps = $props();
</script>

<!--
@component
A dot on the rim of an `Avatar`: online, busy, away.

```svelte
<AvatarStatus colour="success.solid" aria-label="Online" />
```
-->
<AvatarDecoration {...rest} {at}>
	<span class="dot" style:--_size="clamp(8px, {avatar.diameter} * 0.25, 16px)" style:background-color={colourValue(colour)}></span>
</AvatarDecoration>

<style>
	.dot {
		--_ring: var(--k-sizing-border-width-strong);
		box-sizing: border-box;
		width: var(--_size);
		height: var(--_size);
		border: calc(var(--k-sizing-border-width) * var(--k-high-contrast)) solid var(--k-colour-outline);
		border-radius: var(--k-shape-pill);
		/* Cut out of the avatar by a ring of whatever the two are on. */
		box-shadow: 0 0 0 var(--_ring) var(--k-ground, var(--k-colour-background));
	}
</style>
