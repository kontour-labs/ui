<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Colour } from '../../theme/css.ts';
	import type { AvatarCorner } from './avatar.ts';

	export interface AvatarIconProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** The glyph in it. */
		icon: IconSource;
		/** What it means: "Verified". A screen reader says it after the name. */
		'aria-label'?: string;
		/** Which corner of the avatar it is on. */
		at?: AvatarCorner;
		/** Its ground. The glyph is in whichever ink reads best on it. */
		containerColour?: Colour;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { contentColour } from '../../foundation/surface-colours.ts';
	import { colourValue, styles } from '../../theme/css.ts';
	import AvatarDecoration from './AvatarDecoration.svelte';
	import { useAvatar } from './avatar.ts';

	const avatar = useAvatar();

	let { icon, at = 'bottomEnd', containerColour = 'accent.solid', ...rest }: AvatarIconProps = $props();

	const size = $derived(`clamp(14px, ${avatar.diameter} * 0.34, 26px)`);
</script>

<!--
@component
A glyph in a small disc on the rim of an `Avatar`: a tick, a role.

```svelte
<AvatarIcon icon={IconCheck} aria-label="Verified" />
```
-->
<AvatarDecoration {...rest} {at}>
	<span class="disc" style={styles({ '--_size': size, 'background-color': colourValue(containerColour), color: contentColour(containerColour) })}>
		<Icon {icon} size="calc({size} * 0.64)" />
	</span>
</AvatarDecoration>

<style>
	.disc {
		position: relative;
		display: grid;
		place-items: center;
		width: var(--_size);
		height: var(--_size);
		border-radius: var(--k-shape-pill);
		box-shadow: 0 0 0 var(--k-sizing-border-width-strong) var(--k-ground, var(--k-colour-background));
	}
	.disc::after {
		content: '';
		position: absolute;
		inset: 0;
		border: calc(var(--k-sizing-border-width) * var(--k-high-contrast)) solid var(--k-colour-outline);
		border-radius: inherit;
	}
</style>
