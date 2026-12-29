<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Colour, Shape } from '../../theme/css.ts';

	export interface TextIconButtonProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The glyph, which is all there is to see of it. */
		icon: IconSource;
		/** What it does: "About this stop". There are no words on it to fall back on, so it has to be said. */
		'aria-label': string;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** It can't be pressed, and a link goes nowhere. */
		disabled?: boolean;
		/** What the glyph is drawn in. The accent where it is left out. */
		colour?: Colour;
		/** The shape of the ground that a press and a hover put behind it. */
		shape?: Shape;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import TextButton from './TextButton.svelte';

	let { icon, ...rest }: TextIconButtonProps = $props();
</script>

<!--
@component
A glyph to press, as tall as the text beside it, at whatever size the reader has
their text.

```svelte
<Text as="h2" textStyle="titleSmall">
	Perth Underground <TextIconButton icon={IconInfoCircle} aria-label="About this stop" onclick={explain} />
</Text>
```
-->
<TextButton {...rest} data-icon-only=""><Icon {icon} /></TextButton>
