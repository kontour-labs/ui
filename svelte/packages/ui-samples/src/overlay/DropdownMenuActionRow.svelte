<script lang="ts">
	import { Button, DropdownMenu, MenuAction, MenuActionRow, MenuItem } from '@kontour-labs/ui';
	import { IconCopy, IconShare, IconStar } from '@tabler/icons-svelte-runes';
	import { copy, report, save, share } from './stand-ins.ts'; // not shown

	let open = $state(false);
</script>

<span>
	<Button aria-haspopup="menu" aria-expanded={open} onclick={() => (open = !open)}>This stop</Button>
	<DropdownMenu bind:visible={open} aria-label="This stop">
		<MenuActionRow>
			<MenuAction label="Share" icon={IconShare} onclick={share} />
			<MenuAction label="Copy" icon={IconCopy} onclick={copy} />
			<MenuAction label="Save" icon={IconStar} onclick={save} />
		</MenuActionRow>
		<MenuItem label="Report a problem" onclick={report} />
	</DropdownMenu>
</span>
