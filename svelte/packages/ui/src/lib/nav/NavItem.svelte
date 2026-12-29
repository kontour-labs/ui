<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { CurrentMatch } from './current-page.ts';

	export interface NavItemProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What it is called. Needed even where only the glyph is drawn, because it is what a screen reader reads. */
		label: string;
		/** Where it goes, which makes it a link: it opens in a new tab and works before JavaScript has loaded. */
		href?: string;
		/** What a press does, for a destination that isn't a page, or besides going there. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Whether it is where the app is. A destination with an `href` works it out for itself, from the page's address. */
		selected?: boolean;
		/** What counts as being there, for one that works it out: a `section` is the page and everything under it. */
		match?: CurrentMatch;
		/** Which one it is, for the marker that travels between them. The `href`, or the `label` where there is none. No two in a surface may be the same. */
		key?: string;
		/** Without one it is drawn as its first letter, where there is no room for its name. */
		icon?: IconSource;
		/** What is drawn instead while it is `selected`: the filled one of the pair. */
		selectedIcon?: IconSource;
		/** It stays where it is, and can't be gone to. */
		disabled?: boolean;
		/** On the glyph's corner: a `Badge`. */
		badge?: Snippet;
		/** After the name, where there is room for more than a badge: a rail that shows names, and a group's menu. */
		trailing?: Snippet;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import { selectionIndicatorItem } from '../foundation/selection-indicator.ts';
	import MenuItem from '../overlay/MenuItem.svelte';
	import { enclosingCurrentPage, isCurrentPage } from './current-page.ts';
	import NavDestination from './NavDestination.svelte';
	import { useNavSurface } from './nav-surface.svelte.ts';

	let {
		label,
		href,
		onclick,
		selected,
		match = 'section',
		key,
		icon,
		selectedIcon,
		disabled = false,
		badge,
		trailing,
		...rest
	}: NavItemProps = $props();

	const surface = useNavSurface('NavItem');
	const page = enclosingCurrentPage();
	const id = $derived(key ?? href ?? label);
	const here = $derived(selected ?? (href !== undefined && page !== undefined && isCurrentPage(href, page.url, match)));
	const glyph = $derived(here ? (selectedIcon ?? icon) : icon);

	// The group it is in has to know, and on the server too, where nothing runs but this.
	const group = surface.kind === 'probe' ? surface.selection : undefined;
	const who = {};
	if (group) {
		untrack(() => group.report(who, here));
		$effect.pre(() => {
			const now = here;
			untrack(() => group.report(who, now));
		});
		onDestroy(() => group.report(who, false));
	}
	if (surface.kind === 'bar' || surface.kind === 'rail') $effect(() => surface.keys.claim(id));

	const place = surface.kind === 'bar' ? surface.order.enter() : undefined;
	const pressed: MouseEventHandler<HTMLElement> = (event) => {
		onclick?.(event);
		if (surface.kind !== 'rail' || surface.drag.dragging) return;
		// Opened somewhere else, so the reader is staying here.
		if (event.metaKey || event.ctrlKey || event.shiftKey) return;
		surface.afterClick?.();
	};
	/** Not while it is folded away in a group, which has the marker then. */
	const marked = $derived((surface.kind === 'bar' || (surface.kind === 'rail' && !surface.hidden)) && surface.drag.marks(id, here));
	const attributes = $derived.by(() => {
		if (surface.kind !== 'bar' && surface.kind !== 'rail') return {};
		const off = disabled || (surface.kind === 'rail' && surface.hidden);
		return {
			...selectionIndicatorItem(id, marked),
			...surface.drag.target(id, { selected: here, disabled: off }),
		};
	});
</script>

<!--
@component
Somewhere to go. The same one is a circle in a bar, an icon or a row in a rail,
and a row of a menu inside a group, so an app writes its destinations once:

```svelte
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Alerts" icon={IconBell} href="/alerts">
		{#snippet badge()}<Badge count={3} />{/snippet}
	</NavItem>
</NavBar>
```

It knows whether it is the current page. For something that isn't a page, say so
with `selected`, and use `onclick`.
-->
{#if surface.kind === 'menu'}
	<MenuItem
		{...rest as Record<string, unknown>}
		{label}
		{href}
		{disabled}
		leadingIcon={glyph}
		trailing={trailing ?? badge}
		selected={here || undefined}
		aria-current={here ? 'page' : undefined}
		{onclick}
	/>
{:else if surface.kind === 'bar'}
	{#if surface.search && surface.searchIndex === 0 && place?.index === 0}{@render surface.search()}{/if}
	<NavDestination
		{...rest}
		{...attributes}
		{label}
		icon={glyph}
		{href}
		{disabled}
		{badge}
		{marked}
		layout="stacked"
		named={surface.labels}
		covers={surface.covers}
		aria-current={here ? 'page' : undefined}
		onclick={pressed}
		data-k-nav-cell=""
		{@attach (cell) => surface.order.is(place!, cell)}
	/>
	{#if surface.search && surface.searchIndex && place?.index === surface.searchIndex - 1}{@render surface.search()}{/if}
{:else if surface.kind === 'rail'}
	<NavDestination
		{...rest}
		{...attributes}
		{label}
		icon={glyph}
		{href}
		{disabled}
		{badge}
		{trailing}
		{marked}
		layout="row"
		named={surface.room}
		drawn={surface.words}
		nest={surface.nest}
		aria-current={here ? 'page' : undefined}
		onclick={pressed}
	/>
{/if}
