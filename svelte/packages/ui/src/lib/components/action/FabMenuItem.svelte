<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';

	export interface FabMenuItemProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'aria-label'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** Its glyph. */
		icon: IconSource;
		/** What it does. It names the button, and is drawn beside it wherever there is room. */
		label: string;
		/** Where it goes, which makes it a link: it opens in a new tab. */
		href?: string;
		/** It stays in the menu, and can't be pressed. */
		disabled?: boolean;
	}
</script>

<script lang="ts">
	import { press } from '../../interaction/press.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import { turnedLabelShift, useFabMenu } from './fab-menu.ts';
	import FloatingActionButton from './FloatingActionButton.svelte';

	const menu = useFabMenu();

	let { icon, label, disabled = false, onclick, ...rest }: FabMenuItemProps = $props();

	let item = $state.raw<HTMLElement>();
	let button: HTMLElement | undefined;
	let width = $state(0);
	let height = $state(0);

	const place = $derived(menu.place(item));
	const turned = $derived(menu.layout === 'horizontal');
	const shift = $derived.by(() => {
		if (!turned || !item || !width) return 0;
		const rtl = getComputedStyle(item).direction === 'rtl';
		return turnedLabelShift(place.centre.x + place.point.x, { width, height }, place.width, rtl);
	});
</script>

<!--
@component
One action in a `FabMenu`. Pressing it closes the menu.

```svelte
<FabMenuItem icon={IconStar} label="Save stop" onclick={save} />
<FabMenuItem icon={IconMap} label="Open the map" href="/map" />
```
-->
<div
	bind:this={item}
	class="item"
	style:--_x="{place.point.x}px"
	style:--_y="{place.point.y}px"
	style:--_after={place.index}
	style:--_before={place.last - place.index}
>
	<div class="button">
		<FloatingActionButton
			{...rest}
			{@attach (element: HTMLElement) => {
				button = element;
			}}
			{icon}
			aria-label={label}
			{disabled}
			size={menu.size}
			shape={menu.shape}
			containerColour={menu.containerColour}
			contentColour={menu.contentColour}
			border={menu.border}
			onclick={(event) => {
				onclick?.(event);
				menu.dismiss();
			}}
		/>
	</div>
	{#if menu.showLabels}
		<!--
			The button is already called this, so only the eye has it. A press on the
			words is a press on the button: they are the larger target.
		-->
		<!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions -->
		<span
			bind:offsetWidth={width}
			bind:offsetHeight={height}
			class={['label', 'k-press', 'k-type-label-medium', turned ? 'turned' : place.labelOnLeft ? 'left' : 'right']}
			aria-hidden="true"
			aria-disabled={disabled || undefined}
			style={styles({
				'max-width': `${Math.max(0, place.labelRoom)}px`,
				translate: turned && `${shift}px`,
				border:
					menu.border && `${lengthValue(menu.border.width) ?? 'var(--k-sizing-border-width)'} solid ${colourValue(menu.border.colour)}`,
			})}
			onclick={() => button?.click()}
			{@attach press}
		>
			<span class="words">{label}</span>
		</span>
	{/if}
</div>

<style>
	/*
	 * From the middle of the button out to its place, and back. Under reduced motion
	 * it is there all along, and only fades.
	 */
	.item {
		--_still: calc(1 - var(--k-motion-amount));
		position: absolute;
		top: calc(var(--_y0) + var(--_y) * var(--_still));
		left: calc(var(--_x0) + var(--_x) * var(--_still));
		opacity: 0;
		pointer-events: auto;
		/* Written as it is when it is out, or a browser would have nothing at all as a movement. */
		translate: calc(-50% + var(--_x) * 0) calc(-50% + var(--_y) * 0);
		/* The furthest first on the way back: the menu gathers itself in. */
		transition:
			translate var(--k-motion-spring-snappy),
			opacity var(--k-motion-spring-snappy);
		transition-delay: calc(50ms * var(--_before) * var(--k-motion-amount));
	}
	:global([data-out]) > :global(*) > .item {
		opacity: 1;
		translate: calc(-50% + var(--_x) * var(--k-motion-amount)) calc(-50% + var(--_y) * var(--k-motion-amount));
		transition:
			translate var(--k-motion-spring-default),
			opacity var(--k-motion-spring-default);
		transition-delay: calc(50ms * var(--_after) * var(--k-motion-amount));
	}
	/* One added while the menu is open. */
	@starting-style {
		:global([data-out]) > :global(*) > .item {
			opacity: 0;
		}
	}

	/* A flex box, so that the room its button keeps for a finger is part of it. */
	.button {
		display: flex;
		scale: calc(0.55 + 0.45 * var(--_still));
		transition: scale var(--k-motion-spring-snappy);
		transition-delay: inherit;
	}
	:global([data-out]) > :global(*) > .item > .button {
		scale: 1;
		transition: scale var(--k-motion-spring-default);
		transition-delay: inherit;
	}

	.label {
		--_border-width: var(--k-sizing-border-width);
		position: absolute;
		box-sizing: border-box;
		width: max-content;
		padding: var(--k-spacing-xs) var(--k-spacing-sm);
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--k-colour-surface-raised);
		box-shadow: var(--k-elevation-low);
		color: var(--k-colour-content);
		user-select: none;
		-webkit-user-select: none;
	}
	.label:is(.left, .right) {
		top: 50%;
		translate: 0 -50%;
	}
	.left {
		right: calc(100% + 12px);
	}
	.right {
		left: calc(100% + 12px);
	}
	/* A row has no room beside its items, so these lean away above it: at 45° they clear one another. */
	.turned {
		bottom: calc(100% + 12px);
		inset-inline-start: 50%;
		rotate: calc(-45deg * var(--k-direction, 1));
		transform-origin: calc(50% - 50% * var(--k-direction, 1)) 100%;
	}

	.words {
		display: block;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	/* A press on either is seen on both. */
	.item:has(> .button > :global([data-k-pressed])) > .label,
	.item:has(> .label:global([data-k-pressed])) > .button > :global(*) {
		scale: var(--_pressed-scale);
		transition: scale var(--k-motion-spring-snappy);
	}
	.item:has(> .button > :global([data-k-pressed])) > .label::after,
	.item:has(> .label:global([data-k-pressed])) > .button > :global(*)::after {
		background-color: var(--k-colour-overlay-pressed);
	}
</style>
