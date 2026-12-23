<script lang="ts">
	import { Icon, ListItem, SplitListItem } from '@kontour-labs/ui';
	import { IconStar, IconTrain } from '@tabler/icons-svelte-runes';
	import { openStop } from './stand-ins.ts'; // not shown

	let saved = $state(false);
</script>

<!-- A stop, and beside it the one thing to do with it: two rows joined into
	one, each its own control, the square as wide as the row is tall. -->
<SplitListItem split="autoSquare">
	<ListItem
		label="Perth Underground"
		supporting="Platform 2 · Joondalup line"
		onclick={() => openStop('Perth Underground')}
	>
		{#snippet leading()}<Icon icon={IconTrain} />{/snippet}
	</ListItem>
	<ListItem
		role="checkbox"
		selected={saved}
		aria-label="Save Perth Underground"
		onclick={() => (saved = !saved)}
	>
		{#snippet leading()}<Icon icon={IconStar} />{/snippet}
	</ListItem>
</SplitListItem>
