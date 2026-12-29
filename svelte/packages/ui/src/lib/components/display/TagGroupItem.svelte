<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';
	import type { Tone } from '../../theme/tone.ts';

	export interface TagGroupItemProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** A word or two, an `<Icon>`, or both. */
		children: Snippet;
		/** What a press does. A part with neither this nor `href` is only a label. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Where a press goes, which makes the part a link. */
		href?: string;
		/** This one can't be pressed. The group's own `disabled` is all of them. */
		disabled?: boolean;
		/** What kind of news it is, by its colour. */
		tone?: Tone;
		/** A ground of your own in place of the tone's. */
		containerColour?: Colour;
		/** What a screen reader says in place of the words. */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import TagBody from './TagBody.svelte';
	import { useTagGroup } from './tag-group.ts';

	const group = useTagGroup();

	let { disabled = false, tone = 'neutral', containerColour, ...rest }: TagGroupItemProps = $props();

	const seam = untrack(() => {
		const ground = containerColour ?? tone;
		return group.follow(ground) === ground;
	});
</script>

<!--
@component
One part of a `TagGroup`, which takes what a `Tag` does.

```svelte
<TagGroupItem containerColour="#1b5e20" href="/lines/fremantle">T1</TagGroupItem>
```
-->
<TagBody {...rest} {tone} {containerColour} {seam} disabled={disabled || group.disabled} join={group.join} flow={group.join === 'flow' ? group.flow : undefined} />
