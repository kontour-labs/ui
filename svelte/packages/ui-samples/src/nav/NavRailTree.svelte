<script lang="ts">
	import { NavDivider, NavGroup, NavItem, NavRail, NavSection } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconRoute, IconStar } from '@tabler/icons-svelte-runes';

	let routesOpen = $state(true);
</script>

<!-- A sidebar, which is a rail fixed at its widest, with a section and a group.
     The group opens in place here; in a collapsed rail it opens a menu instead. -->
<NavRail expanded>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavSection title="Saved">
		<NavItem label="Stops" icon={IconStar} href="/stops" />
		<NavGroup label="Routes" icon={IconRoute} bind:expanded={routesOpen}>
			<NavItem label="950" href="/routes/950" />
			<NavItem label="998" href="/routes/998" />
		</NavGroup>
	</NavSection>
	<NavDivider />
	<NavItem label="Alerts" icon={IconBell} href="/alerts" />
</NavRail>
