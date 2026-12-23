<script lang="ts">
	import { NavGroup, NavItem, NavRail, NavSection } from '@kontour-labs/ui';
	import { IconHome, IconRoute, IconStar } from '@tabler/icons-svelte-runes';

	let open = $state(true);
</script>

<NavRail expanded>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavSection title="Saved">
		<NavItem label="Favourites" icon={IconStar} href="/favourites" />
		<NavGroup label="Routes" icon={IconRoute} bind:expanded={open}>
			<NavItem label="950" href="/routes/950" />
		</NavGroup>
	</NavSection>
</NavRail>
