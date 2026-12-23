<script lang="ts">
	import { DropdownMenu, IconButton, MenuDivider, MenuItem, MenuSectionHeader } from '@kontour-labs/ui';
	import { IconCopy, IconDots, IconShare, IconTrash } from '@tabler/icons-svelte-runes';
	import { copy, remove, share } from './stand-ins.ts'; // not shown

	let open = $state(false);
</script>

<span>
	<IconButton icon={IconDots} aria-label="More" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = true)} />
	<DropdownMenu bind:visible={open} aria-label="More">
		<MenuSectionHeader title="This stop" />
		<MenuItem label="Share" leadingIcon={IconShare} shortcut="⌘S" onclick={share} />
		<MenuItem label="Copy stop ID" leadingIcon={IconCopy} onclick={copy} />
		<MenuDivider />
		<MenuItem label="Remove favourite" leadingIcon={IconTrash} destructive onclick={remove} />
	</DropdownMenu>
</span>
