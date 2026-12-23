<script lang="ts">
	import { IconButton, SheetHeader } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import { save } from './stand-ins.ts'; // not shown
</script>

<SheetHeader label="Perth Underground" supporting="Platform 2 · Joondalup line">
	{#snippet actions()}
		<IconButton icon={IconStar} aria-label="Add to favourites" onclick={save} />
	{/snippet}
</SheetHeader>
