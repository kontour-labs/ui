<script lang="ts">
	import { DropdownMenu, IconButton, MenuDivider, MenuItem, MenuSectionHeader } from '@kontour-labs/ui';
	import { IconCopy, IconDots, IconShare, IconTrash } from '@tabler/icons-svelte-runes';
	import { copy, remove, share } from './stand-ins.ts'; // not shown

	let open = $state(false);
	let order = $state('time');
</script>

<!-- Inside the element it opens from. -->
<span>
	<IconButton icon={IconDots} aria-label="More" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = !open)} />
	<DropdownMenu bind:visible={open} aria-label="More">
		<MenuSectionHeader title="This stop" />
		<MenuItem label="Share" leadingIcon={IconShare} shortcut="⌘S" onclick={share} />
		<MenuItem label="Copy stop ID" leadingIcon={IconCopy} onclick={copy} />
		<MenuItem label="Set a reminder" disabled />
		<MenuDivider />
		<MenuSectionHeader title="Sort departures by" />
		<MenuItem label="Departure time" selected={order === 'time'} onclick={() => (order = 'time')} />
		<MenuItem label="Journey length" selected={order === 'length'} onclick={() => (order = 'length')} />
		<MenuDivider />
		<MenuItem label="Remove favourite" leadingIcon={IconTrash} destructive onclick={() => remove('Perth Underground')} />
	</DropdownMenu>
</span>
