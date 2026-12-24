<!-- An option's row. -->
<script lang="ts" generics="T">
	import { hapticPress } from '@kontour-labs/haptics';
	import type { Snippet } from 'svelte';
	import type { IconSource } from '../../icons/icon-data.ts';
	import MenuItem from '../../overlay/MenuItem.svelte';

	interface Props {
		option: T;
		label: string;
		icon: IconSource | undefined;
		content: Snippet<[T]> | undefined;
		selected: boolean;
		multiple?: boolean;
		disabled?: boolean;
		onclick: () => void;
	}
	let { option, label, icon, content, selected, multiple = false, disabled = false, onclick }: Props = $props();
</script>

{#snippet drawn()}<span class="drawn">{@render content?.(option)}</span>{/snippet}

<MenuItem
	label={content ? drawn : label}
	aria-label={content ? label : undefined}
	leadingIcon={content ? undefined : icon}
	{selected}
	{multiple}
	{disabled}
	closeOnClick={!multiple}
	{onclick}
	{@attach multiple ? hapticPress : undefined}
/>

<style>
	.drawn {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		min-width: 0;
	}
</style>
