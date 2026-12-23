<script lang="ts">
	import { NavBar, NavItem } from '@kontour-labs/ui';
	import { IconCalendar, IconMap, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- Docked to the bottom edge rather than floating over the page, with a word
     under each icon for an app whose icons are not obvious. -->
<NavBar barStyle="docked" showLabels>
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavItem label="Me" icon={IconUser} href="/me" />
</NavBar>
