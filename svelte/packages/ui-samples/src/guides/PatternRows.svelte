<script lang="ts">
	import { groupPosition, Icon, ListItem, Text } from '@kontour-labs/ui';
	import { IconBell, IconStar } from '@tabler/icons-svelte-runes';

	const rows = [
		{ label: 'Service alerts', supporting: 'Delays and diversions', icon: IconBell, href: '/settings/alerts' },
		{ label: 'Favourites', icon: IconStar, href: '/settings/favourites' },
	];
</script>

<section>
	<Text as="h2" textStyle="titleSmall">Notifications</Text>
	<div class="group">
		{#each rows as { label, supporting, icon, href }, index (href)}
			<!-- The row is the link: its own press, its own role. -->
			<ListItem {label} {supporting} {href} position={groupPosition(index, rows.length)}>
				{#snippet leading()}<Icon {icon} />{/snippet}
			</ListItem>
		{/each}
	</div>
</section>

<style>
	section {
		display: grid;
		gap: var(--k-spacing-xs);
	}
	/* The title starts where the rows' words do. */
	section > :global(h2) {
		padding-inline: var(--k-spacing-md);
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
