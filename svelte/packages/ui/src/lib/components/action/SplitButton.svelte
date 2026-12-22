<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Shape } from '../../theme/css.ts';
	import type { ButtonSize, ButtonVariant } from './button.ts';

	export interface SplitButtonProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** The main half's label. `onclick`, and any other attribute, is the main half's too. */
		children: Snippet;
		/** Whether the menu is open. Bind it, or hear of it from `onExpandedChange`. */
		expanded?: boolean;
		onExpandedChange?: (expanded: boolean) => void;
		/** What the chevron half is called: "Other save options". It has no words of its own. */
		menuLabel: string;
		/** The alternatives, shown under the pair while it is `expanded`. */
		menu: Snippet;
		/** Where the main half goes, which makes it a link. */
		href?: string;
		disabled?: boolean;
		variant?: ButtonVariant;
		size?: ButtonSize;
		/** The glyph on the menu's half, which turns over as it opens. */
		chevron?: IconSource;
		shape?: Shape;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from './Button.svelte';
	import IconButton from './IconButton.svelte';
	import './joined.css';

	const theme = useTheme();

	let {
		children,
		expanded = $bindable(false),
		onExpandedChange,
		menuLabel,
		menu,
		disabled = false,
		variant = 'primary',
		size = 'medium',
		chevron = theme.icons.chevronDown,
		shape = 'control',
		class: className,
		style,
		...rest
	}: SplitButtonProps = $props();

	const toggle = () => {
		expanded = !expanded;
		onExpandedChange?.(expanded);
	};
</script>

<!--
@component
One action, with its variants a press away: the main half does the usual thing
at once, and the chevron shows the rest.

```svelte
<SplitButton onclick={save} bind:expanded={open} menuLabel="Other save options">
	Save
	{#snippet menu()}
		<ListItem label="Save and close" onclick={saveAndClose} />
		<ListItem label="Save a copy" onclick={saveCopy} />
	{/snippet}
</SplitButton>
```

Where none of them is the usual one, use a `ButtonGroup`, which doesn't say that
one is.
-->
<div class={['split', className]} {style}>
	<div class="k-joined" role="group">
		<Button {...rest} {disabled} {variant} {size} {shape}>{@render children()}</Button>
		<IconButton
			icon={chevron}
			aria-label={menuLabel}
			aria-expanded={expanded}
			rotation={expanded ? 180 : 0}
			{disabled}
			{variant}
			{size}
			{shape}
			onclick={toggle}
		/>
	</div>
	<!--
		Where the menu goes, and no more. Being over everything, closing on Escape
		or a press outside, and the arrow keys are a DropdownMenu's, which is ported
		with the overlays in phase 3 and takes this box's place.
	-->
	{#if expanded}
		<div class="menu">{@render menu()}</div>
	{/if}
</div>

<style>
	.split {
		position: relative;
		display: inline-flex;
	}

	.menu {
		--k-target-room: 1;
		position: absolute;
		inset-block-start: calc(100% + var(--k-menu-gap));
		inset-inline-end: 0;
		z-index: 1;
		min-width: 100%;
		width: max-content;
	}
</style>
