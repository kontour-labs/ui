<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { Colour, Shadow } from '../theme/css.ts';

	/** Where the panel is: at the foot of the window and above a phone's keyboard, or at the top. */
	export type NavExpandPlacement = 'aboveKeyboard' | 'top';

	export interface NavExpandingSlotProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'type' | 'value' | 'name'> {
		/** What is in the pill. It is the button's name, so have some words in it or an `aria-label` on it. */
		children: Snippet;
		/** What it opens into, one under another. */
		expandedContent: Snippet;
		/** `bind:expanded` keeps yours in step. */
		expanded?: boolean;
		/** Called as it opens and closes. */
		onExpandedChange?: (expanded: boolean) => void;
		/** It doesn't open. */
		disabled?: boolean;
		/** Where it opens: over the keyboard at the foot of the window, or at its top. */
		placement?: NavExpandPlacement;
		/** The pill's. Sunken in a bar or a rail, and raised on the page, where it is left out. */
		containerColour?: Colour;
		/** The colour of the pill's words. */
		contentColour?: Colour;
		/** How far the pill is lifted. Not at all in a bar or a rail, and a little on the page, where it is left out. */
		shadow?: Shadow;
		/** What a screen reader calls the press outside. */
		dismissLabel?: string;
	}
</script>

<script lang="ts">
	import { styles } from '../theme/css.ts';
	import NavMorphSlot from './NavMorphSlot.svelte';

	let { expanded = $bindable(false), placement = 'aboveKeyboard', style, ...rest }: NavExpandingSlotProps = $props();
</script>

<!--
@component
A pill in a bar or a rail that opens into something with room to work in, over a
dimmed page.

```svelte
<NavSlot weight={1}>
	<NavExpandingSlot bind:expanded={open}>
		<Icon icon={IconFilter} /> Filters
		{#snippet expandedContent()}
			<Surface shape="panel" style="padding: var(--k-spacing-md)">…</Surface>
		{/snippet}
	</NavExpandingSlot>
</NavSlot>
```

The pill grows into what it opens. A press outside closes it, and so does Escape.
For a search there is `NavSearch`.
-->
<!-- Here and not in what it is drawn by, which is also a search, with what the reader typed in it. -->
<NavMorphSlot {...rest} {placement} style={styles({ 'text-transform': 'var(--k-label-case)' }, style)} bind:expanded />
