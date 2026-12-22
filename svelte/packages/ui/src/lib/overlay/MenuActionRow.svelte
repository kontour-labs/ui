<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface MenuActionRowProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Two to four `MenuAction`s. */
		children: Snippet;
		/** Whether each action has a ground of its own, rather than being on the menu's. */
		filled?: boolean;
	}
</script>

<script lang="ts">
	import { mostActions, provideMenuActions } from './menu-actions.ts';
	import { menuStop } from './menu-keys.ts';
	import { enclosingMenu } from './menu-levels.svelte.ts';
	import MenuDivider from './MenuDivider.svelte';

	let { children, filled = false, class: className, onkeydown, ...rest }: MenuActionRowProps = $props();

	const menu = enclosingMenu();
	provideMenuActions({
		get filled() {
			return filled;
		},
	});

	let row: HTMLElement;
	$effect(() => {
		const count = row.children.length;
		if (count > mostActions) throw new Error(`A MenuActionRow holds two to four actions, not ${count}: past four each word has too little of the menu's width to be read.`);
	});

	/** Along the row, the way the arrow points. Up and down are the menu's, to which it is all one row. */
	function walk(event: KeyboardEvent) {
		if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return;
		const cells = [...row.querySelectorAll<HTMLElement>('a, button')].filter((each) => !each.matches(':disabled, [aria-disabled="true"]'));
		const at = cells.indexOf(document.activeElement as HTMLElement);
		if (at < 0) return;
		event.preventDefault();
		const forward = (event.key === 'ArrowRight') !== (getComputedStyle(row).direction === 'rtl');
		cells[at + (forward ? 1 : -1)]?.focus({ preventScroll: true });
	}
</script>

<!--
@component
Two to four actions side by side, each an icon over a word: the row across the
top of an iOS menu, for what is used most. Put it first.

```svelte
<DropdownMenu bind:visible={open}>
	<MenuActionRow>
		<MenuAction label="Copy" icon={IconCopy} onclick={copy} />
		<MenuAction label="Share" icon={IconShare} onclick={share} />
	</MenuActionRow>
	…
</DropdownMenu>
```
-->
<div {...rest} {...menuStop} bind:this={row} class={['actions', className]} role={rest.role ?? 'presentation'} onkeydown={(event) => (onkeydown?.(event), event.defaultPrevented || walk(event))}>
	{@render children()}
</div>
{#if menu}<MenuDivider />{/if}

<style>
	.actions {
		display: flex;
		gap: var(--k-spacing-xxs);
		box-sizing: border-box;
		width: 100%;
		padding-block-end: var(--k-spacing-xxs);
	}
</style>
