<script lang="ts">
	import { NavBar, NavItem, NavMore } from '@kontour-labs/ui';
	import { IconBell, IconCalendar, IconHome, IconMap, IconStar, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- The destinations with no room of their own go in `NavMore`, at the end: a
     circle of three dots that opens a menu of them. In a rail there is room,
     and they are drawn in line with the rest. -->
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavMore>
		<NavItem label="Alerts" icon={IconBell} href="/alerts" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
		<NavItem label="Me" icon={IconUser} href="/me" />
	</NavMore>
</NavBar>
