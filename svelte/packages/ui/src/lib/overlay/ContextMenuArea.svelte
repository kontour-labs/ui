<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface ContextMenuAreaProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The menu's rows, as a `DropdownMenu` has. */
		menu: Snippet;
		/** Opens no menu, and leaves a right click to the browser's own. */
		disabled?: boolean;
		/** What the menu is about. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { holds } from '../interaction/pressable.ts';
	import { useFeedback } from '../interaction/use-feedback.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import type { Rect } from './anchoring.ts';
	import MenuOverlay from './MenuOverlay.svelte';

	let { menu, disabled = false, children, class: className, oncontextmenu, ...rest }: ContextMenuAreaProps = $props();

	const theme = useTheme();
	const feedback = useFeedback();
	let area: HTMLElement;
	let open = $state(false);
	// Apart from whether it is open, because a menu on its way out is still somewhere.
	let anchor = $state.raw<Rect>();

	/** At a point, so that it belongs to the press and not to what was pressed. Or below all of it, for a key, which has no point. */
	function show(at?: { x: number; y: number }) {
		anchor = at ? { left: at.x, top: at.y, right: at.x, bottom: at.y } : area.getBoundingClientRect();
		open = true;
	}
	const held: Attachment<HTMLElement> = (element) => {
		if (disabled) return;
		return holds(
			element,
			(at) => {
				if (at) feedback.perform('longPress');
				show(at);
			},
			true,
		);
	};
</script>

<!--
@component
Opens a menu where it is pressed: with a mouse's other button, a long press of a
finger, or Shift+F10 and the menu key while the focus is in it.

```svelte
<ContextMenuArea>
	{#snippet menu()}
		<MenuItem label="Copy stop ID" onclick={copy} />
		<MenuItem label="Add to favourites" onclick={favourite} />
	{/snippet}
	<ListItem label="Perth Station" href="/stops/perth" />
</ContextMenuArea>
```

A screen reader finds a "More options" button after what is in it, since it can
neither right-click nor hold. Nobody else is told that it is there, so nothing
should be only here.
-->
<div
	role="presentation"
	{...rest}
	bind:this={area}
	class={['area', className]}
	data-k-holds={disabled ? undefined : ''}
	oncontextmenu={(event) => {
		oncontextmenu?.(event);
		if (disabled || event.defaultPrevented) return;
		event.preventDefault();
		show({ x: event.clientX, y: event.clientY });
	}}
	{@attach held}
>
	{@render children()}
	{#if !disabled}
		<span class="said"><button type="button" tabindex="-1" aria-haspopup="menu" onclick={() => show()}>{theme.strings.moreOptions}</button></span>
	{/if}
</div>
<MenuOverlay visible={open} anchor={() => anchor} ondismiss={() => (open = false)} aria-label={theme.strings.moreOptions} children={menu} />

<style>
	/* A finger held on words would start to select them. */
	@media (hover: none) {
		.area[data-k-holds] {
			user-select: none;
			-webkit-user-select: none;
		}
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
