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
		/** Called as its menu opens and closes. */
		onExpandedChange?: (expanded: boolean) => void;
		/** What the chevron half is called: "Other save options". It has no words of its own. */
		menuLabel: string;
		/** The alternatives: a `MenuItem` each, and whatever else a `DropdownMenu` takes. One closes the menu when it is pressed. */
		menu: Snippet;
		/** Where the main half goes, which makes it a link. */
		href?: string;
		/** Neither half can be pressed. */
		disabled?: boolean;
		/** How much weight it has on the screen. */
		variant?: ButtonVariant;
		/** How tall it is, and how large its words are. */
		size?: ButtonSize;
		/** The glyph on the menu's half, which turns over as it opens. */
		chevron?: IconSource;
		/** Its outer corners. */
		shape?: Shape;
	}
</script>

<script lang="ts">
	import MenuOverlay from '../../overlay/MenuOverlay.svelte';
	import { boundsOf } from '../../overlay/written-in.ts';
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

	let pair = $state<HTMLElement>();

	const set = (to: boolean) => {
		if (expanded === to) return;
		expanded = to;
		onExpandedChange?.(to);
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
		<MenuItem label="Save and close" onclick={saveAndClose} />
		<MenuItem label="Save a copy" onclick={saveCopy} />
	{/snippet}
</SplitButton>
```

Where none of them is the usual one, use a `ButtonGroup`, which doesn't say that
one is.
-->
<div class={['split', className]} {style}>
	<div bind:this={pair} class="k-joined" role="group">
		<Button {...rest} {disabled} {variant} {size} {shape}>{@render children()}</Button>
		<IconButton
			icon={chevron}
			aria-label={menuLabel}
			aria-haspopup="menu"
			aria-expanded={expanded}
			rotation={expanded ? 180 : 0}
			{disabled}
			{variant}
			{size}
			{shape}
			onclick={() => set(!expanded)}
		/>
	</div>
	<!-- By the whole pair: a menu that hangs from the chevron alone looks like something else's. -->
	<MenuOverlay
		visible={expanded}
		anchor={() => boundsOf(pair)}
		ondismiss={() => set(false)}
		alignment="end"
		aria-label={menuLabel}
		children={menu}
	/>
</div>

<style>
	.split {
		display: inline-flex;
	}
</style>
