<script lang="ts">
	import { ExpandingListItem, Icon, ListGroup, ListItem } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- One group: the expanding row takes its place in it like any other. -->
<ListGroup>
	<ListItem label="Elizabeth Quay" supporting="3 routes" />
	<ExpandingListItem label="Perth Underground" supporting="4 platforms" bind:expanded={open}>
		{#snippet leading()}<Icon icon={IconBus} />{/snippet}
		<ListItem label="Platform 1" supporting="Mandurah line" />
		<ListItem label="Platform 2" supporting="Joondalup line" />
	</ExpandingListItem>
</ListGroup>
