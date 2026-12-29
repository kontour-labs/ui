<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';

	export interface KbdProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The key: a letter, an `<Icon>` from `KbdIcons`, or both. */
		children: Snippet;
		/** What the key's words and its edge are drawn in. */
		colour?: Colour;
	}
</script>

<script lang="ts">
	import Words from '../../foundation/Words.svelte';
	import { colourValue, styles } from '../../theme/css.ts';

	let { children, colour = 'contentMuted', class: className, style, ...rest }: KbdProps = $props();
</script>

<!--
@component
A key on a keyboard, as a hint beside what it does.

```svelte
<Kbd><Icon icon={KbdIcons.Command} /></Kbd> <Kbd>K</Kbd>
```

It is drawn and not said: a screen reader has its own way of telling somebody a
shortcut, which is `aria-keyshortcuts` on the control.
-->
<kbd aria-hidden="true" {...rest} class={['kbd', 'k-type-label-small', className]} style={styles({ color: colourValue(colour) }, style)}>
	<Words>{@render children()}</Words>
</kbd>

<style>
	.kbd {
		--k-icon-size: var(--k-sizing-icon-small);
		display: inline-flex;
		flex: none;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		min-width: 20px;
		min-height: 20px;
		padding-inline: calc(var(--k-spacing-xxs) - var(--k-sizing-border-width));
		border: var(--k-sizing-border-width) solid var(--k-colour-outline);
		border-radius: var(--k-shape-mark);
		corner-shape: var(--k-corner-shape);
		background-color: var(--k-colour-surface-sunken);
		font-family: var(--k-type-mono-family);
		vertical-align: middle;
		white-space: nowrap;
	}
</style>
