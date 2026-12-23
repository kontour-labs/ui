<script lang="ts">
	import { NavBar, NavItem, NavSearch, NavSearchState, NavSlot } from '@kontour-labs/ui';
	import { IconCalendar, IconHome, IconMap, IconUser } from '@tabler/icons-svelte-runes';

	const search = new NavSearchState();
</script>

<!-- The search in the middle, two destinations either side: the thing people
     came to do between the places they might go. -->
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavSlot weight={1}><NavSearch state={search} /></NavSlot>
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavItem label="Me" icon={IconUser} href="/me" />
</NavBar>
