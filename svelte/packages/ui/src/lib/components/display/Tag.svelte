<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { Colour, Shape } from '../../theme/css.ts';
	import type { Tone } from '../../theme/tone.ts';

	export interface TagProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** A word or two, an `<Icon>`, or both. */
		children: Snippet;
		/** What a press does. A tag with neither this nor `href` is only a label. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Where a press goes, which makes the tag a link. */
		href?: string;
		/** Only for one that can be pressed. */
		disabled?: boolean;
		/** What it means, which decides its colours. */
		tone?: Tone;
		/** A ground of your own in place of the tone's, such as a route's. The words are black or white, whichever reads best on it. */
		containerColour?: Colour;
		/** Its corners. */
		shape?: Shape;
		/** What a screen reader says in place of the words, for an abbreviation. */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import TagBody from './TagBody.svelte';

	let { tone = 'neutral', ...props }: TagProps = $props();
</script>

<!--
@component
A small label: a status, a category, a route.

```svelte
<Tag tone="success">On time</Tag>
<Tag containerColour={route.colour} href="/routes/950"><Icon icon={IconBus} />950</Tag>
```
-->
<TagBody {tone} {...props} />
