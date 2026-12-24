<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';

	export interface NavGroupProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'type' | 'value' | 'name'> {
		/** What the destinations in it have in common. */
		label: string;
		/** The destinations. */
		children: Snippet;
		/** Whether it is open, in a rail with room to open it in place. `bind:expanded` keeps yours in step. Anywhere else it is a menu, which sees to itself. */
		expanded?: boolean;
		onExpandedChange?: (expanded: boolean) => void;
		/** Which one it is, for the marker, which it carries while the current destination is out of sight in it. The `label` where it is left out. */
		key?: string;
		icon?: IconSource;
		disabled?: boolean;
		/** On the glyph's corner: a `Badge`. */
		badge?: Snippet;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import Icon from '../foundation/Icon.svelte';
	import { selectionIndicatorItem } from '../foundation/selection-indicator.ts';
	import { useFeedback } from '../interaction/use-feedback.ts';
	import MenuOverlay from '../overlay/MenuOverlay.svelte';
	import SubMenu from '../overlay/SubMenu.svelte';
	import { boundsOf } from '../overlay/written-in.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import NavDestination from './NavDestination.svelte';
	import { GroupSelection, useNavSurface, type RailNav } from './nav-surface.svelte.ts';
	import NavSurfaceProvider from './NavSurfaceProvider.svelte';

	let { label, children, expanded = $bindable(false), onExpandedChange, key, icon, disabled = false, badge, onclick, ...rest }: NavGroupProps = $props();

	const uid = $props.id();
	const theme = useTheme();
	const feedback = useFeedback();
	const surface = useNavSurface('NavGroup');
	const selection = new GroupSelection();
	const id = $derived(key ?? label);

	/** Whether it opens in place. */
	const discloses = $derived(surface.kind === 'rail' && surface.room);
	const showing = $derived(discloses && expanded);
	const reveal = $derived(surface.kind === 'rail' ? surface.reveal : 1);
	const folding = $derived(showing && reveal < 1);
	const hidden = $derived(!showing || folding);

	let open = $state(false);
	/** There is no menu until it is first asked for, so that a bar can be drawn where there is no `OverlayHost`. */
	let wanted = $state(false);
	let row = $state.raw<HTMLElement>();
	$effect(() => {
		if (discloses) open = false;
		else if (open) wanted = true;
	});

	if (surface.kind === 'bar' || surface.kind === 'rail') {
		const { keys, drag } = surface;
		$effect(() => keys.claim(id));
		// The marker stays while the menu is open, and then goes back unless something in it was chosen, which takes a moment to be known.
		$effect(() => {
			if (open || drag.holding !== id) return;
			const frame = requestAnimationFrame(() => drag.letGo(id));
			return () => cancelAnimationFrame(frame);
		});
	}
	const place = surface.kind === 'bar' ? surface.order.enter() : undefined;

	/** What its own rows are drawn by, in a rail. */
	const deeper: RailNav | undefined =
		surface.kind === 'rail'
			? {
					kind: 'rail',
					keys: surface.keys,
					drag: surface.drag,
					nest: surface.nest + 1,
					get room() {
						return surface.room;
					},
					get words() {
						return surface.words;
					},
					get settled() {
						return surface.settled;
					},
					get reveal() {
						return surface.reveal;
					},
					get hidden() {
						return surface.hidden || hidden;
					},
					get afterClick() {
						return surface.afterClick;
					},
				}
			: undefined;

	const pressed: typeof onclick = (event) => {
		onclick?.(event);
		if (event.defaultPrevented) return;
		if (!discloses) {
			open = !open;
			return;
		}
		feedback.tap();
		expanded = !expanded;
		onExpandedChange?.(expanded);
	};
	const inside = $derived(surface.kind === 'rail' && surface.hidden);
	const marked = $derived((surface.kind === 'bar' || surface.kind === 'rail') && surface.drag.marks(id, !inside && hidden && selection.any));
	const attributes = $derived.by(() => {
		if (surface.kind !== 'bar' && surface.kind !== 'rail') return {};
		return {
			...selectionIndicatorItem(id, marked),
			...surface.drag.target(id, { selected: selection.any, disabled: disabled || discloses || inside, opensMenu: true }),
			'aria-expanded': discloses ? expanded : open,
			'aria-haspopup': discloses ? undefined : ('menu' as const),
			'aria-controls': discloses ? `${uid}-rows` : open ? `${uid}-menu` : undefined,
		};
	});
</script>

<!--
@component
Destinations under one of their own. Where a rail has room for words it opens in
place, and in a bar or a narrow rail it opens a menu beside it.

```svelte
<NavGroup label="Routes" icon={IconRoute} bind:expanded={routesOpen}>
	<NavItem label="950" href="/routes/950" />
	<NavItem label="998" href="/routes/998" />
</NavGroup>
```

While the current page is one of its own and can't be seen, the group carries
the marker, so that a bar always says where the app is.
-->
{#snippet chevron()}
	<span class="chevron" data-open={expanded ? '' : undefined}><Icon icon={theme.icons.chevronDown} size="var(--k-sizing-icon-medium)" /></span>
{/snippet}

{#if surface.kind === 'menu'}
	<SubMenu {...rest as Record<string, unknown>} {label} leadingIcon={icon} {disabled} {children} />
{:else if surface.kind === 'probe'}
	{@render children()}
{:else}
	<!-- Before its own row, because the server writes the page from the top and the row has to know. -->
	<div hidden data-k-nav-probe><NavSurfaceProvider surface={{ kind: 'probe', selection }} {children} /></div>

	{#if surface.kind === 'bar'}
		{#if surface.search && surface.searchIndex === 0 && place?.index === 0}{@render surface.search()}{/if}
		<NavDestination
			{...rest}
			{...attributes}
			{marked}
			{label}
			{icon}
			{disabled}
			{badge}
			layout="stacked"
			named={surface.labels}
			covers={surface.covers}
			onclick={pressed}
			data-k-nav-cell=""
			{@attach (cell) => {
				surface.order.is(place!, cell);
				row = cell;
			}}
		/>
		{#if surface.search && surface.searchIndex && place?.index === surface.searchIndex - 1}{@render surface.search()}{/if}
	{:else}
		<div class="group">
			<NavDestination
				{...rest}
				{...attributes}
				{marked}
				{label}
				{icon}
				{disabled}
				{badge}
				trailing={chevron}
				layout="row"
				named={surface.room}
				drawn={surface.words}
				nest={surface.nest}
				onclick={pressed}
				{@attach (cell) => {
					row = cell;
				}}
				{@attach discloses ? hapticPress : undefined}
			/>
			<div
				class="fold"
				id="{uid}-rows"
				data-open={showing ? '' : undefined}
				data-follows={reveal < 1 ? '' : undefined}
				style:grid-template-rows={showing ? `${reveal}fr` : '0fr'}
			>
				<div class="rows"><NavSurfaceProvider surface={deeper!} {children} /></div>
			</div>
		</div>
	{/if}

	{#if wanted || open}
		<MenuOverlay
			id="{uid}-menu"
			aria-label={label}
			visible={open}
			anchor={() => boundsOf(row)}
			side={surface.kind === 'bar' ? 'top' : 'end'}
			ondismiss={() => (open = false)}
		>
			<NavSurfaceProvider surface={{ kind: 'menu' }} {children} />
		</MenuOverlay>
	{/if}
{/if}

<style>
	.chevron {
		display: flex;
		transition: rotate var(--k-motion-spring-bouncy);
	}
	.chevron[data-open] {
		rotate: 180deg;
	}
	.fold {
		display: grid;
		visibility: hidden;
		opacity: var(--k-motion-amount);
		transition:
			grid-template-rows calc(var(--k-motion-duration-fast) * var(--k-motion-amount)) var(--k-motion-easing-standard),
			visibility calc(var(--k-motion-duration-fast) * var(--k-motion-amount)),
			opacity var(--k-motion-tween-fast);
	}
	.fold[data-open] {
		visibility: visible;
		opacity: 1;
	}
	/* The rail is growing, and it follows that rather than a time of its own. */
	.fold[data-follows] {
		transition: none;
	}
	.rows {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xxs);
		min-height: 0;
		overflow: hidden;
	}
	.rows::before {
		content: '';
		flex: none;
		/* With the gap after it, the same between the group and its first as between any two. */
		height: 0;
	}
	/* Room for the focus ring, once it is open. */
	.fold[data-open]:not([data-follows]) > .rows {
		overflow: clip;
		overflow-clip-margin: calc(var(--k-sizing-focus-ring-width) + var(--k-sizing-focus-ring-offset));
	}
</style>
