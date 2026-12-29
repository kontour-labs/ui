<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { ButtonColours, ButtonMetrics, ButtonSize, ButtonVariant } from './button.ts';

	export interface IconButtonProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The glyph, which is all there is to see of it. */
		icon: IconSource;
		/** What it does: "Close". There are no words on it to fall back on, so it has to be said. */
		'aria-label': string;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** It can't be pressed, and a link goes nowhere. */
		disabled?: boolean;
		/** Shows a spinner in place of the glyph, and does nothing when it is pressed. */
		loading?: boolean;
		/** What a screen reader hears after its name while it is `loading`. */
		loadingLabel?: string;
		/** How much weight it has on the screen. */
		variant?: ButtonVariant;
		/** How large it is, and its glyph with it. */
		size?: ButtonSize;
		/** Its corners. Round where it is left out. */
		shape?: Shape;
		/**
		 * How far round the glyph is turned, in degrees. Give it where to go,
		 * `open ? 180 : 0`, and it springs there. The button itself stays still, and
		 * its focus ring with it.
		 */
		rotation?: number;
		/** Its own colours. Any left out is the variant's. */
		colours?: Partial<ButtonColours>;
		/** Its own measurements. Any left out is the size's. */
		metrics?: Partial<ButtonMetrics>;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { styles } from '../../theme/css.ts';
	import Button from './Button.svelte';

	let { icon, variant = 'ghost', size = 'medium', shape = 'pill', rotation = 0, ...rest }: IconButtonProps = $props();
</script>

<!--
@component
A button whose whole label is a glyph.

```svelte
<IconButton icon={IconX} aria-label="Close" onclick={dismiss} />

<IconButton icon={IconChevronDown} aria-label="Details" rotation={open ? 180 : 0} onclick={toggle} />
```

One with a state, a star that is on or off, is an `IconToggleButton`.
-->
<Button {...rest} {variant} {size} {shape} data-icon-only="">
	<!-- None rather than 0, so that a glyph that never turns has no layer of its own. -->
	<Icon {icon} style={styles({ rotate: rotation !== 0 && `${rotation}deg`, transition: 'rotate var(--k-motion-spring-bouncy)' })} />
</Button>
