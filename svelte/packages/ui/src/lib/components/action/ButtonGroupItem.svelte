<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';

	interface ItemProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** This one can't be pressed. The group's own `disabled` is all of them. */
		disabled?: boolean;
	}

	interface GlyphItem {
		/** The glyph, for an action with no words on it. */
		icon: IconSource;
		/** What a screen reader calls it. An action that is only a glyph has to have one. */
		'aria-label': string;
		children?: undefined;
	}

	interface LabelledItem {
		icon?: undefined;
		/** The label: words, an `<Icon>`, or both. */
		children: Snippet;
	}

	export type ButtonGroupItemProps = ItemProps & (GlyphItem | LabelledItem);
</script>

<script lang="ts">
	import Button from './Button.svelte';
	import IconButton from './IconButton.svelte';
	import { useButtonGroup } from './button-group.ts';

	const group = useButtonGroup();

	let { icon, children, disabled = false, 'aria-label': label, ...rest }: ButtonGroupItemProps = $props();

	const shared = $derived({ disabled: disabled || group.disabled, size: group.size, variant: group.variant, shape: group.shape });
</script>

<!--
@component
One action in a `ButtonGroup`, whose size, variant and corners are the group's.

```svelte
<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
<ButtonGroupItem onclick={recentre}>Recentre</ButtonGroupItem>
```
-->
{#if icon}
	<IconButton {...rest} {...shared} {icon} aria-label={label!} />
{:else if children}
	<Button {...rest} {...shared} aria-label={label}>{@render children()}</Button>
{/if}
