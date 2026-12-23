<script lang="ts">
	import { DisclosureListItem, Icon, Text } from '@kontour-labs/ui';
	import { IconHelpCircle } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- The row grows to show the answer inside itself: one card, nothing new
	appearing underneath it. -->
<DisclosureListItem label="Why is my train late?" bind:expanded={open}>
	{#snippet leading()}<Icon icon={IconHelpCircle} />{/snippet}
	<Text>Trains give way to freight between Midland and Bellevue. A delay there reaches every stop after it.</Text>
</DisclosureListItem>
