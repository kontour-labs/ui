<script lang="ts">
	import { Icon, ListItem, ListSection } from '@kontour-labs/ui';
	import { IconBell, IconStar } from '@tabler/icons-svelte-runes';

	const rows = [
		{ label: 'Service alerts', supporting: 'Delays and diversions', icon: IconBell, href: '/settings/alerts' },
		{ label: 'Favourites', icon: IconStar, href: '/settings/favourites' },
	];
</script>

<!-- A titled group: the section lines its title up with the rows' words, and rounds
     the first and the last. -->
<ListSection title="Notifications">
	{#each rows as { label, supporting, icon, href } (href)}
		<!-- The row is the link: its own press, its own role. -->
		<ListItem {label} {supporting} {href}>
			{#snippet leading()}<Icon {icon} />{/snippet}
		</ListItem>
	{/each}
</ListSection>
