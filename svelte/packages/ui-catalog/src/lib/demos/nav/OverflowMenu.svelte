<!-- The button a bar carries for what doesn't fit in it, and what it opens. -->
<script lang="ts">
	import { DropdownMenu, IconButton, MenuDivider, MenuItem } from '@kontour-labs/ui';
	import { IconBell, IconDotsVertical, IconPin, IconTrash } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<span class="anchor">
	<IconButton icon={IconDotsVertical} aria-label="More" size="small" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = !open)} />
	<DropdownMenu bind:visible={open} alignment="end">
		<MenuItem label="Pin this stop" leadingIcon={IconPin} onclick={() => {}} />
		<MenuItem label="Alert settings" leadingIcon={IconBell} onclick={() => {}} />
		<MenuDivider />
		<MenuItem label="Remove stop" leadingIcon={IconTrash} destructive onclick={() => {}} />
	</DropdownMenu>
</span>

<style>
	.anchor {
		position: relative;
		display: inline-flex;
	}
</style>
