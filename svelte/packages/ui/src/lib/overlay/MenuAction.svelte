<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';

	export interface MenuActionProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** A word, under the icon. */
		label: string;
		/** The glyph over its word. */
		icon: IconSource;
		/** What a press does, once the menu has closed. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Where a press goes, which makes it a link. */
		href?: string;
		/** It stays where it is, and can't be pressed. */
		disabled?: boolean;
		/** Drawn in the danger colour, for what can't be undone. */
		destructive?: boolean;
	}
</script>

<script lang="ts">
	import Icon from '../foundation/Icon.svelte';
	import Words from '../foundation/Words.svelte';
	import { press } from '../interaction/press.ts';
	import { useMenuActions } from './menu-actions.ts';
	import { enclosingMenu } from './menu-levels.svelte.ts';

	let { label, icon, onclick, href, disabled = false, destructive = false, role, class: className, ...rest }: MenuActionProps = $props();

	const menu = enclosingMenu();
	const actions = useMenuActions();

	const pressed: MouseEventHandler<HTMLElement> = (event) => {
		menu?.dismiss();
		onclick?.(event);
	};
	const look = $derived({
		class: ['action', 'k-press', className],
		role: role ?? (menu ? 'menuitem' : undefined),
		'data-filled': actions.filled ? '' : undefined,
		'data-destructive': destructive ? '' : undefined,
		'data-off': disabled ? '' : undefined,
	});
</script>

<!--
@component
One of a `MenuActionRow`'s actions: an icon over a word. Pressed, it closes the
menu and then does what it is for.
-->
{#snippet content()}
	<Icon {icon} />
	<span class="label k-type-label-small" data-k-menu-label><Words>{label}</Words></span>
{/snippet}

{#if href !== undefined}
	<a {...rest as HTMLAnchorAttributes} {...look} role={look.role ?? (disabled ? 'link' : undefined)} href={disabled ? undefined : href} aria-disabled={disabled || undefined} onclick={disabled ? undefined : pressed} {@attach press}>
		{@render content()}
	</a>
{:else}
	<button {...rest} {...look} type="button" {disabled} onclick={pressed} {@attach press}>{@render content()}</button>
{/if}

<style>
	:where(.action) {
		--_press-scale: 1;
		--_edge: color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		--k-icon-size: var(--k-sizing-icon-medium);
		display: flex;
		flex: 1 1 0;
		flex-direction: column;
		align-items: center;
		justify-content: flex-start;
		gap: var(--k-spacing-xxs);
		box-sizing: border-box;
		min-width: 0;
		min-height: var(--k-sizing-min-touch-target);
		margin: 0;
		padding: var(--k-spacing-xs) var(--k-spacing-xxs);
		border: 0;
		border-radius: max(0px, calc(var(--k-shape-container) - var(--k-spacing-xxs) * var(--k-corner-scale)));
		corner-shape: var(--k-corner-shape);
		background: none;
		/* Inside, so that it takes no room. */
		box-shadow: inset 0 0 0 var(--k-sizing-border-width) var(--_edge);
		color: var(--k-colour-content);
		font: inherit;
		text-decoration: none;
	}
	:where(.action[data-filled]) {
		background-color: var(--k-colour-surface-sunken);
	}
	:where(.action[data-destructive]) {
		color: var(--k-colour-danger-solid);
	}
	:where(.action[data-off]) {
		color: var(--k-colour-content-disabled);
	}
	.action.k-press:is(:active, :global([data-k-pressed])) {
		scale: none;
	}
	.action.k-press:focus-visible {
		outline: none;
	}
	.action.k-press:focus-visible:not(:global([data-k-press-focus]))::after {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}

	.label {
		max-width: 100%;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}
</style>
